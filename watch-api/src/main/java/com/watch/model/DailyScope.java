package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class DailyScope {
    private LocalDate date;
    private List<ScopeEntry> entries;
    /** True when this scope was auto-carried from the previous day's incomplete tickets. */
    private boolean carriedForward;

    public DailyScope() {}

    public static DailyScope empty(LocalDate date) {
        DailyScope s = new DailyScope();
        s.date = date;
        s.entries = new ArrayList<>();
        return s;
    }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public List<ScopeEntry> getEntries() { return entries; }
    public void setEntries(List<ScopeEntry> entries) { this.entries = entries; }
    public boolean isCarriedForward() { return carriedForward; }
    public void setCarriedForward(boolean carriedForward) { this.carriedForward = carriedForward; }

    public List<String> keysForMember(String memberId) {
        return entries.stream()
                .filter(e -> memberId.equals(e.getMemberId()))
                .findFirst()
                .map(ScopeEntry::getJiraKeys)
                .orElse(List.of());
    }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final DailyScope s = new DailyScope();
        public Builder date(LocalDate v) { s.date = v; return this; }
        public Builder entries(List<ScopeEntry> v) { s.entries = v; return this; }
        public Builder carriedForward(boolean v) { s.carriedForward = v; return this; }
        public DailyScope build() { return s; }
    }
}
