package com.watch.scheduler;

import com.watch.integration.BitbucketClient;
import com.watch.integration.GitHubClient;
import com.watch.integration.JiraClient;
import com.watch.model.DayPulse;
import com.watch.model.PulseFlag;
import com.watch.model.PulseSnapshot;
import com.watch.model.TeamMember;
import com.watch.storage.PulseStore;
import com.watch.storage.TeamStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class PulseRefreshScheduler {

    private static final Logger log = LoggerFactory.getLogger(PulseRefreshScheduler.class);

    private final JiraClient jira;
    private final GitHubClient github;
    private final BitbucketClient bitbucket;
    private final TeamStore teamStore;
    private final PulseStore pulseStore;

    public PulseRefreshScheduler(JiraClient jira, GitHubClient github, BitbucketClient bitbucket,
                                  TeamStore teamStore, PulseStore pulseStore) {
        this.jira = jira;
        this.github = github;
        this.bitbucket = bitbucket;
        this.teamStore = teamStore;
        this.pulseStore = pulseStore;
    }

    @Scheduled(fixedDelayString = "${watch.refresh-interval-ms:1800000}")
    public void scheduledRefresh() {
        refreshForDate(LocalDate.now());
    }

    public void refreshForDate(LocalDate date) {
        List<TeamMember> members = teamStore.getAll();
        List<PulseSnapshot> snapshots = members.stream()
                .map(m -> buildSnapshot(m, date))
                .toList();
        DayPulse pulse = DayPulse.builder()
                .date(date)
                .fetchedAt(LocalDateTime.now())
                .snapshots(snapshots)
                .build();
        pulseStore.save(pulse);
        log.info("Pulse refreshed for {} — {} members", date, members.size());
    }

    private PulseSnapshot buildSnapshot(TeamMember member, LocalDate date) {
        int[] jiraCounts = jira.fetchIssueCounts(member);
        List<String> blockers = jira.fetchBlockers(member);

        int commits = member.getGithubUsername() != null
                ? github.fetchCommitCount(member, date)
                : bitbucket.fetchCommitCount(member, date);
        int prs = member.getGithubUsername() != null
                ? github.fetchOpenPrCount(member)
                : bitbucket.fetchOpenPrCount(member);

        List<PulseFlag> flags = new ArrayList<>();
        if (jiraCounts[1] > 0 && commits == 0) flags.add(PulseFlag.NO_COMMITS_WITH_OPEN_ISSUES);
        if (jiraCounts[2] > 0) flags.add(PulseFlag.BLOCKED_ISSUE_STALE);

        return PulseSnapshot.builder()
                .memberId(member.getId())
                .openIssues(jiraCounts[0])
                .inProgressIssues(jiraCounts[1])
                .blockedIssues(jiraCounts[2])
                .commitsToday(commits)
                .prsOpen(prs)
                .blockers(blockers)
                .flags(flags)
                .build();
    }
}
