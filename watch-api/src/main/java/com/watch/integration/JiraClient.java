package com.watch.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.watch.model.TeamMember;
import com.watch.model.WatchConfig;
import com.watch.storage.ConfigStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.watch.model.TicketProgress;
import com.watch.model.TicketWatchState;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Set;

@Component
public class JiraClient {

    private static final Logger log = LoggerFactory.getLogger(JiraClient.class);

    private final ConfigStore configStore;
    private final ObjectMapper mapper;
    private final HttpClient http;

    public JiraClient(ConfigStore configStore, ObjectMapper mapper, HttpClient http) {
        this.configStore = configStore;
        this.mapper = mapper;
        this.http = http;
    }

    // returns [openIssues, inProgressIssues, blockedIssues]
    public int[] fetchIssueCounts(TeamMember member) {
        WatchConfig config = configStore.get();
        if (!isConfigured(config) || blank(member.getJiraAccountId())) {
            return new int[]{0, 0, 0};
        }

        String jql = scopedJql(config, member.getJiraAccountId());
        JsonNode issues = searchIssues(config, jql, "status", 100);
        if (issues == null) return new int[]{0, 0, 0};

        int open = 0, inProgress = 0, blocked = 0;
        for (JsonNode issue : issues) {
            JsonNode status = issue.path("fields").path("status");
            String categoryKey = status.path("statusCategory").path("key").asText("");
            String statusName = status.path("name").asText("").toLowerCase();

            if ("indeterminate".equals(categoryKey)) {
                inProgress++;
                if (statusName.contains("block") || statusName.contains("impediment")) blocked++;
            } else if ("new".equals(categoryKey)) {
                open++;
            }
        }

        log.debug("Jira counts for {}: open={} inProgress={} blocked={}", member.getName(), open, inProgress, blocked);
        return new int[]{open, inProgress, blocked};
    }

    public List<String> fetchBlockers(TeamMember member) {
        WatchConfig config = configStore.get();
        if (!isConfigured(config) || blank(member.getJiraAccountId())) return List.of();

        String jql = scopedJql(config, member.getJiraAccountId());
        JsonNode issues = searchIssues(config, jql, "summary,status", 50);
        if (issues == null) return List.of();

        List<String> blockers = new ArrayList<>();
        for (JsonNode issue : issues) {
            String statusName = issue.path("fields").path("status").path("name").asText("").toLowerCase();
            if (!statusName.contains("block") && !statusName.contains("impediment")) continue;
            String key = issue.path("key").asText("");
            String summary = issue.path("fields").path("summary").asText("");
            blockers.add(key + ": " + summary);
        }
        return blockers;
    }

    /**
     * Fetches progress for a specific set of Jira keys and classifies each ticket
     * into a Watch-defined state. teamEmails is used to detect DEV_DONE hand-offs.
     */
    public List<TicketProgress> fetchTicketProgress(List<String> jiraKeys, Set<String> teamEmails) {
        WatchConfig config = configStore.get();
        if (!isConfigured(config) || jiraKeys.isEmpty()) return List.of();

        String keyList = String.join(",", jiraKeys);
        String jql = "key in (" + keyList + ")";
        JsonNode issues = searchIssues(config, jql, "summary,status,assignee", jiraKeys.size() + 10);
        if (issues == null) return List.of();

        List<TicketProgress> result = new ArrayList<>();
        for (JsonNode issue : issues) {
            String key = issue.path("key").asText("");
            String summary = issue.path("fields").path("summary").asText("");
            JsonNode statusNode = issue.path("fields").path("status");
            String categoryKey = statusNode.path("statusCategory").path("key").asText("");
            String statusName = statusNode.path("name").asText("").toLowerCase();
            JsonNode assigneeNode = issue.path("fields").path("assignee");
            String assigneeEmail = assigneeNode.isNull() ? null
                    : assigneeNode.path("emailAddress").asText(null);

            TicketWatchState state;
            if ("done".equals(categoryKey)) {
                state = TicketWatchState.DONE;
            } else if (statusName.contains("block") || statusName.contains("impediment")) {
                state = TicketWatchState.BLOCKED;
            } else if (assigneeEmail != null && !teamEmails.isEmpty()
                    && !teamEmails.contains(assigneeEmail.toLowerCase())) {
                state = TicketWatchState.DEV_DONE;
            } else if ("indeterminate".equals(categoryKey)) {
                state = TicketWatchState.IN_PROGRESS;
            } else {
                state = TicketWatchState.NOT_STARTED;
            }

            result.add(TicketProgress.builder()
                    .jiraKey(key)
                    .summary(summary)
                    .watchState(state)
                    .assigneeEmail(assigneeEmail)
                    .build());
        }
        log.debug("fetchTicketProgress keys={} results={}", jiraKeys.size(), result.size());
        return result;
    }

    // Wraps the user's base JQL in parens and scopes it to one assignee.
    // Falls back to open sprints when no JQL is configured.
    private String scopedJql(WatchConfig config, String accountId) {
        String base = blank(config.getJiraJql())
                ? "sprint in openSprints()"
                : "(" + config.getJiraJql() + ")";
        return base + " AND assignee = \"" + accountId + "\"";
    }

    private JsonNode searchIssues(WatchConfig config, String jql, String fields, int maxResults) {
        String query = "jql=" + URLEncoder.encode(jql, StandardCharsets.UTF_8)
                + "&fields=" + fields
                + "&maxResults=" + maxResults;
        String url = config.getJiraUrl().replaceAll("/+$", "") + "/rest/api/3/search/jql?" + query;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Authorization", basicAuth(config.getJiraEmail(), config.getJiraApiKey()))
                .header("Accept", "application/json")
                .GET()
                .build();

        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.error("Jira search failed — HTTP {}: {}", response.statusCode(), response.body());
                return null;
            }
            return mapper.readTree(response.body()).path("issues");
        } catch (Exception e) {
            log.error("Jira search error", e);
            return null;
        }
    }

    private String basicAuth(String email, String apiKey) {
        byte[] creds = (email + ":" + apiKey).getBytes(StandardCharsets.UTF_8);
        return "Basic " + Base64.getEncoder().encodeToString(creds);
    }

    private boolean isConfigured(WatchConfig config) {
        return !blank(config.getJiraUrl())
                && !blank(config.getJiraEmail())
                && !blank(config.getJiraApiKey());
    }

    private boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
