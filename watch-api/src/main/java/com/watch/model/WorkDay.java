package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class WorkDay {
    private LocalDate date;
    private List<Task> tasks;
    private List<CalendarEvent> calendarEvents;

    public static WorkDay empty(LocalDate date) {
        return WorkDay.builder()
                .date(date)
                .tasks(new ArrayList<>())
                .calendarEvents(new ArrayList<>())
                .build();
    }
}
