package com.deployguard.github.client;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record GitHubCommitDetailResponse(
        String sha,
        GitHubCommitSummaryResponse.GitCommit commit,
        List<GitHubCommitSummaryResponse.Parent> parents,
        Stats stats,
        List<FileChange> files
) {
    public record Stats(int additions, int deletions, int total) {}
    public record FileChange(
            String sha,
            String filename,
            String status,
            int additions,
            int deletions,
            int changes,
            @JsonProperty("previous_filename") String previousFilename,
            String patch
    ) {}
}
