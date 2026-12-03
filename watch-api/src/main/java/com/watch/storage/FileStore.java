package com.watch.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

@Component
public class FileStore {

    private final ObjectMapper mapper;
    private final Path dataDir;

    public FileStore(ObjectMapper mapper,
                     @Value("${watch.data-dir}") String dataDir) throws IOException {
        this.mapper = mapper;
        this.dataDir = Path.of(dataDir);
        Files.createDirectories(this.dataDir.resolve("days"));
        Files.createDirectories(this.dataDir.resolve("pulse"));
        Files.createDirectories(this.dataDir.resolve("digests"));
        Files.createDirectories(this.dataDir.resolve("scope"));
    }

    public <T> Optional<T> read(Path file, Class<T> type) {
        if (!Files.exists(file)) return Optional.empty();
        try {
            return Optional.of(mapper.readValue(file.toFile(), type));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public <T> void write(Path file, T value) {
        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), value);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Path dataDir() {
        return dataDir;
    }
}
