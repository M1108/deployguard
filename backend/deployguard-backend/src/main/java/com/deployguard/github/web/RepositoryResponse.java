package com.deployguard.github.web;

import com.deployguard.github.client.GitHubRepositoryResponse;

import java.time.Instant;

public record RepositoryResponse(
        long repositoryId,
        String owner,
        String name,
        String fullName,
        String description,
        String visibility,
        String defaultBranch,
        String language,
        String url,
        boolean fork,
        boolean archived,
        Instant updatedAt
) {
    public static RepositoryResponse from(GitHubRepositoryResponse repository) {
        return new RepositoryResponse(
                repository.id(), repository.owner().login(), repository.name(), repository.fullName(),
                repository.description(), repository.privateRepository() ? "private" : "public",
                repository.defaultBranch(), repository.language(), repository.htmlUrl(), repository.fork(),
                repository.archived(), repository.updatedAt());
    }
}
