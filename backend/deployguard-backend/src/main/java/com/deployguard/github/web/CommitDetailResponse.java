package com.deployguard.github.web;

import java.time.Instant;
import java.util.List;

public record CommitDetailResponse(
        long repositoryId, String sha, String message, String author, Instant timestamp, List<String> parents,
        int additions, int deletions, int totalChanges, List<CommitFileResponse> files,
        String evidenceCompleteness, List<String> evidenceLimitations
) {}
