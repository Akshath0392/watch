# Watch — High-Level Design

## Product overview

Watch is a local-first manager productivity tool built for Engineering Managers. It aggregates signal from Jira, GitHub/Bitbucket, and Slack into a single daily surface — a task board, a team pulse view, and an AI-drafted EOD digest that posts to Slack after manager approval.

---

## Architecture

```
React 18 (Vite · TypeScript · React Query)
           ↕  REST (JSON)
Spring Boot 3.2 / Java 21
  ├── REST controllers
  ├── @Scheduled refresh jobs  (Jira, GitHub/Bitbucket)
  └── Anthropic HTTP client    (EOD digest draft)
           ↕
FileStore  (Jackson ObjectMapper · reads/writes JSON files)
           ↕
~/.watch/data/
  config.json
  team.json
  days/YYYY-MM-DD.json
  pulse/YYYY-MM-DD.json
  digests/YYYY-MM-DD.json
           ↕  external APIs
Jira Cloud REST v3  ·  GitHub REST API  ·  Bitbucket REST API
Slack Incoming Webhook  ·  Anthropic Claude API
```

**What is intentionally absent in Phase 1:** PostgreSQL, Redis, Flyway, Spring Data JPA, Spring Security, Spring AI, WebSocket. These are added when Watch outgrows file storage or needs multi-user deployment.

---

## Core modules

### Day Planner
Interleaves calendar events and tasks into one chronological view for the current day. In Phase 1, calendar events are entered manually. Google Calendar OAuth sync is Phase 2.

### Task Board
Personal kanban with daily buckets. Statuses: `TODO → IN_PROGRESS → DONE / BLOCKED`. Tasks can optionally carry a Jira ticket key for context. Unfinished tasks roll over to the next day explicitly (not silently).

### Team Pulse
Per-engineer snapshot fetched on a schedule: open Jira issues, commits today (GitHub/Bitbucket), open PRs. A correlation flag is raised when a team member has in-progress Jira tickets but zero commits — surfaced prominently in the UI and included in the EOD digest.

### EOD Digest
At a configured time (default 18:00), Watch assembles the day's data — tasks completed vs planned, team pulse highlights, blockers — and sends it to the Anthropic Claude API to draft a Slack-ready summary. The manager reviews and edits the draft in the Watch UI, then approves it. Only on approval does it POST to the configured Slack Incoming Webhook URL. Nothing posts automatically.

### Performance Tracker *(Phase 2)*
Weekly and monthly aggregation of per-engineer signals: Jira velocity, cycle time, commit frequency, PR turnaround. Provides a 4-week summary prompt for 1:1 prep.

---

## Integration map

| Integration | Phase | Direction | Auth | Purpose |
|---|---|---|---|---|
| Jira Cloud | 1 | Read | API key | Issues by assignee, sprint membership |
| GitHub | 1 | Read | Personal Access Token | Commits per author per day, open PRs |
| Bitbucket | 1 | Read | App Password | Commits per author per day, open PRs |
| Slack | 1 | Write | Incoming Webhook URL | Post approved EOD digest |
| Anthropic Claude | 1 | Read + Write | API key | Draft EOD digest from activity data |
| Google Calendar | 2 | Read | OAuth2 | Sync real events into day view |
| Google Sheets | 2 | Read | OAuth2 | Sprint planning / capacity data |

All Phase 1 credentials are stored as plain strings in `~/.watch/data/config.json`. No encryption in Phase 1 — local-only single-user tool.

---

## Data storage

Watch uses JSON files on disk in Phase 1. The `FileStore` bean is the only component that touches the filesystem. All domain stores (`WorkDayStore`, `TeamStore`, `DigestStore`) call `FileStore` exclusively.

Migration path to a database: implement the same store interfaces backed by Spring Data JPA, swap the Spring beans in `AppConfig`. Controllers and services are unaffected.

---

## Build phases

### Phase 1 — Core Loop (4–5 weeks)
Spring Boot skeleton, FileStore, Task CRUD, Day view, Team member config, Jira + GitHub/Bitbucket scheduled fetch, Team Pulse view, EOD draft via Anthropic, HITL gate, Slack Webhook post.

### Phase 2 — Signal Depth (5–6 weeks)
Google Calendar OAuth2, Google Sheets integration, commit–Jira correlation engine, enhanced digest sections, digest schedule config, Performance Tracker velocity view.

### Phase 3 — Team Growth (ongoing)
OKR/goal tracking, 1:1 prep summaries, performance cycle export, FileStore → JPA migration, Spring Security for multi-user deployment.

---

## Design principles

**HITL by default.** The EOD digest is a draft. Claude proposes, manager reviews, then it posts. No Slack message goes out without approval.

**Signal over noise.** Surface only what changed, what's blocked, what's at risk. Healthy uneventful activity stays in the background.

**Daily cadence.** Watch resets every morning. The day closes when the digest posts.

**One intent surface.** Tasks live in Watch — not scattered across Slack DMs, Notion, stickies. The EOD digest closes the loop on planned vs actual.

**Simple until it isn't.** File storage, no auth, no infra. Add complexity only when the current approach breaks.
