package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;
import java.time.LocalDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public class EodDigest {
    private LocalDate date;
    private DigestStatus status;
    private String draftContent;
    private String approvedContent;
    private String slackChannel;
    private LocalDateTime createdAt;
    private LocalDateTime approvedAt;
    private LocalDateTime sentAt;

    public EodDigest() {}

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public DigestStatus getStatus() { return status; }
    public void setStatus(DigestStatus status) { this.status = status; }
    public String getDraftContent() { return draftContent; }
    public void setDraftContent(String draftContent) { this.draftContent = draftContent; }
    public String getApprovedContent() { return approvedContent; }
    public void setApprovedContent(String approvedContent) { this.approvedContent = approvedContent; }
    public String getSlackChannel() { return slackChannel; }
    public void setSlackChannel(String slackChannel) { this.slackChannel = slackChannel; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }
    public LocalDateTime getSentAt() { return sentAt; }
    public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final EodDigest d = new EodDigest();
        public Builder date(LocalDate v) { d.date = v; return this; }
        public Builder status(DigestStatus v) { d.status = v; return this; }
        public Builder draftContent(String v) { d.draftContent = v; return this; }
        public Builder approvedContent(String v) { d.approvedContent = v; return this; }
        public Builder slackChannel(String v) { d.slackChannel = v; return this; }
        public Builder createdAt(LocalDateTime v) { d.createdAt = v; return this; }
        public Builder approvedAt(LocalDateTime v) { d.approvedAt = v; return this; }
        public Builder sentAt(LocalDateTime v) { d.sentAt = v; return this; }
        public EodDigest build() { return d; }
    }
}
