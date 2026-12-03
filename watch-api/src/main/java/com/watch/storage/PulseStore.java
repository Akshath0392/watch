package com.watch.storage;

import com.watch.model.DayPulse;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
public class PulseStore {

    private final FileStore store;

    public PulseStore(FileStore store) {
        this.store = store;
    }

    private Path file(LocalDate date) {
        return store.dataDir().resolve("pulse").resolve(date + ".json");
    }

    public DayPulse getOrEmpty(LocalDate date) {
        return store.read(file(date), DayPulse.class).orElseGet(() -> DayPulse.empty(date));
    }

    /** Returns one DayPulse per day in [from, to], inclusive. Missing days return empty pulses. */
    public List<DayPulse> getRange(LocalDate from, LocalDate to) {
        List<DayPulse> result = new ArrayList<>();
        LocalDate cursor = from;
        while (!cursor.isAfter(to)) {
            result.add(getOrEmpty(cursor));
            cursor = cursor.plusDays(1);
        }
        return result;
    }

    public void save(DayPulse pulse) {
        store.write(file(pulse.getDate()), pulse);
    }
}
