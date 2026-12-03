package com.watch.controller;

import com.watch.model.TeamConfig;
import com.watch.model.TeamMember;
import com.watch.storage.TeamStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TeamController.class)
class TeamControllerTest {

    @Autowired MockMvc mvc;
    @MockBean TeamStore store;

    static final String BASE = "/api/team/members";

    @BeforeEach
    void setUp() {
        when(store.get()).thenReturn(TeamConfig.empty());
    }

    @Test
    void listMembers_returnsEmptyArray() throws Exception {
        when(store.getAll()).thenReturn(List.of());
        mvc.perform(get(BASE))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void listMembers_returnsAll() throws Exception {
        TeamMember m = TeamMember.builder().id("m1").name("Alice").build();
        when(store.getAll()).thenReturn(List.of(m));

        mvc.perform(get(BASE))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value("m1"))
            .andExpect(jsonPath("$[0].name").value("Alice"));
    }

    @Test
    void addMember_returns201WithGeneratedId() throws Exception {
        mvc.perform(post(BASE)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Bob\",\"githubUsername\":\"bob-gh\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("Bob"))
            .andExpect(jsonPath("$.githubUsername").value("bob-gh"))
            .andExpect(jsonPath("$.id").isNotEmpty());
        verify(store).save(any());
    }

    @Test
    void updateMember_patchesFields() throws Exception {
        TeamConfig cfg = TeamConfig.empty();
        cfg.getMembers().add(TeamMember.builder().id("m1").name("Alice").build());
        when(store.get()).thenReturn(cfg);

        mvc.perform(put(BASE + "/m1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"jiraAccountId\":\"abc123\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Alice"))
            .andExpect(jsonPath("$.jiraAccountId").value("abc123"));
    }

    @Test
    void updateMember_returns404_whenNotFound() throws Exception {
        mvc.perform(put(BASE + "/nonexistent")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Ghost\"}"))
            .andExpect(status().isNotFound());
    }

    @Test
    void deleteMember_returns204() throws Exception {
        TeamConfig cfg = TeamConfig.empty();
        cfg.getMembers().add(TeamMember.builder().id("m1").name("Alice").build());
        when(store.get()).thenReturn(cfg);

        mvc.perform(delete(BASE + "/m1"))
            .andExpect(status().isNoContent());
        verify(store).save(any());
    }

    @Test
    void deleteMember_returns404_whenNotFound() throws Exception {
        mvc.perform(delete(BASE + "/missing"))
            .andExpect(status().isNotFound());
    }
}
