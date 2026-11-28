package com.watch.storage;

import com.watch.model.WatchConfig;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

@Component
public class ConfigStore {

    private final FileStore store;

    public ConfigStore(FileStore store) {
        this.store = store;
    }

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
