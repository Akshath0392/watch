package com.watch.integration;

import com.watch.storage.ConfigStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

@Component
public class SlackClient {

    private static final Logger log = LoggerFactory.getLogger(SlackClient.class);

    private final ConfigStore configStore;
    private final HttpClient http = HttpClient.newHttpClient();

    public SlackClient(ConfigStore configStore) {
        this.configStore = configStore;
    }

    public void postDigest(String content) {
        String webhookUrl = configStore.get().getSlackWebhookUrl();
        if (webhookUrl == null || webhookUrl.isBlank()) {
            log.warn("Slack webhook URL not configured — digest not posted");
            return;
        }
        String body = "{\"text\": " + escapeJson(content) + "}";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(webhookUrl))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.error("Slack post failed — status {}: {}", response.statusCode(), response.body());
            } else {
                log.info("Digest posted to Slack");
            }
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Failed to post digest to Slack", e);
        }
    }

    private String escapeJson(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }
}
