package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class PulseSnapshot {
    private String memberId;
    private int openIssues;
    private int inProgressIssues;
    private int blockedIssues;
    private int commitsToday;
    private int prsOpen;
    private List<String> blockers;
    private List<PulseFlag> flags;
}
