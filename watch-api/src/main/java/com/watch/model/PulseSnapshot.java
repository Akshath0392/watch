package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class PulseSnapshot {
    private String memberId;
    private int openIssues;
    private int inProgressIssues;
    private int blockedIssues;
    private int commitsToday;
    private int prsOpen;
    private List<String> blockers;
    private List<PulseFlag> flags;

    public PulseSnapshot() {}

    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }
    public int getOpenIssues() { return openIssues; }
    public void setOpenIssues(int openIssues) { this.openIssues = openIssues; }
    public int getInProgressIssues() { return inProgressIssues; }
    public void setInProgressIssues(int inProgressIssues) { this.inProgressIssues = inProgressIssues; }
    public int getBlockedIssues() { return blockedIssues; }
    public void setBlockedIssues(int blockedIssues) { this.blockedIssues = blockedIssues; }
    public int getCommitsToday() { return commitsToday; }
    public void setCommitsToday(int commitsToday) { this.commitsToday = commitsToday; }
    public int getPrsOpen() { return prsOpen; }
    public void setPrsOpen(int prsOpen) { this.prsOpen = prsOpen; }
    public List<String> getBlockers() { return blockers; }
    public void setBlockers(List<String> blockers) { this.blockers = blockers; }
    public List<PulseFlag> getFlags() { return flags; }
    public void setFlags(List<PulseFlag> flags) { this.flags = flags; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final PulseSnapshot s = new PulseSnapshot();
        public Builder memberId(String v) { s.memberId = v; return this; }
        public Builder openIssues(int v) { s.openIssues = v; return this; }
        public Builder inProgressIssues(int v) { s.inProgressIssues = v; return this; }
        public Builder blockedIssues(int v) { s.blockedIssues = v; return this; }
        public Builder commitsToday(int v) { s.commitsToday = v; return this; }
        public Builder prsOpen(int v) { s.prsOpen = v; return this; }
        public Builder blockers(List<String> v) { s.blockers = v; return this; }
        public Builder flags(List<PulseFlag> v) { s.flags = v; return this; }
        public PulseSnapshot build() { return s; }
    }
}
