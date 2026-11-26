# Watch — Low-Level Design

## Project structure

```
watch/
  watch-api/
    pom.xml
    src/main/java/com/watch/
      WatchApplication.java
      config/
        AppConfig.java          bean wiring — swap FileStore for JPA here
        WatchProperties.java    @ConfigurationProperties for application.yml
        CorsConfig.java         allow localhost:5173 in dev
      model/
        Task.java
        TaskStatus.java         enum: TODO, IN_PROGRESS, DONE, BLOCKED
        TaskPriority.java       enum: HIGH, NORMAL, LOW
        CalendarEvent.java
        WorkDay.java            contains tasks + calendar events for one date
        TeamMember.java
        PulseSnapshot.java      one entry per team member per day
        DayPulse.java           wraps list<PulseSnapshot> for a date
        EodDigest.java
        DigestStatus.java       enum: DRAFT, APPROVED, SENT
        WatchConfig.java        maps config.json (credentials, settings)
      storage/
        FileStore.java          core abstraction — read/write JSON via Jackson
        WorkDayStore.java
        TeamStore.java
        DigestStore.java
        ConfigStore.java
      controller/
        WorkDayController.java  GET/POST /api/days/{date}
        TaskController.java     POST/PUT/DELETE /api/days/{date}/tasks/{id}
        TeamController.java     GET/POST/PUT/DELETE /api/team/members
        PulseController.java    GET /api/pulse/{date}, POST /api/pulse/{date}/refresh
        DigestController.java   GET/POST /api/digests/{date}
        ConfigController.java   GET/PUT /api/config
      integration/
        JiraClient.java
        GitHubClient.java
        BitbucketClient.java
        SlackClient.java
        AnthropicClient.java
      scheduler/
        PulseRefreshScheduler.java   @Scheduled Jira + commit fetch
    src/main/resources/
      application.yml
  watch-web/
    package.json
    vite.config.ts
    index.html
    src/
      main.tsx
      App.tsx
      api/
        client.ts               fetch wrapper (base URL, error handling)
        days.ts
        team.ts
        pulse.ts
        digests.ts
        config.ts
      pages/
        DayView.tsx             Day Planner + Task Board
        TeamView.tsx            Team Pulse
        DigestView.tsx          EOD Digest draft + approve
        SettingsView.tsx        config.json editor UI
      components/
        TaskCard.tsx
        TaskForm.tsx
        CalendarBlock.tsx
        MemberPulseRow.tsx
        DigestEditor.tsx
        Nav.tsx
```

---

## Data files

All files live under `~/.watch/data/` (configurable via `watch.data-dir` in `application.yml`).

### config.json

```json
{
  "jiraUrl": "https://your-org.atlassian.net",
  "jiraApiKey": "...",
  "jiraProject": "ENG",
  "jiraSprintBoardId": 42,
  "githubPat": "ghp_...",
  "githubOrg": "your-org",
  "githubRepos": ["your-repo"],
  "bitbucketAppPassword": "...",
  "bitbucketWorkspace": "your-workspace",
  "slackWebhookUrl": "https://hooks.slack.com/services/...",
  "anthropicApiKey": "sk-ant-...",
  "digestTime": "18:00",
  "digestChannel": "#eng-updates",
  "refreshIntervalMinutes": 30
}
```

### team.json

```json
{
  "members": [
    {
      "id": "uuid",
      "name": "Rahul Kumar",
      "jiraAccountId": "5a1b2c3d...",
      "githubUsername": "rahulk",
      "bitbucketUsername": "rahul.kumar",
      "slackId": "U01ABC123"
    }
  ]
}
```

### days/YYYY-MM-DD.json

One file per calendar date.

```json
{
  "date": "2026-11-26",
  "tasks": [
    {
      "id": "uuid",
      "title": "Review PR #412",
      "status": "TODO",
      "priority": "HIGH",
      "jiraKey": null,
      "createdAt": "2026-11-26T09:15:00",
      "completedAt": null
    }
  ],
  "calendarEvents": [
    {
      "id": "uuid",
      "title": "Sprint standup",
      "startsAt": "2026-11-26T10:00:00",
      "endsAt": "2026-11-26T10:30:00",
      "eventType": "MEETING",
      "attendeeCount": 8,
      "googleEventId": null
    }
  ]
}
```

`googleEventId` is null in Phase 1 (manual entry). Populated by Google Calendar sync in Phase 2.

### pulse/YYYY-MM-DD.json

```json
{
  "date": "2026-11-26",
  "fetchedAt": "2026-11-26T17:30:00",
  "snapshots": [
    {
      "memberId": "uuid",
      "openIssues": 3,
      "inProgressIssues": 2,
      "blockedIssues": 1,
      "commitsToday": 0,
      "prsOpen": 1,
      "blockers": ["ENG-441 waiting for review"],
      "flags": ["NO_COMMITS_WITH_OPEN_ISSUES"]
    }
  ]
}
```

Flags: `NO_COMMITS_WITH_OPEN_ISSUES`, `BLOCKED_ISSUE_STALE`, `PR_OPEN_LONG`.

### digests/YYYY-MM-DD.json

```json
{
  "date": "2026-11-26",
  "status": "DRAFT",
  "draftContent": "...",
  "approvedContent": null,
  "slackChannel": "#eng-updates",
  "createdAt": "2026-11-26T18:00:00",
  "approvedAt": null,
  "sentAt": null
}
```

Status transitions: `DRAFT → APPROVED → SENT`. No backwards transitions.

---

## FileStore

