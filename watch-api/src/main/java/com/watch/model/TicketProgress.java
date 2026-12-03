package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TicketProgress {
    private String jiraKey;
    private String summary;
    private TicketWatchState watchState;
    private String assigneeEmail;

    public TicketProgress() {}

    public String getJiraKey() { return jiraKey; }
    public void setJiraKey(String jiraKey) { this.jiraKey = jiraKey; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public TicketWatchState getWatchState() { return watchState; }
    public void setWatchState(TicketWatchState watchState) { this.watchState = watchState; }
    public String getAssigneeEmail() { return assigneeEmail; }
    public void setAssigneeEmail(String assigneeEmail) { this.assigneeEmail = assigneeEmail; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final TicketProgress t = new TicketProgress();
        public Builder jiraKey(String v) { t.jiraKey = v; return this; }
        public Builder summary(String v) { t.summary = v; return this; }
        public Builder watchState(TicketWatchState v) { t.watchState = v; return this; }
        public Builder assigneeEmail(String v) { t.assigneeEmail = v; return this; }
        public TicketProgress build() { return t; }
    }
}
