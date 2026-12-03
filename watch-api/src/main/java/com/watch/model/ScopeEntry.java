package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ScopeEntry {
    private String memberId;
    private List<String> jiraKeys;

    public ScopeEntry() {}

    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }
    public List<String> getJiraKeys() { return jiraKeys; }
    public void setJiraKeys(List<String> jiraKeys) { this.jiraKeys = jiraKeys; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final ScopeEntry e = new ScopeEntry();
        public Builder memberId(String v) { e.memberId = v; return this; }
        public Builder jiraKeys(List<String> v) { e.jiraKeys = v; return this; }
        public ScopeEntry build() { return e; }
    }

    public static ScopeEntry forMember(String memberId) {
        ScopeEntry e = new ScopeEntry();
        e.memberId = memberId;
        e.jiraKeys = new ArrayList<>();
        return e;
    }
}
