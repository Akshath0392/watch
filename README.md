# Watch

A manager's daily operating system.

## What it does

- **Day Planner** — interleave calendar events and adhoc tasks into one daily view
- **Task Board** — personal kanban for things that don't belong in Jira
- **Team Pulse** — per-engineer Jira issues + commit activity, flagged when signals diverge
- **EOD Digest** — Claude drafts an end-of-day summary; you approve it; it posts to Slack
- **Performance Tracker** — velocity trends and 1:1 prep per engineer *(Phase 2)*

## Stack

| Layer | Tech |
|---|---|
| Backend | Spring Boot 3.2 · Java 21 · spring-boot-starter-web · Lombok |
| Frontend | React 18 · TypeScript · Vite · React Query |
| Storage | JSON files on disk (`~/.watch/data/`) via `FileStore` — no database in Phase 1 |
| AI | Anthropic Claude API (plain HTTP, no Spring AI) |
| Integrations | Jira Cloud · GitHub / Bitbucket · Slack Incoming Webhook |

## Project layout

```
watch/
  watch-api/        Spring Boot backend
  watch-web/        React frontend
  docs/
    design/
      HLD.md        High-level design
      LLD.md        Low-level design
```

## Prerequisites

- Java 21+
- Maven 3.9+
- Node.js 20+

## Running locally

```bash
# backend
cd watch-api && mvn spring-boot:run

# frontend (separate terminal)
cd watch-web && npm install && npm run dev
```

Frontend runs on `localhost:5173`, proxied to backend on `localhost:8080`.

## Running tests

```bash
# backend
cd watch-api && mvn test

# frontend
cd watch-web && npm test
```

## Data

All state lives in `~/.watch/data/` as JSON files. No database or Docker required to run locally.

## Design docs

- [High-Level Design](docs/design/HLD.md)
- [Low-Level Design](docs/design/LLD.md)
