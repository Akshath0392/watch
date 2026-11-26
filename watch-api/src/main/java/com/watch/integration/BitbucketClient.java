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
public class BitbucketClient {

    private final ConfigStore configStore;
    private final HttpClient http = HttpClient.newHttpClient();

    public int fetchCommitCount(TeamMember member, LocalDate date) {
        // TODO: GET /2.0/repositories/{workspace}/{repo}/commits?include={author}
        log.debug("Fetching Bitbucket commits for {} on {}", member.getBitbucketUsername(), date);
        return 0;
    }

    public int fetchOpenPrCount(TeamMember member) {
        // TODO: GET /2.0/repositories/{workspace}/{repo}/pullrequests?q=author.nickname="{username}"+AND+state="OPEN"
        return 0;
    }
}
