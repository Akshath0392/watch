package com.watch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TeamConfig {
    private List<TeamMember> members;

    public TeamConfig() {}

    public TeamConfig(List<TeamMember> members) {
        this.members = members;
    }

    public static TeamConfig empty() {
        return new TeamConfig(new ArrayList<>());
    }

    public List<TeamMember> getMembers() { return members; }
    public void setMembers(List<TeamMember> members) { this.members = members; }
}
