package com.watch.controller;

import com.watch.model.TeamConfig;
import com.watch.model.TeamMember;
import com.watch.storage.TeamStore;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/team/members")
public class TeamController {

    private final TeamStore store;

    public TeamController(TeamStore store) {
        this.store = store;
    }

    @GetMapping
    public List<TeamMember> list() {
        return store.getAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeamMember add(@RequestBody TeamMember request) {
        TeamConfig config = store.get();
        TeamMember member = TeamMember.builder()
                .id(UUID.randomUUID().toString())
                .name(request.getName())
                .email(request.getEmail())
                .jiraAccountId(request.getJiraAccountId())
                .githubUsername(request.getGithubUsername())
                .bitbucketUsername(request.getBitbucketUsername())
                .slackId(request.getSlackId())
                .build();
        config.getMembers().add(member);
        store.save(config);
        return member;
    }

    @PutMapping("/{id}")
    public TeamMember update(@PathVariable String id, @RequestBody TeamMember request) {
        TeamConfig config = store.get();
        TeamMember member = config.getMembers().stream()
                .filter(m -> m.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (request.getName() != null) member.setName(request.getName());
        if (request.getEmail() != null) member.setEmail(request.getEmail());
        if (request.getJiraAccountId() != null) member.setJiraAccountId(request.getJiraAccountId());
        if (request.getGithubUsername() != null) member.setGithubUsername(request.getGithubUsername());
        if (request.getBitbucketUsername() != null) member.setBitbucketUsername(request.getBitbucketUsername());
        if (request.getSlackId() != null) member.setSlackId(request.getSlackId());
        store.save(config);
        return member;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        TeamConfig config = store.get();
        if (!config.getMembers().removeIf(m -> m.getId().equals(id))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        store.save(config);
    }
}
