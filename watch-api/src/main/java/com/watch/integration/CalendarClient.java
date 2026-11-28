package com.watch.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.watch.model.CalendarEvent;
import com.watch.model.WatchConfig;
import com.watch.storage.ConfigStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Component
public class CalendarClient {

    private static final Logger log = LoggerFactory.getLogger(CalendarClient.class);

    private final ConfigStore configStore;
    private final ObjectMapper mapper;
    private final HttpClient http = HttpClient.newHttpClient();

    private volatile String cachedToken;
    private volatile long tokenExpiresAt = 0;

    public CalendarClient(ConfigStore configStore, ObjectMapper mapper) {
        this.configStore = configStore;
        this.mapper = mapper;
    }

    public List<CalendarEvent> fetchEvents(LocalDate date) {
        WatchConfig config = configStore.get();
        if (!isConfigured(config)) return List.of();

        String token = getAccessToken(config);
        if (token == null) return List.of();

        ZoneId zone = ZoneId.systemDefault();
        String timeMin = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(date.atStartOfDay(zone));
        String timeMax = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(date.atTime(23, 59, 59).atZone(zone));

        String url = "https://www.googleapis.com/calendar/v3/calendars/primary/events"
                + "?timeMin=" + URLEncoder.encode(timeMin, StandardCharsets.UTF_8)
                + "&timeMax=" + URLEncoder.encode(timeMax, StandardCharsets.UTF_8)
                + "&singleEvents=true"
                + "&orderBy=startTime";

        try {
            HttpResponse<String> resp = send(url, token);
            if (resp.statusCode() == 401) {
                // Stale token — force refresh and retry
                synchronized (this) { cachedToken = null; tokenExpiresAt = 0; }
                token = getAccessToken(config);
                if (token == null) return List.of();
                resp = send(url, token);
            }
            if (resp.statusCode() != 200) {
                log.error("Calendar API returned HTTP {}: {}", resp.statusCode(), resp.body());
                return List.of();
            }
            return parseEvents(mapper.readTree(resp.body()));
        } catch (Exception e) {
            log.error("Calendar fetch error", e);
            return List.of();
        }
    }

    private HttpResponse<String> send(String url, String token) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json")
                .GET()
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private synchronized String getAccessToken(WatchConfig config) {
        if (cachedToken != null && System.currentTimeMillis() < tokenExpiresAt - 60_000) {
            return cachedToken;
        }
        return refreshAccessToken(config);
    }

    private String refreshAccessToken(WatchConfig config) {
        String body = "client_id=" + URLEncoder.encode(config.getGoogleClientId(), StandardCharsets.UTF_8)
                + "&client_secret=" + URLEncoder.encode(config.getGoogleClientSecret(), StandardCharsets.UTF_8)
                + "&refresh_token=" + URLEncoder.encode(config.getGoogleRefreshToken(), StandardCharsets.UTF_8)
                + "&grant_type=refresh_token";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://oauth2.googleapis.com/token"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.error("Token refresh failed — HTTP {}: {}", response.statusCode(), response.body());
                return null;
            }
            JsonNode json = mapper.readTree(response.body());
            String token = json.path("access_token").asText(null);
            int expiresIn = json.path("expires_in").asInt(3600);
            cachedToken = token;
            tokenExpiresAt = System.currentTimeMillis() + (expiresIn * 1000L);
            log.debug("Google access token refreshed, expires in {}s", expiresIn);
            return token;
        } catch (Exception e) {
            log.error("Token refresh error", e);
            return null;
        }
    }

    private List<CalendarEvent> parseEvents(JsonNode root) {
        List<CalendarEvent> events = new ArrayList<>();
        for (JsonNode item : root.path("items")) {
            if ("cancelled".equals(item.path("status").asText(""))) continue;

            String startDt = item.path("start").path("dateTime").asText(null);
            if (startDt == null) continue; // skip all-day events

            String endDt = item.path("end").path("dateTime").asText(null);
            String googleId = item.path("id").asText("");
            String title = item.path("summary").asText("(No title)");
            String eventType = item.path("eventType").asText("default");

            int attendeeCount = 0;
            JsonNode attendees = item.path("attendees");
            if (attendees.isArray()) attendeeCount = attendees.size();

            try {
                LocalDateTime startsAt = OffsetDateTime.parse(startDt).toLocalDateTime();
                LocalDateTime endsAt = endDt != null
                        ? OffsetDateTime.parse(endDt).toLocalDateTime()
                        : startsAt.plusHours(1);

                events.add(CalendarEvent.builder()
                        .id(googleId)
                        .title(title)
                        .startsAt(startsAt)
                        .endsAt(endsAt)
                        .eventType(eventType)
                        .attendeeCount(attendeeCount > 0 ? attendeeCount : null)
                        .googleEventId(googleId)
                        .build());
            } catch (Exception e) {
                log.warn("Could not parse event {}: {}", googleId, e.getMessage());
            }
        }
        return events;
    }

    private boolean isConfigured(WatchConfig config) {
        return !blank(config.getGoogleClientId())
                && !blank(config.getGoogleClientSecret())
                && !blank(config.getGoogleRefreshToken());
    }

    private boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
