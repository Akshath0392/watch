package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TeamMember {
    private String id;
    private String name;
    private String email;
    private String jiraAccountId;
    private String githubUsername;
    private String bitbucketUsername;
    private String slackId;

    public TeamMember() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getJiraAccountId() { return jiraAccountId; }
    public void setJiraAccountId(String jiraAccountId) { this.jiraAccountId = jiraAccountId; }
    public String getGithubUsername() { return githubUsername; }
    public void setGithubUsername(String githubUsername) { this.githubUsername = githubUsername; }
    public String getBitbucketUsername() { return bitbucketUsername; }
    public void setBitbucketUsername(String bitbucketUsername) { this.bitbucketUsername = bitbucketUsername; }
    public String getSlackId() { return slackId; }
    public void setSlackId(String slackId) { this.slackId = slackId; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final TeamMember m = new TeamMember();
        public Builder id(String v) { m.id = v; return this; }
        public Builder name(String v) { m.name = v; return this; }
        public Builder email(String v) { m.email = v; return this; }
        public Builder jiraAccountId(String v) { m.jiraAccountId = v; return this; }
        public Builder githubUsername(String v) { m.githubUsername = v; return this; }
        public Builder bitbucketUsername(String v) { m.bitbucketUsername = v; return this; }
        public Builder slackId(String v) { m.slackId = v; return this; }
        public TeamMember build() { return m; }
    }
}
