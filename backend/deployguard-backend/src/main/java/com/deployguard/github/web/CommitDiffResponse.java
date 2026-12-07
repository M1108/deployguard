package com.deployguard.github.web;

import java.util.List;

public record CommitDiffResponse(long repositoryId, String sha, List<CommitFileResponse> files,
                                 String evidenceCompleteness, List<String> evidenceLimitations) {}
