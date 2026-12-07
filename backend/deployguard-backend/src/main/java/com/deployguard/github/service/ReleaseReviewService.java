package com.deployguard.github.service;

import com.deployguard.analysis.engine.*;
import com.deployguard.common.exception.*;
import com.deployguard.github.client.*;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReleaseReviewService {
    private final GitHubApiClient client;
    private final RiskAnalysisEngine engine;
    private final GitHubConnectionService connections;

    public ReleaseReviewService(GitHubApiClient client, RiskAnalysisEngine engine, GitHubConnectionService connections) {
        this.client = client;
        this.engine = engine;
        this.connections = connections;
    }

    public record Review(String base, String head, RiskAnalysisResult analysis, ReleaseHistory history) {}
    public record Access(long id, String token, long userId) {
        @Override public String toString() { return "Repository access " + id; }
    }

    public Access publicAccess(String owner, String name) {
        var repo = client.publicRepository(owner, name);
        if (repo.privateRepository()) throw new NotFoundException("Public repository unavailable");
        return new Access(repo.id(), null, 0);
    }

    public Access ownerAccess(long id) {
        var connection = connections.authorizedConnection();
        var repo = client.repository(connection.accessToken(), id);
        var account = client.currentAccount(connection.accessToken());
        if (repo.id() != id || !account.login().equalsIgnoreCase(repo.owner().login()))
            throw new NotFoundException("This action requires the connected repository owner");
        return new Access(id, connection.accessToken(), connection.userId());
    }

    public Review review(Access access, String from, String to, boolean historyRequested) {
        String base = client.revision(access.token(), access.id(), from).sha();
        String head = client.revision(access.token(), access.id(), to).sha();
        var comparison = client.compare(access.token(), access.id(), base, head);
        if (!Set.of("ahead", "identical").contains(comparison.status()))
            throw new ConflictException("Choose a starting revision that is an ancestor of the ending revision");
        boolean pathsKnown = comparison.files() != null && comparison.files().size() < 300;
        var raw = comparison.files() == null ? List.<GitHubCommitDetailResponse.FileChange>of() : comparison.files();
        var files = raw.stream().map(f -> new CommitAnalysisInput.ChangedFile(f.filename(), f.previousFilename(),
                f.status(), f.additions(), f.deletions(), f.patch(), f.patch() != null)).toList();
        List<String> limits = new ArrayList<>();
        if (!pathsKnown) limits.add("The file list is unavailable or reached GitHub's 300-file comparison limit.");
        if (files.stream().anyMatch(f -> !f.patchAvailable())) limits.add("Some text patches are unavailable.");
        var evidence = limits.isEmpty() ? EvidenceCompleteness.COMPLETE : EvidenceCompleteness.LIMITED;
        var result = engine.analyze(new CommitAnalysisInput(access.id(), head,
                files.stream().mapToInt(CommitAnalysisInput.ChangedFile::additions).sum(),
                files.stream().mapToInt(CommitAnalysisInput.ChangedFile::deletions).sum(), files, evidence, limits));
        Set<String> changed = files.stream().map(CommitAnalysisInput.ChangedFile::path).collect(Collectors.toSet());
        files.stream().map(CommitAnalysisInput.ChangedFile::previousPath).filter(Objects::nonNull).forEach(changed::add);
        Set<String> flagged = result.findings().stream().flatMap(f -> f.affectedFiles().stream()).collect(Collectors.toSet());
        return new Review(base, head, result, historyRequested ? history(access, base, changed, flagged, pathsKnown) : null);
    }

    private ReleaseHistory history(Access access, String base, Set<String> changed, Set<String> flagged, boolean pathsKnown) {
        List<Set<String>> history = new ArrayList<>();
        var commits = client.commits(access.token(), access.id(), base, 1, 10);
        for (var commit : commits) {
            var files = client.commit(access.token(), access.id(), commit.sha(), 1, 100).files();
            if (files == null || files.size() >= 100) continue;
            history.add(files.stream().map(GitHubCommitDetailResponse.FileChange::filename).collect(Collectors.toSet()));
        }
        return ReleaseHistory.summarize(history, commits.size(), changed, flagged, pathsKnown);
    }
}
