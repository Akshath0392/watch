package com.watch.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "watch")
public class WatchProperties {
    private String dataDir;
    private long refreshIntervalMs = 1_800_000;
}
