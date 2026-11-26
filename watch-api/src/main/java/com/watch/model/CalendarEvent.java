package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CalendarEvent {
    private String id;
    private String title;
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;
    private String eventType;
    private int attendeeCount;
    private String googleEventId;
}
