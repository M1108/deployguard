package com.deployguard.github.client;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.List;

public record GitHubCommitSummaryResponse(String sha, GitCommit commit, List<Parent> parents) {
    public record GitCommit(String message, GitAuthor author) {}
    public record GitAuthor(String name, String email, Instant date) {}
    public record Parent(String sha, @JsonProperty("html_url") String htmlUrl) {}
}
