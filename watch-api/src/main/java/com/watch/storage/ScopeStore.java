package com.watch.storage;

import com.watch.model.DailyScope;
import com.watch.model.ScopeEntry;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class ScopeStore {

    private final FileStore store;

    public ScopeStore(FileStore store) {
        this.store = store;
    }

    private Path file(LocalDate date) {
        return store.dataDir().resolve("scope").resolve(date + ".json");
    }

    public Optional<DailyScope> find(LocalDate date) {
        return store.read(file(date), DailyScope.class);
    }

    /**
     * Returns scope for the given date. If none exists, carries forward any incomplete
     * ticket keys from the previous day's scope (up to 7 days back).
     */
    public DailyScope getOrCarryForward(LocalDate date) {
        Optional<DailyScope> existing = find(date);
        if (existing.isPresent()) return existing.get();

        // Walk back up to 7 days looking for a scope to carry forward
        for (int i = 1; i <= 7; i++) {
            Optional<DailyScope> prev = find(date.minusDays(i));
            if (prev.isPresent() && !prev.get().getEntries().isEmpty()) {
                DailyScope carried = DailyScope.builder()
                        .date(date)
                        .entries(deepCopy(prev.get().getEntries()))
                        .carriedForward(true)
                        .build();
                return carried;
            }
        }

        return DailyScope.empty(date);
    }

    public void save(DailyScope scope) {
        store.write(file(scope.getDate()), scope);
    }

    private List<ScopeEntry> deepCopy(List<ScopeEntry> entries) {
        List<ScopeEntry> copy = new ArrayList<>();
        for (ScopeEntry e : entries) {
            copy.add(ScopeEntry.builder()
                    .memberId(e.getMemberId())
                    .jiraKeys(new ArrayList<>(e.getJiraKeys()))
                    .build());
        }
        return copy;
    }
}
