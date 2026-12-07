package com.deployguard.github.web;

import com.deployguard.github.client.GitHubCommitDetailResponse;

public record CommitFileResponse(
        String path, String previousPath, String status, int additions, int deletions, int changes,
        String patch, boolean patchAvailable, String evidenceNote
) {
    public static CommitFileResponse from(GitHubCommitDetailResponse.FileChange file) {
        boolean available = file.patch() != null;
        String note = available ? null : "Patch unavailable (binary, too large, or omitted by GitHub)";
        return new CommitFileResponse(file.filename(), file.previousFilename(), file.status(), file.additions(),
                file.deletions(), file.changes(), file.patch(), available, note);
    }
}
