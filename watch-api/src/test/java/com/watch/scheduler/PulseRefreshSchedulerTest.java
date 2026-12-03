package com.watch.scheduler;

import com.watch.integration.BitbucketClient;
import com.watch.integration.GitHubClient;
import com.watch.integration.JiraClient;
import com.watch.model.DailyScope;
import com.watch.model.DayPulse;
import com.watch.model.PulseFlag;
import com.watch.model.ScopeEntry;
import com.watch.model.TeamMember;
import com.watch.model.TicketProgress;
import com.watch.model.TicketWatchState;
import com.watch.storage.PulseStore;
import com.watch.storage.ScopeStore;
import com.watch.storage.TeamStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PulseRefreshSchedulerTest {

    @Mock JiraClient jira;
    @Mock GitHubClient github;
    @Mock BitbucketClient bitbucket;
    @Mock TeamStore teamStore;
    @Mock PulseStore pulseStore;
    @Mock ScopeStore scopeStore;

    PulseRefreshScheduler scheduler;

    static final LocalDate TODAY = LocalDate.of(2026, 12, 1);

    @BeforeEach
    void setUp() {
        scheduler = new PulseRefreshScheduler(jira, github, bitbucket, teamStore, pulseStore, scopeStore);
        // Default: no scope set for today, no scope yesterday
        when(scopeStore.getOrCarryForward(any())).thenReturn(DailyScope.empty(TODAY));
        when(scopeStore.find(any())).thenReturn(Optional.empty());
    }

    @Test
    void savesEmptyPulseWhenNoMembers() {
        when(teamStore.getAll()).thenReturn(List.of());

        scheduler.refreshForDate(TODAY);

        ArgumentCaptor<DayPulse> cap = ArgumentCaptor.forClass(DayPulse.class);
        verify(pulseStore).save(cap.capture());
        assertThat(cap.getValue().getSnapshots()).isEmpty();
        assertThat(cap.getValue().getDate()).isEqualTo(TODAY);
    }

    @Test
    void flagsNO_COMMITS_WITH_OPEN_ISSUES_whenInProgressAndNoCommits() {
        TeamMember m = githubMember();
        when(teamStore.getAll()).thenReturn(List.of(m));
        when(jira.fetchIssueCounts(m)).thenReturn(new int[]{0, 1, 0});
        when(jira.fetchBlockers(m)).thenReturn(List.of());
        when(github.fetchCommitCount(eq(m), any())).thenReturn(0);
        when(github.fetchOpenPrCount(m)).thenReturn(0);

        scheduler.refreshForDate(TODAY);

        var snapshot = capturedPulse().getSnapshots().get(0);
        assertThat(snapshot.getFlags()).contains(PulseFlag.NO_COMMITS_WITH_OPEN_ISSUES);
        assertThat(snapshot.getInProgressIssues()).isEqualTo(1);
        assertThat(snapshot.getCommitsToday()).isEqualTo(0);
    }

    @Test
    void noNO_COMMITS_flag_whenInProgressButHasCommits() {
        TeamMember m = githubMember();
        when(teamStore.getAll()).thenReturn(List.of(m));
        when(jira.fetchIssueCounts(m)).thenReturn(new int[]{0, 1, 0});
        when(jira.fetchBlockers(m)).thenReturn(List.of());
        when(github.fetchCommitCount(eq(m), any())).thenReturn(3);
        when(github.fetchOpenPrCount(m)).thenReturn(1);

        scheduler.refreshForDate(TODAY);

        assertThat(capturedPulse().getSnapshots().get(0).getFlags())
            .doesNotContain(PulseFlag.NO_COMMITS_WITH_OPEN_ISSUES);
    }

    @Test
    void flagsBLOCKED_ISSUE_STALE_whenMemberHasBlockedIssues() {
        TeamMember m = githubMember();
        when(teamStore.getAll()).thenReturn(List.of(m));
        when(jira.fetchIssueCounts(m)).thenReturn(new int[]{0, 0, 2});
        when(jira.fetchBlockers(m)).thenReturn(List.of("ENG-1: Stuck"));
        when(github.fetchCommitCount(eq(m), any())).thenReturn(0);
        when(github.fetchOpenPrCount(m)).thenReturn(0);

        scheduler.refreshForDate(TODAY);

        var snapshot = capturedPulse().getSnapshots().get(0);
        assertThat(snapshot.getFlags()).contains(PulseFlag.BLOCKED_ISSUE_STALE);
        assertThat(snapshot.getBlockedIssues()).isEqualTo(2);
        assertThat(snapshot.getBlockers()).containsExactly("ENG-1: Stuck");
    }

    @Test
    void commitAndIssueMetricsAreHealthy_scopeNotSetIsOnlyFlag() {
        TeamMember m = githubMember();
        when(teamStore.getAll()).thenReturn(List.of(m));
        when(jira.fetchIssueCounts(m)).thenReturn(new int[]{2, 1, 0});
        when(jira.fetchBlockers(m)).thenReturn(List.of());
        when(github.fetchCommitCount(eq(m), any())).thenReturn(5);
        when(github.fetchOpenPrCount(m)).thenReturn(2);

        scheduler.refreshForDate(TODAY);

        var flags = capturedPulse().getSnapshots().get(0).getFlags();
        assertThat(flags).doesNotContain(PulseFlag.NO_COMMITS_WITH_OPEN_ISSUES);
        assertThat(flags).doesNotContain(PulseFlag.BLOCKED_ISSUE_STALE);
        // No scope was configured — SCOPE_NOT_SET is the only expected flag
        assertThat(flags).containsExactly(PulseFlag.SCOPE_NOT_SET);
    }

    @Test
    void usesBitbucketWhenNoGithubUsername() {
        TeamMember m = TeamMember.builder().id("m1").name("Bob")
            .bitbucketUsername("bob-bb").build();
        when(teamStore.getAll()).thenReturn(List.of(m));
        when(jira.fetchIssueCounts(m)).thenReturn(new int[]{0, 0, 0});
        when(jira.fetchBlockers(m)).thenReturn(List.of());
        when(bitbucket.fetchCommitCount(eq(m), any())).thenReturn(2);
        when(bitbucket.fetchOpenPrCount(m)).thenReturn(0);

        scheduler.refreshForDate(TODAY);

        verify(bitbucket).fetchCommitCount(eq(m), any());
        verify(bitbucket).fetchOpenPrCount(m);
        verifyNoInteractions(github);
    }

    @Test
    void flagsSCOPE_NOT_SET_whenNoScopeConfigured() {
        TeamMember m = githubMember();
        when(teamStore.getAll()).thenReturn(List.of(m));
        when(jira.fetchIssueCounts(m)).thenReturn(new int[]{0, 0, 0});
        when(jira.fetchBlockers(m)).thenReturn(List.of());
        when(github.fetchCommitCount(eq(m), any())).thenReturn(0);
        when(github.fetchOpenPrCount(m)).thenReturn(0);

        scheduler.refreshForDate(TODAY);

        assertThat(capturedPulse().getSnapshots().get(0).getFlags()).contains(PulseFlag.SCOPE_NOT_SET);
    }

    @Test
    void flagsNO_PROGRESS_ON_SCOPE_whenAllScopeTicketsNotStarted() {
        TeamMember m = githubMember();
        when(teamStore.getAll()).thenReturn(List.of(m));

        DailyScope scope = DailyScope.builder()
                .date(TODAY)
                .entries(List.of(ScopeEntry.builder()
                        .memberId("m1")
                        .jiraKeys(List.of("ENG-10", "ENG-11"))
                        .build()))
                .carriedForward(false)
                .build();
        when(scopeStore.getOrCarryForward(TODAY)).thenReturn(scope);

        when(jira.fetchIssueCounts(m)).thenReturn(new int[]{2, 0, 0});
        when(jira.fetchBlockers(m)).thenReturn(List.of());
        when(github.fetchCommitCount(eq(m), any())).thenReturn(0);
        when(github.fetchOpenPrCount(m)).thenReturn(0);
        when(jira.fetchTicketProgress(eq(List.of("ENG-10", "ENG-11")), any())).thenReturn(List.of(
                ticket("ENG-10", TicketWatchState.NOT_STARTED),
                ticket("ENG-11", TicketWatchState.NOT_STARTED)
        ));

        scheduler.refreshForDate(TODAY);

        var snapshot = capturedPulse().getSnapshots().get(0);
        assertThat(snapshot.getFlags()).contains(PulseFlag.NO_PROGRESS_ON_SCOPE);
        assertThat(snapshot.getScopePlanned()).isEqualTo(2);
        assertThat(snapshot.getScopeCompleted()).isEqualTo(0);
    }

    @Test
    void flagsSLIPPAGE_whenYesterdayKeyStillNotStarted() {
        TeamMember m = githubMember();
        when(teamStore.getAll()).thenReturn(List.of(m));

        DailyScope todayScope = DailyScope.builder()
                .date(TODAY)
                .entries(List.of(ScopeEntry.builder()
                        .memberId("m1")
                        .jiraKeys(List.of("ENG-5", "ENG-6"))
                        .build()))
                .carriedForward(false)
                .build();
        DailyScope yesterdayScope = DailyScope.builder()
                .date(TODAY.minusDays(1))
                .entries(List.of(ScopeEntry.builder()
                        .memberId("m1")
                        .jiraKeys(List.of("ENG-5")) // ENG-5 was planned yesterday
                        .build()))
                .carriedForward(false)
                .build();
        when(scopeStore.getOrCarryForward(TODAY)).thenReturn(todayScope);
        when(scopeStore.find(TODAY.minusDays(1))).thenReturn(Optional.of(yesterdayScope));

        when(jira.fetchIssueCounts(m)).thenReturn(new int[]{2, 0, 0});
        when(jira.fetchBlockers(m)).thenReturn(List.of());
        when(github.fetchCommitCount(eq(m), any())).thenReturn(2);
        when(github.fetchOpenPrCount(m)).thenReturn(0);
        // ENG-5 still NOT_STARTED today = slipped
        when(jira.fetchTicketProgress(eq(List.of("ENG-5", "ENG-6")), any())).thenReturn(List.of(
                ticket("ENG-5", TicketWatchState.NOT_STARTED),
                ticket("ENG-6", TicketWatchState.IN_PROGRESS)
        ));

        scheduler.refreshForDate(TODAY);

        var snapshot = capturedPulse().getSnapshots().get(0);
        assertThat(snapshot.getFlags()).contains(PulseFlag.SLIPPAGE);
        assertThat(snapshot.getScopeSlipped()).isEqualTo(1);
    }

    @Test
    void scopeCompletedAndDevDoneCountedCorrectly() {
        TeamMember m = githubMember();
        when(teamStore.getAll()).thenReturn(List.of(m));

        DailyScope scope = DailyScope.builder()
                .date(TODAY)
                .entries(List.of(ScopeEntry.builder()
                        .memberId("m1")
                        .jiraKeys(List.of("ENG-1", "ENG-2", "ENG-3"))
                        .build()))
                .carriedForward(false)
                .build();
        when(scopeStore.getOrCarryForward(TODAY)).thenReturn(scope);

        when(jira.fetchIssueCounts(m)).thenReturn(new int[]{0, 0, 0});
        when(jira.fetchBlockers(m)).thenReturn(List.of());
        when(github.fetchCommitCount(eq(m), any())).thenReturn(3);
        when(github.fetchOpenPrCount(m)).thenReturn(0);
        when(jira.fetchTicketProgress(any(), any())).thenReturn(List.of(
                ticket("ENG-1", TicketWatchState.DONE),
                ticket("ENG-2", TicketWatchState.DEV_DONE),
                ticket("ENG-3", TicketWatchState.IN_PROGRESS)
        ));

        scheduler.refreshForDate(TODAY);

        var snapshot = capturedPulse().getSnapshots().get(0);
        assertThat(snapshot.getScopePlanned()).isEqualTo(3);
        assertThat(snapshot.getScopeCompleted()).isEqualTo(1);
        assertThat(snapshot.getScopeDevDone()).isEqualTo(1);
        assertThat(snapshot.getFlags()).doesNotContain(PulseFlag.NO_PROGRESS_ON_SCOPE);
        assertThat(snapshot.getFlags()).doesNotContain(PulseFlag.SLIPPAGE);
    }

    @Test
    void flagsHIGH_WIP_whenMoreThanThreeInProgress() {
        TeamMember m = githubMember();
        when(teamStore.getAll()).thenReturn(List.of(m));
        when(jira.fetchIssueCounts(m)).thenReturn(new int[]{0, 4, 0});
        when(jira.fetchBlockers(m)).thenReturn(List.of());
        when(github.fetchCommitCount(eq(m), any())).thenReturn(2);
        when(github.fetchOpenPrCount(m)).thenReturn(0);

        scheduler.refreshForDate(TODAY);

        assertThat(capturedPulse().getSnapshots().get(0).getFlags()).contains(PulseFlag.HIGH_WIP);
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private TeamMember githubMember() {
        return TeamMember.builder().id("m1").name("Alice")
                .email("alice@co.com").githubUsername("alice-gh").build();
    }

    private TicketProgress ticket(String key, TicketWatchState state) {
        return TicketProgress.builder().jiraKey(key).summary("Summary " + key)
                .watchState(state).build();
    }

    private DayPulse capturedPulse() {
        ArgumentCaptor<DayPulse> cap = ArgumentCaptor.forClass(DayPulse.class);
        verify(pulseStore).save(cap.capture());
        return cap.getValue();
    }
}
