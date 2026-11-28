package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Task {
    private String id;
    private String title;
    private TaskStatus status;
    private TaskPriority priority;
    private String jiraKey;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;

    public Task() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }
    public TaskPriority getPriority() { return priority; }
    public void setPriority(TaskPriority priority) { this.priority = priority; }
    public String getJiraKey() { return jiraKey; }
    public void setJiraKey(String jiraKey) { this.jiraKey = jiraKey; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final Task t = new Task();
        public Builder id(String v) { t.id = v; return this; }
        public Builder title(String v) { t.title = v; return this; }
        public Builder status(TaskStatus v) { t.status = v; return this; }
        public Builder priority(TaskPriority v) { t.priority = v; return this; }
        public Builder jiraKey(String v) { t.jiraKey = v; return this; }
        public Builder createdAt(LocalDateTime v) { t.createdAt = v; return this; }
        public Builder completedAt(LocalDateTime v) { t.completedAt = v; return this; }
        public Task build() { return t; }
    }
}
