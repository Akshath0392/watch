package com.watch.storage;

import com.watch.model.EodDigest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class DigestStore {

    private final FileStore store;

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
