export type TaskStatus = 'TODO' | 'IN_PROGRESS' | 'DONE' | 'BLOCKED';
export type TaskPriority = 'HIGH' | 'NORMAL' | 'LOW';

export interface Task {
  id: string;
  title: string;
  status: TaskStatus;
  priority: TaskPriority;
  jiraKey?: string;
  createdAt: string;
  completedAt?: string;
}

export interface CalendarEvent {
  id: string;
  title: string;
  startsAt: string;
  endsAt: string;
  eventType?: string;
  attendeeCount?: number;
  googleEventId?: string;
}

export interface WorkDay {
  date: string;
  tasks: Task[];
  calendarEvents: CalendarEvent[];
}

export interface TeamMember {
  id: string;
  name: string;
  jiraAccountId?: string;
  githubUsername?: string;
  bitbucketUsername?: string;
  slackId?: string;
}

export type PulseFlag = 'NO_COMMITS_WITH_OPEN_ISSUES' | 'BLOCKED_ISSUE_STALE' | 'PR_OPEN_LONG';

export interface PulseSnapshot {
  memberId: string;
  openIssues: number;
  inProgressIssues: number;
  blockedIssues: number;
  commitsToday: number;
  prsOpen: number;
  blockers: string[];
  flags: PulseFlag[];
}

export interface DayPulse {
  date: string;
  fetchedAt: string;
  snapshots: PulseSnapshot[];
}

export type DigestStatus = 'DRAFT' | 'APPROVED' | 'SENT';

export interface EodDigest {
  date: string;
  status: DigestStatus;
  draftContent?: string;
  approvedContent?: string;
  slackChannel?: string;
  createdAt?: string;
  approvedAt?: string;
  sentAt?: string;
}

export interface WatchConfig {
  jiraUrl?: string;
  jiraEmail?: string;
  jiraApiKey?: string;
  jiraJql?: string;
  githubPat?: string;
  githubOrg?: string;
  githubRepos?: string[];
  bitbucketAppPassword?: string;
  bitbucketWorkspace?: string;
  bitbucketRepos?: string[];
  googleClientId?: string;
  googleClientSecret?: string;
  googleRefreshToken?: string;
  slackWebhookUrl?: string;
  anthropicApiKey?: string;
  digestTime?: string;
  digestChannel?: string;
  refreshIntervalMinutes?: number;
}