```java
@Component
public class FileStore {
    private final ObjectMapper mapper;
    private final Path dataDir;

    public FileStore(ObjectMapper mapper,
                     @Value("${watch.data-dir}") String dataDir) throws IOException {
        this.mapper = mapper;
        this.dataDir = Path.of(dataDir);
        Files.createDirectories(this.dataDir.resolve("days"));
        Files.createDirectories(this.dataDir.resolve("pulse"));
        Files.createDirectories(this.dataDir.resolve("digests"));
    }

    public <T> Optional<T> read(Path file, Class<T> type) {
        if (!Files.exists(file)) return Optional.empty();
        try {
            return Optional.of(mapper.readValue(file.toFile(), type));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public <T> void write(Path file, T value) {
        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), value);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Path dataDir() { return dataDir; }
}
```

---

## Store classes

Each store resolves the file path and delegates to `FileStore`.

```java
// WorkDayStore — representative example
@Component
@RequiredArgsConstructor
public class WorkDayStore {
    private final FileStore store;

    private Path file(LocalDate date) {
        return store.dataDir().resolve("days").resolve(date + ".json");
    }

    public WorkDay getOrEmpty(LocalDate date) {
        return store.read(file(date), WorkDay.class)
                    .orElseGet(() -> WorkDay.empty(date));
    }

    public void save(WorkDay day) {
        store.write(file(day.getDate()), day);
    }
}
```

`TeamStore` and `ConfigStore` follow the same pattern with single files (`team.json`, `config.json`). `DigestStore` and `PulseStore` use date-keyed files under `digests/` and `pulse/`.

---

## REST API

All endpoints under `/api`. No auth in Phase 1.

### Work day

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/days/{date}` | Get work day (tasks + events) |
| `POST` | `/api/days/{date}/tasks` | Add task |
| `PUT` | `/api/days/{date}/tasks/{id}` | Update task (title, status, priority) |
| `DELETE` | `/api/days/{date}/tasks/{id}` | Remove task |
| `POST` | `/api/days/{date}/events` | Add calendar event manually |
| `DELETE` | `/api/days/{date}/events/{id}` | Remove calendar event |

### Team

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/team/members` | List team members |
| `POST` | `/api/team/members` | Add team member |
| `PUT` | `/api/team/members/{id}` | Update member |
| `DELETE` | `/api/team/members/{id}` | Remove member |

### Pulse

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/pulse/{date}` | Get pulse snapshot for date |
| `POST` | `/api/pulse/{date}/refresh` | Trigger a manual refresh (Jira + commits) |

### Digest

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/digests/{date}` | Get digest (draft or sent) |
| `POST` | `/api/digests/{date}/draft` | Generate draft via Claude |
| `PUT` | `/api/digests/{date}` | Save edited draft content |
| `POST` | `/api/digests/{date}/approve` | Approve and POST to Slack |

### Config

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/config` | Get current config (keys masked) |
| `PUT` | `/api/config` | Update config fields |

---

## Scheduler

```java
@Component
@RequiredArgsConstructor
public class PulseRefreshScheduler {
    private final JiraClient jira;
    private final GitHubClient github;
    private final BitbucketClient bitbucket;
    private final PulseStore pulseStore;
    private final TeamStore teamStore;

    @Scheduled(fixedDelayString = "${watch.refresh-interval-ms:1800000}")
    public void refresh() {
        LocalDate today = LocalDate.now();
        List<TeamMember> members = teamStore.getAll();
        List<PulseSnapshot> snapshots = members.stream()
            .map(m -> buildSnapshot(m, today))
            .toList();
        pulseStore.save(new DayPulse(today, LocalDateTime.now(), snapshots));
    }
}
```

---

## Anthropic client

Plain `java.net.http.HttpClient` — no SDK dependency.

```java
@Component
@RequiredArgsConstructor
public class AnthropicClient {
    private final ConfigStore configStore;
    private final HttpClient http = HttpClient.newHttpClient();

    public String draftDigest(String prompt) throws IOException, InterruptedException {
        String apiKey = configStore.get().getAnthropicApiKey();
        String body = """
            {"model":"claude-sonnet-4-6","max_tokens":1024,
             "messages":[{"role":"user","content":"%s"}]}
            """.formatted(prompt.replace("\"", "\\\""));

        HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create("https://api.anthropic.com/v1/messages"))
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .header("content-type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();

        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        // parse res.body() — extract content[0].text
        return parseContent(res.body());
    }
}
```

---

## pom.xml — dependencies (Phase 1 only)

```xml
<dependencies>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
  </dependency>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
  </dependency>
  <dependency>
    <groupId>org.projectlombok</groupId>
    <artifactId>lombok</artifactId>
    <optional>true</optional>
  </dependency>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-configuration-processor</artifactId>
    <optional>true</optional>
  </dependency>
</dependencies>
```

No JPA, no Security, no Flyway, no Redis, no Spring AI.

---

## application.yml

```yaml
server:
  port: 8080

watch:
  data-dir: ${user.home}/.watch/data
  refresh-interval-ms: 1800000   # 30 minutes

spring:
  jackson:
    default-property-inclusion: non_null
    serialization:
      write-dates-as-timestamps: false
```

---

## Open questions before Phase 1 build

1. **Git host** — GitHub or Bitbucket? Build one connector first, stub the other.
2. **Calendar events in Phase 1** — manual entry only, or skip the calendar events model entirely until Phase 2?
3. **Digest trigger** — scheduled at 18:00 auto-draft, or manager clicks "Generate digest" manually?
4. **Rollover behaviour** — when a task is not completed, does it copy to the next day's file, or does the UI look back N days?
