package com.watch.controller;

import com.watch.model.DayPulse;
import com.watch.scheduler.PulseRefreshScheduler;
import com.watch.storage.PulseStore;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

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

    @PostMapping("/{date}/refresh")
    public DayPulse refresh(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        scheduler.refreshForDate(date);
        return store.getOrEmpty(date);
    }
}
