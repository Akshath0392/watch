package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class WorkDay {
    private LocalDate date;
    private List<Task> tasks;
    private List<CalendarEvent> calendarEvents;

    public WorkDay() {}

    public WorkDay(LocalDate date, List<Task> tasks, List<CalendarEvent> calendarEvents) {
        this.date = date;
        this.tasks = tasks;
        this.calendarEvents = calendarEvents;
    }

    public static WorkDay empty(LocalDate date) {
        return new WorkDay(date, new ArrayList<>(), new ArrayList<>());
    }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public List<Task> getTasks() { return tasks; }
    public void setTasks(List<Task> tasks) { this.tasks = tasks; }
    public List<CalendarEvent> getCalendarEvents() { return calendarEvents; }
    public void setCalendarEvents(List<CalendarEvent> calendarEvents) { this.calendarEvents = calendarEvents; }
}
