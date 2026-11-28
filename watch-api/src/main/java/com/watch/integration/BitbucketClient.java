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
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;

@Component
public class BitbucketClient {

    private static final Logger log = LoggerFactory.getLogger(BitbucketClient.class);

    private final ConfigStore configStore;
    private final ObjectMapper mapper;
    private final HttpClient http = HttpClient.newHttpClient();

    public BitbucketClient(ConfigStore configStore, ObjectMapper mapper) {
        this.configStore = configStore;
        this.mapper = mapper;
    }

    public int fetchCommitCount(TeamMember member, LocalDate date) {
        WatchConfig config = configStore.get();
        if (!isConfigured(config) || blank(member.getBitbucketUsername())) return 0;

        List<String> repos = config.getBitbucketRepos();
        if (repos == null || repos.isEmpty()) return 0;

        int total = 0;
        for (String repo : repos) {
            String url = "https://api.bitbucket.org/2.0/repositories/"
                    + config.getBitbucketWorkspace() + "/" + repo
                    + "/commits?pagelen=100";

            JsonNode page = get(url, config.getBitbucketWorkspace(), config.getBitbucketAppPassword());
            if (page == null) continue;

            for (JsonNode commit : page.path("values")) {
                if (!onDate(commit.path("date").asText(""), date)) continue;
                String nickname = commit.path("author").path("user").path("nickname").asText("");
                if (member.getBitbucketUsername().equalsIgnoreCase(nickname)) {
                    total++;
                }
            }
            log.debug("Bitbucket commits in {} on {} for {}: {}", repo, date, member.getBitbucketUsername(), total);
        }

        return total;
    }

    public int fetchOpenPrCount(TeamMember member) {
        WatchConfig config = configStore.get();
        if (!isConfigured(config) || blank(member.getBitbucketUsername())) return 0;

        List<String> repos = config.getBitbucketRepos();
        if (repos == null || repos.isEmpty()) return 0;

        int total = 0;
        for (String repo : repos) {
            String q = URLEncoder.encode(
                    "author.nickname=\"" + member.getBitbucketUsername() + "\" AND state=\"OPEN\"",
                    StandardCharsets.UTF_8);
            String url = "https://api.bitbucket.org/2.0/repositories/"
                    + config.getBitbucketWorkspace() + "/" + repo
                    + "/pullrequests?q=" + q + "&pagelen=50";

            JsonNode page = get(url, config.getBitbucketWorkspace(), config.getBitbucketAppPassword());
            if (page == null) continue;

            JsonNode values = page.path("values");
            if (values.isArray()) total += values.size();
        }

        return total;
    }

    private JsonNode get(String url, String username, String appPassword) {
        byte[] creds = (username + ":" + appPassword).getBytes(StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Authorization", "Basic " + Base64.getEncoder().encodeToString(creds))
                .header("Accept", "application/json")
                .GET()
                .build();

        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("Bitbucket returned HTTP {} for {}", response.statusCode(), url);
                return null;
            }
            return mapper.readTree(response.body());
        } catch (Exception e) {
            log.error("Bitbucket request error for {}", url, e);
            return null;
        }
    }

    private boolean onDate(String isoDate, LocalDate date) {
        if (blank(isoDate)) return false;
        try {
            return OffsetDateTime.parse(isoDate).toLocalDate().equals(date);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isConfigured(WatchConfig config) {
        return !blank(config.getBitbucketWorkspace()) && !blank(config.getBitbucketAppPassword());
    }

    private boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
