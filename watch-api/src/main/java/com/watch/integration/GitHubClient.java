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
import java.time.LocalDate;
import java.util.List;

@Component
public class GitHubClient {

    private static final Logger log = LoggerFactory.getLogger(GitHubClient.class);

    private final ConfigStore configStore;
    private final ObjectMapper mapper;
    private final HttpClient http = HttpClient.newHttpClient();

    public GitHubClient(ConfigStore configStore, ObjectMapper mapper) {
        this.configStore = configStore;
        this.mapper = mapper;
    }

    public int fetchCommitCount(TeamMember member, LocalDate date) {
        WatchConfig config = configStore.get();
        if (blank(config.getGithubPat()) || blank(member.getGithubUsername())) return 0;

        List<String> repos = config.getGithubRepos();
        if (repos == null || repos.isEmpty()) return 0;

        String since = date + "T00:00:00Z";
        String until = date + "T23:59:59Z";
        int total = 0;

        for (String repo : repos) {
            String fullRepo = repo.contains("/") ? repo : config.getGithubOrg() + "/" + repo;
            String url = "https://api.github.com/repos/" + fullRepo + "/commits"
                    + "?author=" + member.getGithubUsername()
                    + "&since=" + since
                    + "&until=" + until
                    + "&per_page=100";

            JsonNode commits = get(url, config.getGithubPat());
            if (commits != null && commits.isArray()) {
                total += commits.size();
                log.debug("GitHub commits in {} for {}: {}", fullRepo, member.getGithubUsername(), commits.size());
            }
        }

        return total;
    }

    public int fetchOpenPrCount(TeamMember member) {
        WatchConfig config = configStore.get();
        if (blank(config.getGithubPat()) || blank(member.getGithubUsername())) return 0;

        String q = URLEncoder.encode(
                "author:" + member.getGithubUsername() + " type:pr state:open",
                StandardCharsets.UTF_8);
        String url = "https://api.github.com/search/issues?q=" + q + "&per_page=1";

        JsonNode root = get(url, config.getGithubPat());
        if (root == null) return 0;
        return root.path("total_count").asInt(0);
    }

    private JsonNode get(String url, String pat) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Authorization", "token " + pat)
                .header("Accept", "application/vnd.github.v3+json")
                .GET()
                .build();

        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 401 || response.statusCode() == 403) {
                log.error("GitHub auth failed (HTTP {})", response.statusCode());
                return null;
            }
            if (response.statusCode() != 200) {
                log.warn("GitHub returned HTTP {} for {}", response.statusCode(), url);
                return null;
            }
            return mapper.readTree(response.body());
        } catch (Exception e) {
            log.error("GitHub request error for {}", url, e);
            return null;
        }
    }

    private boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
