package com.deployguard.github.client;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record GitHubRepositoryResponse(
        long id,
        String name,
        @JsonProperty("full_name") String fullName,
        GitHubOwner owner,
        String description,
        boolean fork,
        boolean archived,
        boolean disabled,
        @JsonProperty("private") boolean privateRepository,
        @JsonProperty("html_url") String htmlUrl,
        @JsonProperty("default_branch") String defaultBranch,
        String language,
        @JsonProperty("updated_at") Instant updatedAt
) {
    public record GitHubOwner(String login) {
    }
}
