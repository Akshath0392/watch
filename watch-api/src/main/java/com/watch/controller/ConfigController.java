package com.watch.controller;

import com.watch.model.WatchConfig;
import com.watch.storage.ConfigStore;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/config")
@RequiredArgsConstructor
public class ConfigController {

    private static final String MASKED = "••••••";

    private final ConfigStore store;

    @GetMapping
    public WatchConfig get() {
        WatchConfig config = store.get();
        if (config.getJiraApiKey() != null) config.setJiraApiKey(MASKED);
        if (config.getGithubPat() != null) config.setGithubPat(MASKED);
        if (config.getBitbucketAppPassword() != null) config.setBitbucketAppPassword(MASKED);
        if (config.getAnthropicApiKey() != null) config.setAnthropicApiKey(MASKED);
        return config;
    }

    @PutMapping
    public WatchConfig update(@RequestBody WatchConfig request) {
        WatchConfig existing = store.get();
        if (request.getJiraUrl() != null) existing.setJiraUrl(request.getJiraUrl());
        if (request.getJiraApiKey() != null && !request.getJiraApiKey().startsWith("•")) existing.setJiraApiKey(request.getJiraApiKey());
        if (request.getJiraProject() != null) existing.setJiraProject(request.getJiraProject());
        if (request.getJiraSprintBoardId() != null) existing.setJiraSprintBoardId(request.getJiraSprintBoardId());
        if (request.getGithubPat() != null && !request.getGithubPat().startsWith("•")) existing.setGithubPat(request.getGithubPat());
        if (request.getGithubOrg() != null) existing.setGithubOrg(request.getGithubOrg());
        if (request.getGithubRepos() != null) existing.setGithubRepos(request.getGithubRepos());
        if (request.getBitbucketAppPassword() != null && !request.getBitbucketAppPassword().startsWith("•")) existing.setBitbucketAppPassword(request.getBitbucketAppPassword());
        if (request.getBitbucketWorkspace() != null) existing.setBitbucketWorkspace(request.getBitbucketWorkspace());
        if (request.getSlackWebhookUrl() != null) existing.setSlackWebhookUrl(request.getSlackWebhookUrl());
        if (request.getAnthropicApiKey() != null && !request.getAnthropicApiKey().startsWith("•")) existing.setAnthropicApiKey(request.getAnthropicApiKey());
        if (request.getDigestTime() != null) existing.setDigestTime(request.getDigestTime());
        if (request.getDigestChannel() != null) existing.setDigestChannel(request.getDigestChannel());
        store.save(existing);
        return get();
    }
}
