package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class TeamConfig {
    private List<TeamMember> members;

    public static TeamConfig empty() {
        return TeamConfig.builder().members(new ArrayList<>()).build();
    }
}
