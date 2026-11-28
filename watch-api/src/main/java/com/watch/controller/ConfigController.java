package com.watch.controller;

import com.watch.model.WatchConfig;
import com.watch.storage.ConfigStore;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/config")
public class ConfigController {

    private static final String MASKED = "••••••";

    private final ConfigStore store;

    public ConfigController(ConfigStore store) {
        this.store = store;
    }

    @GetMapping
    public WatchConfig get() {
        WatchConfig config = store.get();
        if (config.getJiraApiKey() != null) config.setJiraApiKey(MASKED);
        if (config.getGithubPat() != null) config.setGithubPat(MASKED);
        if (config.getBitbucketAppPassword() != null) config.setBitbucketAppPassword(MASKED);
        if (config.getGoogleClientSecret() != null) config.setGoogleClientSecret(MASKED);
        if (config.getGoogleRefreshToken() != null) config.setGoogleRefreshToken(MASKED);
        if (config.getAnthropicApiKey() != null) config.setAnthropicApiKey(MASKED);
        return config;
    }

    @PutMapping
    public WatchConfig update(@RequestBody WatchConfig request) {
        WatchConfig existing = store.get();
        if (request.getJiraUrl() != null) existing.setJiraUrl(request.getJiraUrl());
        if (request.getJiraEmail() != null) existing.setJiraEmail(request.getJiraEmail());
        if (request.getJiraApiKey() != null && !request.getJiraApiKey().startsWith("•")) existing.setJiraApiKey(request.getJiraApiKey());
        if (request.getJiraJql() != null) existing.setJiraJql(request.getJiraJql());
        if (request.getGithubPat() != null && !request.getGithubPat().startsWith("•")) existing.setGithubPat(request.getGithubPat());
        if (request.getGithubOrg() != null) existing.setGithubOrg(request.getGithubOrg());
        if (request.getGithubRepos() != null) existing.setGithubRepos(request.getGithubRepos());
        if (request.getBitbucketAppPassword() != null && !request.getBitbucketAppPassword().startsWith("•")) existing.setBitbucketAppPassword(request.getBitbucketAppPassword());
        if (request.getBitbucketWorkspace() != null) existing.setBitbucketWorkspace(request.getBitbucketWorkspace());
        if (request.getBitbucketRepos() != null) existing.setBitbucketRepos(request.getBitbucketRepos());
        if (request.getGoogleClientId() != null) existing.setGoogleClientId(request.getGoogleClientId());
        if (request.getGoogleClientSecret() != null && !request.getGoogleClientSecret().startsWith("•")) existing.setGoogleClientSecret(request.getGoogleClientSecret());
        if (request.getGoogleRefreshToken() != null && !request.getGoogleRefreshToken().startsWith("•")) existing.setGoogleRefreshToken(request.getGoogleRefreshToken());
        if (request.getSlackWebhookUrl() != null) existing.setSlackWebhookUrl(request.getSlackWebhookUrl());
        if (request.getAnthropicApiKey() != null && !request.getAnthropicApiKey().startsWith("•")) existing.setAnthropicApiKey(request.getAnthropicApiKey());
        if (request.getDigestTime() != null) existing.setDigestTime(request.getDigestTime());
        if (request.getDigestChannel() != null) existing.setDigestChannel(request.getDigestChannel());
        store.save(existing);
        return get();
    }
}
