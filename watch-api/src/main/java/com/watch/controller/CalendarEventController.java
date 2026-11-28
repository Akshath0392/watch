package com.watch.controller;

import com.watch.model.CalendarEvent;
import com.watch.model.WorkDay;
import com.watch.storage.WorkDayStore;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/days/{date}/events")
public class CalendarEventController {

    private final WorkDayStore store;

    public CalendarEventController(WorkDayStore store) {
        this.store = store;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CalendarEvent add(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestBody CalendarEvent request) {
        WorkDay day = store.getOrEmpty(date);
        CalendarEvent event = CalendarEvent.builder()
                .id(UUID.randomUUID().toString())
                .title(request.getTitle())
                .startsAt(request.getStartsAt())
                .endsAt(request.getEndsAt())
                .eventType(request.getEventType())
                .attendeeCount(request.getAttendeeCount())
                .build();
        day.getCalendarEvents().add(event);
        store.save(day);
        return event;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @PathVariable String id) {
        WorkDay day = store.getOrEmpty(date);
        if (!day.getCalendarEvents().removeIf(e -> e.getId().equals(id))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        store.save(day);
    }
}
