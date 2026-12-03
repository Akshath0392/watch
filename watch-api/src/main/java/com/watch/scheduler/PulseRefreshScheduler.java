package com.watch.scheduler;

import com.watch.integration.BitbucketClient;
import com.watch.integration.GitHubClient;
import com.watch.integration.JiraClient;
import com.watch.model.DailyScope;
import com.watch.model.DayPulse;
import com.watch.model.PulseFlag;
import com.watch.model.PulseSnapshot;
import com.watch.model.TeamMember;
import com.watch.model.TicketProgress;
import com.watch.model.TicketWatchState;
import com.watch.storage.PulseStore;
import com.watch.storage.ScopeStore;
import com.watch.storage.TeamStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class PulseRefreshScheduler {

    private static final Logger log = LoggerFactory.getLogger(PulseRefreshScheduler.class);

    private final JiraClient jira;
    private final GitHubClient github;
    private final BitbucketClient bitbucket;
    private final TeamStore teamStore;
    private final PulseStore pulseStore;
    private final ScopeStore scopeStore;

    public PulseRefreshScheduler(JiraClient jira, GitHubClient github, BitbucketClient bitbucket,
                                  TeamStore teamStore, PulseStore pulseStore, ScopeStore scopeStore) {
        this.jira = jira;
        this.github = github;
        this.bitbucket = bitbucket;
        this.teamStore = teamStore;
        this.pulseStore = pulseStore;
        this.scopeStore = scopeStore;
    }

    @Scheduled(fixedDelayString = "${watch.refresh-interval-ms:1800000}")
    public void scheduledRefresh() {
        refreshForDate(LocalDate.now());
    }

    public void refreshForDate(LocalDate date) {
        List<TeamMember> members = teamStore.getAll();

        // Build team email set once — used by all members for DEV_DONE detection
        Set<String> teamEmails = members.stream()
                .filter(m -> m.getEmail() != null && !m.getEmail().isBlank())
                .map(m -> m.getEmail().toLowerCase())
                .collect(Collectors.toSet());

        // Load today's scope (with carry-forward) and yesterday's for slippage
        DailyScope todayScope = scopeStore.getOrCarryForward(date);
        Optional<DailyScope> yesterdayScope = scopeStore.find(date.minusDays(1));

        List<PulseSnapshot> snapshots = members.stream()
                .map(m -> buildSnapshot(m, date, todayScope, yesterdayScope.orElse(null), teamEmails))
                .toList();

        DayPulse pulse = DayPulse.builder()
                .date(date)
                .fetchedAt(LocalDateTime.now())
                .snapshots(snapshots)
                .build();
        pulseStore.save(pulse);
        log.info("Pulse refreshed for {} — {} members", date, members.size());
    }

    private PulseSnapshot buildSnapshot(TeamMember member, LocalDate date,
                                        DailyScope todayScope, DailyScope yesterdayScope,
                                        Set<String> teamEmails) {
        int[] jiraCounts = jira.fetchIssueCounts(member);
        List<String> blockers = jira.fetchBlockers(member);

        int commits = member.getGithubUsername() != null
                ? github.fetchCommitCount(member, date)
                : bitbucket.fetchCommitCount(member, date);
        int prs = member.getGithubUsername() != null
                ? github.fetchOpenPrCount(member)
                : bitbucket.fetchOpenPrCount(member);

        // Scope tracking
        List<String> scopeKeys = todayScope != null
                ? todayScope.keysForMember(member.getId())
                : List.of();

        List<TicketProgress> scopeTickets = List.of();
        int scopePlanned = 0, scopeCompleted = 0, scopeDevDone = 0, scopeSlipped = 0;

        if (!scopeKeys.isEmpty()) {
            scopeTickets = jira.fetchTicketProgress(scopeKeys, teamEmails);
            scopePlanned = scopeTickets.size();
            scopeCompleted = (int) scopeTickets.stream()
                    .filter(t -> t.getWatchState() == TicketWatchState.DONE).count();
            scopeDevDone = (int) scopeTickets.stream()
                    .filter(t -> t.getWatchState() == TicketWatchState.DEV_DONE).count();

            // Tickets still NOT_STARTED today that were planned yesterday = slipped
            Set<String> notStartedToday = scopeTickets.stream()
                    .filter(t -> t.getWatchState() == TicketWatchState.NOT_STARTED)
                    .map(TicketProgress::getJiraKey)
                    .collect(Collectors.toSet());
            List<String> yesterdayKeys = yesterdayScope != null
                    ? yesterdayScope.keysForMember(member.getId())
                    : List.of();
            scopeSlipped = (int) yesterdayKeys.stream().filter(notStartedToday::contains).count();
        }

        // Flags
        List<PulseFlag> flags = new ArrayList<>();
        if (jiraCounts[1] > 0 && commits == 0) flags.add(PulseFlag.NO_COMMITS_WITH_OPEN_ISSUES);
        if (jiraCounts[2] > 0) flags.add(PulseFlag.BLOCKED_ISSUE_STALE);
        if (scopeKeys.isEmpty()) {
            flags.add(PulseFlag.SCOPE_NOT_SET);
        } else if (!scopeTickets.isEmpty()
                && scopeTickets.stream().allMatch(t -> t.getWatchState() == TicketWatchState.NOT_STARTED)) {
            flags.add(PulseFlag.NO_PROGRESS_ON_SCOPE);
        }
        if (scopeSlipped > 0) flags.add(PulseFlag.SLIPPAGE);
        if (jiraCounts[1] > 3) flags.add(PulseFlag.HIGH_WIP);

        log.debug("Snapshot for {}: scopeKeys={} planned={} completed={} devDone={} slipped={}",
                member.getName(), scopeKeys.size(), scopePlanned, scopeCompleted, scopeDevDone, scopeSlipped);

        return PulseSnapshot.builder()
                .memberId(member.getId())
                .openIssues(jiraCounts[0])
                .inProgressIssues(jiraCounts[1])
                .blockedIssues(jiraCounts[2])
                .commitsToday(commits)
                .prsOpen(prs)
                .blockers(blockers)
                .flags(flags)
                .scopePlanned(scopePlanned)
                .scopeCompleted(scopeCompleted)
                .scopeDevDone(scopeDevDone)
                .scopeSlipped(scopeSlipped)
                .scopeTickets(scopeTickets)
                .build();
    }
}
