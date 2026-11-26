package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class DayPulse {
    private LocalDate date;
    private LocalDateTime fetchedAt;
    private List<PulseSnapshot> snapshots;

    public static DayPulse empty(LocalDate date) {
        return DayPulse.builder()
                .date(date)
                .snapshots(new ArrayList<>())
                .build();
    }
}
