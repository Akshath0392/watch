package com.watch.storage;

import com.watch.model.EodDigest;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Optional;

@Component
public class DigestStore {

    private final FileStore store;

    public DigestStore(FileStore store) {
        this.store = store;
    }

    private Path file(LocalDate date) {
        return store.dataDir().resolve("digests").resolve(date + ".json");
    }

    public Optional<EodDigest> find(LocalDate date) {
        return store.read(file(date), EodDigest.class);
    }

    public void save(EodDigest digest) {
        store.write(file(digest.getDate()), digest);
    }
}
