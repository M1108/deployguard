package com.deployguard.github.web;

import com.deployguard.github.domain.GitHubConnection;

import java.time.Instant;

public record GitHubConnectionResponse(
        boolean connected,
        String username,
        String profileUrl,
        String status,
        Instant connectedAt
) {
    public static GitHubConnectionResponse disconnected() {
        return new GitHubConnectionResponse(false, null, null, "DISCONNECTED", null);
    }

    public static GitHubConnectionResponse from(GitHubConnection connection) {
        return new GitHubConnectionResponse(
                connection.getStatus().name().equals("ACTIVE"),
                connection.getGitHubUsername(),
                connection.getGitHubProfileUrl(),
                connection.getStatus().name(),
                connection.getConnectedAt());
    }
}
