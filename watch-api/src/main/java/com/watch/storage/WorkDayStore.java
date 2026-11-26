package com.watch.storage;

import com.watch.model.WorkDay;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.time.LocalDate;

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
