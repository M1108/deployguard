package com.deployguard.analysis.engine;

import java.util.List;

public record CommitAnalysisInput(
        long repositoryId, String commitSha, int additions, int deletions,
        List<ChangedFile> files, EvidenceCompleteness evidenceCompleteness, List<String> evidenceLimitations
) {
    public CommitAnalysisInput {
        files = files == null ? List.of() : List.copyOf(files);
        evidenceCompleteness = evidenceCompleteness == null ? EvidenceCompleteness.UNAVAILABLE : evidenceCompleteness;
        evidenceLimitations = evidenceLimitations == null ? List.of() : List.copyOf(evidenceLimitations);
    }

    public int totalChanges() { return additions + deletions; }

    public record ChangedFile(String path, String previousPath, String status, int additions, int deletions,
                              String patch, boolean patchAvailable) {}
}
