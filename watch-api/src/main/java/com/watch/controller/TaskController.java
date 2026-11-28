package com.watch.controller;

import com.watch.model.Task;
import com.watch.model.TaskStatus;
import com.watch.model.WorkDay;
import com.watch.storage.WorkDayStore;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/days/{date}/tasks")
public class TaskController {

    private final WorkDayStore store;

    public TaskController(WorkDayStore store) {
        this.store = store;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Task add(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestBody Task request) {
        WorkDay day = store.getOrEmpty(date);
        Task task = Task.builder()
                .id(UUID.randomUUID().toString())
                .title(request.getTitle())
                .status(request.getStatus() != null ? request.getStatus() : TaskStatus.TODO)
                .priority(request.getPriority())
                .jiraKey(request.getJiraKey())
                .createdAt(LocalDateTime.now())
                .build();
        day.getTasks().add(task);
        store.save(day);
        return task;
    }

    @PutMapping("/{id}")
    public Task update(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @PathVariable String id,
            @RequestBody Task request) {
        WorkDay day = store.getOrEmpty(date);
        Task task = day.getTasks().stream()
                .filter(t -> t.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (request.getTitle() != null) task.setTitle(request.getTitle());
        if (request.getPriority() != null) task.setPriority(request.getPriority());
        if (request.getJiraKey() != null) task.setJiraKey(request.getJiraKey());
        if (request.getStatus() != null) {
            task.setStatus(request.getStatus());
            if (request.getStatus() == TaskStatus.DONE && task.getCompletedAt() == null) {
                task.setCompletedAt(LocalDateTime.now());
            }
        }
        store.save(day);
        return task;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @PathVariable String id) {
        WorkDay day = store.getOrEmpty(date);
        if (!day.getTasks().removeIf(t -> t.getId().equals(id))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        store.save(day);
    }
}
