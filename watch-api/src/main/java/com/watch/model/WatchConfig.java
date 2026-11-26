package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class WatchConfig {
    private String jiraUrl;
    private String jiraApiKey;
    private String jiraProject;
    private Integer jiraSprintBoardId;
    private String githubPat;
    private String githubOrg;
    private List<String> githubRepos;
    private String bitbucketAppPassword;
    private String bitbucketWorkspace;
    private String slackWebhookUrl;
    private String anthropicApiKey;
    private String digestTime;
    private String digestChannel;
    private int refreshIntervalMinutes;
}
