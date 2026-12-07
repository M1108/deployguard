package com.deployguard.github.service;

import com.deployguard.github.client.GitHubApiClient;
import com.deployguard.github.web.PagedResponse;
import com.deployguard.github.web.RepositoryResponse;
import com.deployguard.github.web.CommitDetailResponse;
import com.deployguard.github.web.CommitFileResponse;
import com.deployguard.github.web.CommitSummaryResponse;
import com.deployguard.analysis.engine.CommitAnalysisInput;
import com.deployguard.analysis.engine.EvidenceCompleteness;
import com.deployguard.analysis.engine.RiskAnalysisEngine;
import com.deployguard.analysis.web.PublicAnalysisResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Service
public class PublicGitHubService {
    private final GitHubApiClient client;
    private final RiskAnalysisEngine engine;

    private static final int FILE_PAGE_SIZE = 100;
    private static final int MAX_FILE_PAGES = 3;

    public PublicGitHubService(GitHubApiClient client, RiskAnalysisEngine engine) {
        this.client = client;
        this.engine = engine;
    }

    public PagedResponse<RepositoryResponse> repositories(String username, int page, int size) {
        var repositories = client.publicRepositories(username, page + 1, size).stream()
                .filter(repository -> !repository.privateRepository())
                .map(RepositoryResponse::from)
                .toList();
        return new PagedResponse<>(repositories, page, size, -1,
                repositories.size() < size ? page + 1 : -1);
    }

    public RepositoryResponse repository(String owner, String repository) {
        var result = client.publicRepository(owner, repository);
        if (result.privateRepository()) throw new com.deployguard.common.exception.NotFoundException("Public repository not found");
        return RepositoryResponse.from(result);
    }

    public PagedResponse<CommitSummaryResponse> commits(String owner, String repository, String branch, int page, int size) {
        var repo = repository(owner, repository);
        String selectedBranch = branch == null || branch.isBlank() ? repo.defaultBranch() : branch.trim();
        var commits = client.publicCommits(owner, repository, selectedBranch, page + 1, size).stream()
                .map(CommitSummaryResponse::from).toList();
        return new PagedResponse<>(commits, page, size, -1, commits.size() < size ? page + 1 : -1);
    }

    public CommitDetailResponse commit(String owner, String repository, String sha) {
        var repo = repository(owner, repository);
        var first = client.publicCommit(owner, repository, sha, 1, FILE_PAGE_SIZE);
        List<com.deployguard.github.client.GitHubCommitDetailResponse.FileChange> all = new ArrayList<>(safeFiles(first));
        var latest = safeFiles(first);
        int page = 2;
        while (latest.size() == FILE_PAGE_SIZE && page <= MAX_FILE_PAGES) {
            latest = safeFiles(client.publicCommit(owner, repository, sha, page++, FILE_PAGE_SIZE));
            all.addAll(latest);
        }
        LinkedHashSet<String> limitations = new LinkedHashSet<>();
        if (latest.size() == FILE_PAGE_SIZE && page > MAX_FILE_PAGES) limitations.add("GitHub commit file pagination reached its 300-file API limit");
        if (all.stream().anyMatch(file -> file.patch() == null)) limitations.add("One or more patches were unavailable, binary, or omitted because of size");
        var author = first.commit() == null ? null : first.commit().author();
        var stats = first.stats();
        return new CommitDetailResponse(repo.repositoryId(), first.sha(), first.commit() == null ? null : first.commit().message(),
                author == null ? null : author.name(), author == null ? null : author.date(),
                first.parents() == null ? List.of() : first.parents().stream().map(parent -> parent.sha()).toList(),
                stats == null ? 0 : stats.additions(), stats == null ? 0 : stats.deletions(), stats == null ? 0 : stats.total(),
                all.stream().map(CommitFileResponse::from).toList(), limitations.isEmpty() ? "COMPLETE" : "LIMITED", List.copyOf(limitations));
    }

    public PublicAnalysisResponse analyze(String owner, String repository, String sha) {
        CommitDetailResponse commit = commit(owner, repository, sha);
        var input = new CommitAnalysisInput(commit.repositoryId(), commit.sha(), commit.additions(), commit.deletions(),
                commit.files().stream().map(file -> new CommitAnalysisInput.ChangedFile(file.path(), file.previousPath(),
                        file.status(), file.additions(), file.deletions(), file.patch(), file.patchAvailable())).toList(),
                EvidenceCompleteness.valueOf(commit.evidenceCompleteness()), commit.evidenceLimitations());
        return PublicAnalysisResponse.from(engine.analyze(input));
    }

    private List<com.deployguard.github.client.GitHubCommitDetailResponse.FileChange> safeFiles(
            com.deployguard.github.client.GitHubCommitDetailResponse detail) {
        return detail.files() == null ? List.of() : detail.files();
    }
}
