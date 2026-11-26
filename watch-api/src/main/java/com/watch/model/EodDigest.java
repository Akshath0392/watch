package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class EodDigest {
    private LocalDate date;
    private DigestStatus status;
    private String draftContent;
    private String approvedContent;
    private String slackChannel;
    private LocalDateTime createdAt;
    private LocalDateTime approvedAt;
    private LocalDateTime sentAt;
}
