package com.watch.controller;

import com.watch.model.Task;
import com.watch.model.TaskStatus;
import com.watch.model.WorkDay;
import com.watch.storage.WorkDayStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TaskController.class)
class TaskControllerTest {

    @Autowired MockMvc mvc;
    @MockBean WorkDayStore store;

    static final LocalDate DATE = LocalDate.of(2026, 12, 1);
    static final String BASE = "/api/days/2026-12-01/tasks";

    @BeforeEach
    void setUp() {
        when(store.getOrEmpty(DATE)).thenReturn(WorkDay.empty(DATE));
    }

    @Test
    void addTask_returns201WithCreatedTask() throws Exception {
        mvc.perform(post(BASE)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Write tests\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.title").value("Write tests"))
            .andExpect(jsonPath("$.status").value("TODO"))
            .andExpect(jsonPath("$.id").isNotEmpty());
        verify(store).save(any());
    }

    @Test
    void addTask_defaultsStatusToTodo() throws Exception {
        mvc.perform(post(BASE)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"No status provided\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("TODO"));
    }

    @Test
    void addTask_respectsExplicitStatus() throws Exception {
        mvc.perform(post(BASE)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Already active\",\"status\":\"IN_PROGRESS\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void updateTask_setsCompletedAt_whenStatusBecomesONE() throws Exception {
        WorkDay day = WorkDay.empty(DATE);
        Task existing = Task.builder().id("t1").title("Old").status(TaskStatus.IN_PROGRESS).build();
        day.getTasks().add(existing);
        when(store.getOrEmpty(DATE)).thenReturn(day);

        mvc.perform(put(BASE + "/t1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"DONE\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DONE"))
            .andExpect(jsonPath("$.completedAt").isNotEmpty());
    }

    @Test
    void updateTask_returns404_whenNotFound() throws Exception {
        mvc.perform(put(BASE + "/nonexistent")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Updated\"}"))
            .andExpect(status().isNotFound());
    }

    @Test
    void deleteTask_returns204() throws Exception {
        WorkDay day = WorkDay.empty(DATE);
        day.getTasks().add(Task.builder().id("t1").title("Task").status(TaskStatus.TODO).build());
        when(store.getOrEmpty(DATE)).thenReturn(day);

        mvc.perform(delete(BASE + "/t1"))
            .andExpect(status().isNoContent());
        verify(store).save(any());
    }

    @Test
    void deleteTask_returns404_whenNotFound() throws Exception {
        mvc.perform(delete(BASE + "/missing"))
            .andExpect(status().isNotFound());
    }
}
