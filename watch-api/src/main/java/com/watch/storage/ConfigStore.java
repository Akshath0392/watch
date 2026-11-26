package com.watch.storage;

import com.watch.model.WatchConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

@Component
@RequiredArgsConstructor
public class ConfigStore {

    private final FileStore store;

    private Path file() {
        return store.dataDir().resolve("config.json");
    }

    public WatchConfig get() {
        return store.read(file(), WatchConfig.class).orElseGet(WatchConfig::new);
    }

    public void save(WatchConfig config) {
        store.write(file(), config);
    }
}
