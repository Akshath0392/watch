package com.watch.controller;

import com.watch.integration.AnthropicClient;
import com.watch.integration.SlackClient;
import com.watch.model.DigestStatus;
import com.watch.model.EodDigest;
import com.watch.storage.ConfigStore;
import com.watch.storage.DigestStore;
import com.watch.storage.PulseStore;
import com.watch.storage.WorkDayStore;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/digests")
public class DigestController {

    private final DigestStore digestStore;
    private final WorkDayStore workDayStore;
    private final PulseStore pulseStore;
    private final ConfigStore configStore;
    private final AnthropicClient anthropic;
    private final SlackClient slack;

    public DigestController(DigestStore digestStore, WorkDayStore workDayStore, PulseStore pulseStore,
                            ConfigStore configStore, AnthropicClient anthropic, SlackClient slack) {
        this.digestStore = digestStore;
        this.workDayStore = workDayStore;
        this.pulseStore = pulseStore;
        this.configStore = configStore;
        this.anthropic = anthropic;
        this.slack = slack;
    }

    @GetMapping("/{date}")
    public EodDigest get(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return digestStore.find(date)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PostMapping("/{date}/draft")
    public EodDigest draft(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        String content = anthropic.draftDigest(workDayStore.getOrEmpty(date), pulseStore.getOrEmpty(date));
        EodDigest digest = EodDigest.builder()
                .date(date)
                .status(DigestStatus.DRAFT)
                .draftContent(content)
                .slackChannel(configStore.get().getDigestChannel())
                .createdAt(LocalDateTime.now())
                .build();
        digestStore.save(digest);
        return digest;
    }

    @PutMapping("/{date}")
    public EodDigest save(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestBody EodDigest request) {
        EodDigest digest = digestStore.find(date)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        digest.setDraftContent(request.getDraftContent());
        digestStore.save(digest);
        return digest;
    }

    @PostMapping("/{date}/approve")
    public EodDigest approve(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        EodDigest digest = digestStore.find(date)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (digest.getStatus() != DigestStatus.DRAFT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Digest is not in DRAFT status");
        }
        slack.postDigest(digest.getDraftContent());
        digest.setApprovedContent(digest.getDraftContent());
        digest.setStatus(DigestStatus.SENT);
        digest.setApprovedAt(LocalDateTime.now());
        digest.setSentAt(LocalDateTime.now());
        digestStore.save(digest);
        return digest;
    }
}
