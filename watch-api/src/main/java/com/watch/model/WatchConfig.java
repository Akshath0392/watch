package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class WatchConfig {
    private String jiraUrl;
    private String jiraEmail;
    private String jiraApiKey;
    private String jiraJql;
    private String githubPat;
    private String githubOrg;
    private List<String> githubRepos;
    private String bitbucketAppPassword;
    private String bitbucketWorkspace;
    private List<String> bitbucketRepos;
    private String googleClientId;
    private String googleClientSecret;
    private String googleRefreshToken;
    private String slackWebhookUrl;
    private String anthropicApiKey;
    private String digestTime;
    private String digestChannel;
    private int refreshIntervalMinutes;

    public WatchConfig() {}

    public String getJiraUrl() { return jiraUrl; }
    public void setJiraUrl(String jiraUrl) { this.jiraUrl = jiraUrl; }
    public String getJiraEmail() { return jiraEmail; }
    public void setJiraEmail(String jiraEmail) { this.jiraEmail = jiraEmail; }
    public String getJiraApiKey() { return jiraApiKey; }
    public void setJiraApiKey(String jiraApiKey) { this.jiraApiKey = jiraApiKey; }
    public String getJiraJql() { return jiraJql; }
    public void setJiraJql(String jiraJql) { this.jiraJql = jiraJql; }
    public String getGithubPat() { return githubPat; }
    public void setGithubPat(String githubPat) { this.githubPat = githubPat; }
    public String getGithubOrg() { return githubOrg; }
    public void setGithubOrg(String githubOrg) { this.githubOrg = githubOrg; }
    public List<String> getGithubRepos() { return githubRepos; }
    public void setGithubRepos(List<String> githubRepos) { this.githubRepos = githubRepos; }
    public String getBitbucketAppPassword() { return bitbucketAppPassword; }
    public void setBitbucketAppPassword(String bitbucketAppPassword) { this.bitbucketAppPassword = bitbucketAppPassword; }
    public String getBitbucketWorkspace() { return bitbucketWorkspace; }
    public void setBitbucketWorkspace(String bitbucketWorkspace) { this.bitbucketWorkspace = bitbucketWorkspace; }
    public List<String> getBitbucketRepos() { return bitbucketRepos; }
    public void setBitbucketRepos(List<String> bitbucketRepos) { this.bitbucketRepos = bitbucketRepos; }
    public String getGoogleClientId() { return googleClientId; }
    public void setGoogleClientId(String googleClientId) { this.googleClientId = googleClientId; }
    public String getGoogleClientSecret() { return googleClientSecret; }
    public void setGoogleClientSecret(String googleClientSecret) { this.googleClientSecret = googleClientSecret; }
    public String getGoogleRefreshToken() { return googleRefreshToken; }
    public void setGoogleRefreshToken(String googleRefreshToken) { this.googleRefreshToken = googleRefreshToken; }
    public String getSlackWebhookUrl() { return slackWebhookUrl; }
    public void setSlackWebhookUrl(String slackWebhookUrl) { this.slackWebhookUrl = slackWebhookUrl; }
    public String getAnthropicApiKey() { return anthropicApiKey; }
    public void setAnthropicApiKey(String anthropicApiKey) { this.anthropicApiKey = anthropicApiKey; }
    public String getDigestTime() { return digestTime; }
    public void setDigestTime(String digestTime) { this.digestTime = digestTime; }
    public String getDigestChannel() { return digestChannel; }
    public void setDigestChannel(String digestChannel) { this.digestChannel = digestChannel; }
    public int getRefreshIntervalMinutes() { return refreshIntervalMinutes; }
    public void setRefreshIntervalMinutes(int refreshIntervalMinutes) { this.refreshIntervalMinutes = refreshIntervalMinutes; }
}
