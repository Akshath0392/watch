package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class DayPulse {
    private LocalDate date;
    private LocalDateTime fetchedAt;
    private List<PulseSnapshot> snapshots;

    public DayPulse() {}

    public static DayPulse empty(LocalDate date) {
        DayPulse p = new DayPulse();
        p.date = date;
        p.snapshots = new ArrayList<>();
        return p;
    }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public LocalDateTime getFetchedAt() { return fetchedAt; }
    public void setFetchedAt(LocalDateTime fetchedAt) { this.fetchedAt = fetchedAt; }
    public List<PulseSnapshot> getSnapshots() { return snapshots; }
    public void setSnapshots(List<PulseSnapshot> snapshots) { this.snapshots = snapshots; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final DayPulse p = new DayPulse();
        public Builder date(LocalDate v) { p.date = v; return this; }
        public Builder fetchedAt(LocalDateTime v) { p.fetchedAt = v; return this; }
        public Builder snapshots(List<PulseSnapshot> v) { p.snapshots = v; return this; }
        public DayPulse build() { return p; }
    }
}
