package com.watch.storage;

import com.watch.model.DayPulse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.time.LocalDate;

@Component
@RequiredArgsConstructor
public class PulseStore {

    private final FileStore store;

    private Path file(LocalDate date) {
        return store.dataDir().resolve("pulse").resolve(date + ".json");
    }

    public DayPulse getOrEmpty(LocalDate date) {
        return store.read(file(date), DayPulse.class)
                    .orElseGet(() -> DayPulse.empty(date));
    }

    public void save(DayPulse pulse) {
        store.write(file(pulse.getDate()), pulse);
    }
}
