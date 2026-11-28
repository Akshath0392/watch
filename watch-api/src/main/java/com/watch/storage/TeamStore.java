package com.watch.storage;

import com.watch.model.TeamConfig;
import com.watch.model.TeamMember;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.List;

@Component
public class TeamStore {

    private final FileStore store;

    public TeamStore(FileStore store) {
        this.store = store;
    }

    private Path file() {
        return store.dataDir().resolve("team.json");
    }

    public TeamConfig get() {
        return store.read(file(), TeamConfig.class).orElseGet(TeamConfig::empty);
    }

    public void save(TeamConfig config) {
        store.write(file(), config);
    }

    public List<TeamMember> getAll() {
        return get().getMembers();
    }
}
