package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class Task {
    private String id;
    private String title;
    private TaskStatus status;
    private TaskPriority priority;
    private String jiraKey;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
}
