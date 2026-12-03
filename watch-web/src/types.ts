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
  email?: string;
  jiraAccountId?: string;
  githubUsername?: string;
  bitbucketUsername?: string;
  slackId?: string;
}

export type PulseFlag =
  | 'NO_COMMITS_WITH_OPEN_ISSUES'
  | 'BLOCKED_ISSUE_STALE'
  | 'PR_OPEN_LONG'
  | 'SCOPE_NOT_SET'
  | 'NO_PROGRESS_ON_SCOPE'
  | 'SLIPPAGE'
  | 'HIGH_WIP';

export interface ScopeEntry {
  memberId: string;
  jiraKeys: string[];
}

export interface DailyScope {
  date: string;
  entries: ScopeEntry[];
  carriedForward: boolean;
}

export type TicketWatchState = 'NOT_STARTED' | 'IN_PROGRESS' | 'BLOCKED' | 'DEV_DONE' | 'DONE';

export interface TicketProgress {
  jiraKey: string;
  summary: string;
  watchState: TicketWatchState;
  assigneeEmail?: string;
}

export interface PulseSnapshot {
  memberId: string;
  openIssues: number;
  inProgressIssues: number;
  blockedIssues: number;
  commitsToday: number;
  prsOpen: number;
  blockers: string[];
  flags: PulseFlag[];
  scopePlanned: number;
  scopeCompleted: number;
  scopeDevDone: number;
  scopeSlipped: number;
  scopeTickets: TicketProgress[];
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
