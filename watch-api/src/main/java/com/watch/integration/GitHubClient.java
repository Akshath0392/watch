package com.watch.integration;

import com.watch.model.TeamMember;
import com.watch.storage.ConfigStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.http.HttpClient;
import java.time.LocalDate;

@Slf4j
@Component
@RequiredArgsConstructor
public class GitHubClient {

    private final ConfigStore configStore;
    private final HttpClient http = HttpClient.newHttpClient();

    public int fetchCommitCount(TeamMember member, LocalDate date) {
        // TODO: GET /repos/{org}/{repo}/commits?author={username}&since={date}T00:00:00Z&until={date}T23:59:59Z
        log.debug("Fetching GitHub commits for {} on {}", member.getGithubUsername(), date);
        return 0;
    }

    public int fetchOpenPrCount(TeamMember member) {
        // TODO: GET /search/issues?q=author:{username}+type:pr+state:open
        return 0;
    }
}
