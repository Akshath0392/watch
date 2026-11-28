package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public class CalendarEvent {
    private String id;
    private String title;
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;
    private String eventType;
    private Integer attendeeCount;
    private String googleEventId;

    public CalendarEvent() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public LocalDateTime getStartsAt() { return startsAt; }
    public void setStartsAt(LocalDateTime startsAt) { this.startsAt = startsAt; }
    public LocalDateTime getEndsAt() { return endsAt; }
    public void setEndsAt(LocalDateTime endsAt) { this.endsAt = endsAt; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public Integer getAttendeeCount() { return attendeeCount; }
    public void setAttendeeCount(Integer attendeeCount) { this.attendeeCount = attendeeCount; }
    public String getGoogleEventId() { return googleEventId; }
    public void setGoogleEventId(String googleEventId) { this.googleEventId = googleEventId; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final CalendarEvent e = new CalendarEvent();
        public Builder id(String v) { e.id = v; return this; }
        public Builder title(String v) { e.title = v; return this; }
        public Builder startsAt(LocalDateTime v) { e.startsAt = v; return this; }
        public Builder endsAt(LocalDateTime v) { e.endsAt = v; return this; }
        public Builder eventType(String v) { e.eventType = v; return this; }
        public Builder attendeeCount(Integer v) { e.attendeeCount = v; return this; }
        public Builder googleEventId(String v) { e.googleEventId = v; return this; }
        public CalendarEvent build() { return e; }
    }
}
