package com.watch.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.watch.model.TeamMember;
import com.watch.model.WatchConfig;
import com.watch.storage.ConfigStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.http.HttpClient;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.BDDMockito.doReturn;

@ExtendWith(MockitoExtension.class)
class JiraClientTest {

    @Mock ConfigStore configStore;
    @Mock HttpClient httpClient;
    @SuppressWarnings("unchecked")
    @Mock HttpResponse<String> httpResponse;

    JiraClient client;

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        client = new JiraClient(configStore, mapper, httpClient);
    }

    // ── fetchIssueCounts ──────────────────────────────────────────────────

    @Test
    void returnsZerosWhenJiraNotConfigured() {
        when(configStore.get()).thenReturn(new WatchConfig());
        TeamMember m = TeamMember.builder().jiraAccountId("abc123").build();
        assertArrayEquals(new int[]{0, 0, 0}, client.fetchIssueCounts(m));
        verifyNoInteractions(httpClient);
    }

    @Test
    void returnsZerosWhenMemberHasNoJiraAccountId() {
        WatchConfig cfg = configuredConfig();
        when(configStore.get()).thenReturn(cfg);
        assertArrayEquals(new int[]{0, 0, 0}, client.fetchIssueCounts(TeamMember.builder().build()));
        verifyNoInteractions(httpClient);
    }

    @Test
    void countsOpenInProgressAndBlockedIssues() throws Exception {
        when(configStore.get()).thenReturn(configuredConfig());
        stubHttpResponse("""
            {"issues":[
              {"fields":{"status":{"statusCategory":{"key":"new"},"name":"To Do"}}},
              {"fields":{"status":{"statusCategory":{"key":"new"},"name":"Open"}}},
              {"fields":{"status":{"statusCategory":{"key":"indeterminate"},"name":"In Progress"}}},
              {"fields":{"status":{"statusCategory":{"key":"indeterminate"},"name":"Blocked"}}},
              {"fields":{"status":{"statusCategory":{"key":"done"},"name":"Done"}}}
            ]}""");

        int[] result = client.fetchIssueCounts(memberWithJira());
        // open=2, inProgress=2, blocked=1
        assertArrayEquals(new int[]{2, 2, 1}, result);
    }

    @Test
    void countsImpedimentAsBlocked() throws Exception {
        when(configStore.get()).thenReturn(configuredConfig());
        stubHttpResponse("""
            {"issues":[
              {"fields":{"status":{"statusCategory":{"key":"indeterminate"},"name":"Impediment"}}}
            ]}""");

        int[] result = client.fetchIssueCounts(memberWithJira());
        assertArrayEquals(new int[]{0, 1, 1}, result);
    }

    @Test
    void returnsZerosOnHttpError() throws Exception {
        when(configStore.get()).thenReturn(configuredConfig());
        when(httpResponse.statusCode()).thenReturn(401);
        when(httpResponse.body()).thenReturn("{\"error\":\"Unauthorized\"}");
        doReturn(httpResponse).when(httpClient).send(any(), any());

        assertArrayEquals(new int[]{0, 0, 0}, client.fetchIssueCounts(memberWithJira()));
    }

    // ── fetchBlockers ─────────────────────────────────────────────────────

    @Test
    void fetchBlockersReturnsOnlyBlockedIssues() throws Exception {
        when(configStore.get()).thenReturn(configuredConfig());
        stubHttpResponse("""
            {"issues":[
              {"key":"ENG-1","fields":{"summary":"Implement login","status":{"name":"In Progress"}}},
              {"key":"ENG-2","fields":{"summary":"Cannot deploy","status":{"name":"Blocked"}}},
              {"key":"ENG-3","fields":{"summary":"Setup CI","status":{"name":"Impediment"}}}
            ]}""");

        var blockers = client.fetchBlockers(memberWithJira());
        assertThat(blockers).containsExactlyInAnyOrder(
            "ENG-2: Cannot deploy",
            "ENG-3: Setup CI"
        );
    }

    @Test
    void fetchBlockersReturnsEmptyWhenNotConfigured() {
        when(configStore.get()).thenReturn(new WatchConfig());
        assertThat(client.fetchBlockers(memberWithJira())).isEmpty();
    }

    // ── scopedJql (via HTTP call inspection) ─────────────────────────────

    @Test
    void usesFallbackJqlWhenNoJiraJqlConfigured() throws Exception {
        WatchConfig cfg = configuredConfig(); // no jiraJql set
        when(configStore.get()).thenReturn(cfg);
        stubHttpResponse("{\"issues\":[]}");

        client.fetchIssueCounts(memberWithJira());

        var captor = org.mockito.ArgumentCaptor.forClass(java.net.http.HttpRequest.class);
        verify(httpClient).send(captor.capture(), any());
        assertThat(captor.getValue().uri().toString()).contains("sprint+in+openSprints");
    }

    @Test
    void usesCustomJqlWhenConfigured() throws Exception {
        WatchConfig cfg = configuredConfig();
        cfg.setJiraJql("project = ENG AND sprint in openSprints()");
        when(configStore.get()).thenReturn(cfg);
        stubHttpResponse("{\"issues\":[]}");

        client.fetchIssueCounts(memberWithJira());

        var captor = org.mockito.ArgumentCaptor.forClass(java.net.http.HttpRequest.class);
        verify(httpClient).send(captor.capture(), any());
        String uri = captor.getValue().uri().toString();
        assertThat(uri).contains("project+%3D+ENG");
        assertThat(uri).contains("assignee");
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private WatchConfig configuredConfig() {
        WatchConfig cfg = new WatchConfig();
        cfg.setJiraUrl("https://acme.atlassian.net");
        cfg.setJiraEmail("user@acme.com");
        cfg.setJiraApiKey("secret-key");
        return cfg;
    }

    private TeamMember memberWithJira() {
        return TeamMember.builder().id("m1").name("Alice").jiraAccountId("user-abc").build();
    }

    private void stubHttpResponse(String body) throws Exception {
        when(httpResponse.statusCode()).thenReturn(200);
        when(httpResponse.body()).thenReturn(body);
        doReturn(httpResponse).when(httpClient).send(any(), any());
    }
}
