package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class TeamMember {
    private String id;
    private String name;
    private String jiraAccountId;
    private String githubUsername;
    private String bitbucketUsername;
    private String slackId;
}
