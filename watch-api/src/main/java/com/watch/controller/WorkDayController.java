package com.watch.controller;

import com.watch.model.WorkDay;
import com.watch.storage.WorkDayStore;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/days")
@RequiredArgsConstructor
public class WorkDayController {

    private final WorkDayStore store;

    @GetMapping("/{date}")
    public WorkDay get(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return store.getOrEmpty(date);
    }
}
