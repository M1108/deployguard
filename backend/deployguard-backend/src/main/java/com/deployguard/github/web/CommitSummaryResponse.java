package com.deployguard.github.web;

import com.deployguard.github.client.GitHubCommitSummaryResponse;

import java.time.Instant;
import java.util.List;

public record CommitSummaryResponse(String sha, String message, String author, Instant timestamp, List<String> parents) {
    public static CommitSummaryResponse from(GitHubCommitSummaryResponse commit) {
        var author = commit.commit() == null ? null : commit.commit().author();
        return new CommitSummaryResponse(commit.sha(), commit.commit() == null ? null : commit.commit().message(),
                author == null ? null : author.name(), author == null ? null : author.date(),
                commit.parents() == null ? List.of() : commit.parents().stream().map(GitHubCommitSummaryResponse.Parent::sha).toList());
    }
}
