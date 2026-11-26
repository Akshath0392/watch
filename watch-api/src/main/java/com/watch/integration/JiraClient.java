package com.watch.integration;

import com.watch.model.TeamMember;
import com.watch.storage.ConfigStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.http.HttpClient;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class JiraClient {

    private final ConfigStore configStore;
    private final HttpClient http = HttpClient.newHttpClient();

    // returns [openIssues, inProgressIssues, blockedIssues]
    public int[] fetchIssueCounts(TeamMember member) {
        // TODO: GET /rest/api/3/search?jql=assignee={accountId} AND sprint in openSprints()
        log.debug("Fetching Jira issue counts for {}", member.getName());
        return new int[]{0, 0, 0};
    }

    public List<String> fetchBlockers(TeamMember member) {
        // TODO: filter issues where status = Blocked, return summaries
        return List.of();
    }
}
