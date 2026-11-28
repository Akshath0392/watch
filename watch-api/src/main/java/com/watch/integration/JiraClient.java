package com.watch.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.watch.model.TeamMember;
import com.watch.model.WatchConfig;
import com.watch.storage.ConfigStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Component
public class JiraClient {

    private static final Logger log = LoggerFactory.getLogger(JiraClient.class);

    private final ConfigStore configStore;
    private final ObjectMapper mapper;
    private final HttpClient http = HttpClient.newHttpClient();

    public JiraClient(ConfigStore configStore, ObjectMapper mapper) {
        this.configStore = configStore;
        this.mapper = mapper;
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
        String url = config.getJiraUrl().replaceAll("/+$", "") + "/rest/api/3/search?" + query;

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
