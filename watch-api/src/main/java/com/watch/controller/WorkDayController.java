package com.watch.controller;

import com.watch.integration.CalendarClient;
import com.watch.model.CalendarEvent;
import com.watch.model.WorkDay;
import com.watch.storage.WorkDayStore;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/days")
public class WorkDayController {

    private final WorkDayStore store;
    private final CalendarClient calendarClient;

    public WorkDayController(WorkDayStore store, CalendarClient calendarClient) {
        this.store = store;
        this.calendarClient = calendarClient;
    }

    @GetMapping("/{date}")
    public WorkDay get(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return store.getOrEmpty(date);
    }

    @PostMapping("/{date}/sync-calendar")
    public WorkDay syncCalendar(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        List<CalendarEvent> events = calendarClient.fetchEvents(date);
        WorkDay day = store.getOrEmpty(date);
        day.setCalendarEvents(events);
        store.save(day);
        return day;
    }
}
