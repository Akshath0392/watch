package com.watch.integration;

import com.watch.model.DayPulse;
import com.watch.model.WorkDay;
import com.watch.storage.ConfigStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.stream.Collectors;

@Component
public class AnthropicClient {

    private static final Logger log = LoggerFactory.getLogger(AnthropicClient.class);
    private static final String API_URL = "https://api.anthropic.com/v1/messages";
    private static final String MODEL = "claude-sonnet-4-6";

    private final ConfigStore configStore;
    private final HttpClient http = HttpClient.newHttpClient();

    public AnthropicClient(ConfigStore configStore) {
        this.configStore = configStore;
    }

    public String draftDigest(WorkDay day, DayPulse pulse) {
        String apiKey = configStore.get().getAnthropicApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Anthropic API key not configured — returning placeholder digest");
            return buildPlaceholder(day);
        }
        String prompt = buildPrompt(day, pulse);
        String requestBody = """
                {"model":"%s","max_tokens":1024,"messages":[{"role":"user","content":%s}]}
                """.formatted(MODEL, escapeJson(prompt)).strip();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            return parseContent(response.body());
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Anthropic API call failed", e);
        }
    }

    private String buildPrompt(WorkDay day, DayPulse pulse) {
        long done = day.getTasks().stream().filter(t -> t.getStatus().name().equals("DONE")).count();
        long total = day.getTasks().size();
        String taskSummary = day.getTasks().stream()
                .map(t -> "- [%s] %s".formatted(t.getStatus(), t.getTitle()))
                .collect(Collectors.joining("\n"));
        String pulseSummary = pulse.getSnapshots().stream()
                .map(s -> "- Member %s: %d commits, %d in-progress issues, flags: %s"
                        .formatted(s.getMemberId(), s.getCommitsToday(), s.getInProgressIssues(), s.getFlags()))
                .collect(Collectors.joining("\n"));
        return """
                Draft a concise end-of-day engineering manager update for Slack.

                Date: %s
                Tasks: %d/%d completed
                %s

                Team pulse:
                %s

                Keep it under 200 words. Use plain text, no markdown.
                """.formatted(day.getDate(), done, total, taskSummary, pulseSummary);
    }

    private String buildPlaceholder(WorkDay day) {
        long done = day.getTasks().stream().filter(t -> t.getStatus().name().equals("DONE")).count();
        return "EOD — %s: %d/%d tasks completed. Add Anthropic API key in Settings to generate AI drafts."
                .formatted(day.getDate(), done, day.getTasks().size());
    }

    private String parseContent(String responseBody) {
        int start = responseBody.indexOf("\"text\":\"");
        if (start == -1) {
            log.error("Unexpected Anthropic response: {}", responseBody);
            return "Could not parse digest from Anthropic response.";
        }
        start += 8;
        int end = responseBody.indexOf("\"", start);
        return responseBody.substring(start, end).replace("\\n", "\n").replace("\\\"", "\"");
    }

    private String escapeJson(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }
}
