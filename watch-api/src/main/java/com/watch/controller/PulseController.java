package com.watch.controller;

import com.watch.model.DayPulse;
import com.watch.scheduler.PulseRefreshScheduler;
import com.watch.storage.PulseStore;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/pulse")
public class PulseController {

    private final PulseStore store;
    private final PulseRefreshScheduler scheduler;

    public PulseController(PulseStore store, PulseRefreshScheduler scheduler) {
        this.store = store;
        this.scheduler = scheduler;
    }

    @GetMapping("/{date}")
    public DayPulse get(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return store.getOrEmpty(date);
    }

    /** Returns pulse snapshots for a date range (max 31 days). */
    @GetMapping
    public List<DayPulse> getRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if (from.isAfter(to)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "'from' must be before 'to'");
        if (from.plusDays(31).isBefore(to)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Range may not exceed 31 days");
        return store.getRange(from, to);
    }

    @PostMapping("/{date}/refresh")
    public DayPulse refresh(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        scheduler.refreshForDate(date);
        return store.getOrEmpty(date);
    }
}
