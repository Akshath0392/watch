package com.watch.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.watch.model.DailyScope;
import com.watch.model.ScopeEntry;
import com.watch.model.TeamMember;
import com.watch.storage.ScopeStore;
import com.watch.storage.TeamStore;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/scope")
public class ScopeController {

    private final ScopeStore scopeStore;
    private final TeamStore teamStore;
    private final ObjectMapper mapper;

    public ScopeController(ScopeStore scopeStore, TeamStore teamStore, ObjectMapper mapper) {
        this.scopeStore = scopeStore;
        this.teamStore = teamStore;
        this.mapper = mapper;
    }

    /** Get scope for a date. Auto-carries forward if none set. */
    @GetMapping("/{date}")
    public DailyScope get(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return scopeStore.getOrCarryForward(date);
    }

    /** Save scope for a date (full replace). */
    @PutMapping("/{date}")
    public DailyScope save(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestBody DailyScope request) {
        request.setDate(date);
        request.setCarriedForward(false);
        scopeStore.save(request);
        return request;
    }

    /** Update scope for a single member within a date. */
    @PutMapping("/{date}/members/{memberId}")
    public DailyScope updateMember(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @PathVariable String memberId,
            @RequestBody List<String> jiraKeys) {
        DailyScope scope = scopeStore.getOrCarryForward(date);
        scope.setDate(date);
        scope.setCarriedForward(false);

        // Replace or add entry for this member
        List<ScopeEntry> entries = new ArrayList<>(scope.getEntries());
        entries.removeIf(e -> memberId.equals(e.getMemberId()));
        if (!jiraKeys.isEmpty()) {
            entries.add(ScopeEntry.builder().memberId(memberId).jiraKeys(jiraKeys).build());
        }
        scope.setEntries(entries);
        scopeStore.save(scope);
        return scope;
    }

    /**
     * Upload scope from a CSV or JSON file.
     *
     * CSV format (email resolves to memberId):
     *   email,tickets
     *   alice@company.com,ENG-12,ENG-15
     *   bob@company.com,ENG-20
     *
     * JSON format:
     *   [{"email":"alice@company.com","tickets":["ENG-12","ENG-15"]}]
     */
    @PostMapping(value = "/{date}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DailyScope upload(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestPart("file") MultipartFile file) throws Exception {

        Map<String, String> emailToId = buildEmailIndex();
        String filename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "";
        List<ScopeEntry> entries;

        if (filename.endsWith(".json")) {
            entries = parseJson(file, emailToId);
        } else {
            entries = parseCsv(file, emailToId);
        }

        DailyScope scope = DailyScope.builder()
                .date(date)
                .entries(entries)
                .carriedForward(false)
                .build();
        scopeStore.save(scope);
        return scope;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Map<String, String> buildEmailIndex() {
        return teamStore.getAll().stream()
                .filter(m -> m.getEmail() != null && !m.getEmail().isBlank())
                .collect(Collectors.toMap(
                        m -> m.getEmail().toLowerCase(),
                        TeamMember::getId,
                        (a, b) -> a));
    }

    private List<ScopeEntry> parseCsv(MultipartFile file, Map<String, String> emailToId) throws Exception {
        List<ScopeEntry> entries = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            boolean first = true;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] parts = line.split(",");
                if (first) { first = false; if (parts[0].equalsIgnoreCase("email")) continue; }
                String email = parts[0].trim().toLowerCase();
                String memberId = emailToId.get(email);
                if (memberId == null) continue; // skip unknown emails silently
                List<String> keys = new ArrayList<>();
                for (int i = 1; i < parts.length; i++) {
                    String k = parts[i].trim();
                    if (!k.isEmpty()) keys.add(k.toUpperCase());
                }
                if (!keys.isEmpty()) {
                    entries.add(ScopeEntry.builder().memberId(memberId).jiraKeys(keys).build());
                }
            }
        }
        return entries;
    }

    @SuppressWarnings("unchecked")
    private List<ScopeEntry> parseJson(MultipartFile file, Map<String, String> emailToId) throws Exception {
        List<Map<String, Object>> rows = mapper.readValue(file.getInputStream(), List.class);
        List<ScopeEntry> entries = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String email = ((String) row.getOrDefault("email", "")).toLowerCase();
            String memberId = emailToId.get(email);
            if (memberId == null) continue;
            List<String> keys = ((List<String>) row.getOrDefault("tickets", List.of()))
                    .stream().map(String::toUpperCase).toList();
            if (!keys.isEmpty()) {
                entries.add(ScopeEntry.builder().memberId(memberId).jiraKeys(keys).build());
            }
        }
        return entries;
    }
}
