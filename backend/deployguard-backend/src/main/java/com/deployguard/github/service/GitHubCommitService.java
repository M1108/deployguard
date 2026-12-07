package com.deployguard.github.service;

import com.deployguard.github.client.GitHubApiClient;
import com.deployguard.github.client.GitHubCommitDetailResponse;
import com.deployguard.github.client.GitHubCredentialException;
import com.deployguard.github.web.CommitDetailResponse;
import com.deployguard.github.web.CommitDiffResponse;
import com.deployguard.github.web.CommitFileResponse;
import com.deployguard.github.web.CommitSummaryResponse;
import com.deployguard.github.web.PagedResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Service
public class GitHubCommitService {
    private static final int MAX_FILE_PAGES = 3;
    private static final int FILE_PAGE_SIZE = 100;

    private final GitHubConnectionService connections;
    private final GitHubApiClient client;

    public GitHubCommitService(GitHubConnectionService connections, GitHubApiClient client) {
        this.connections = connections;
        this.client = client;
    }

    public PagedResponse<CommitSummaryResponse> commits(long repositoryId, String branch, int page, int size) {
        var connection = connections.authorizedConnection();
        try {
            var repository = client.repository(connection.accessToken(), repositoryId);
            String selectedBranch = branch == null || branch.isBlank() ? repository.defaultBranch() : branch.trim();
            var commits = client.commits(connection.accessToken(), repositoryId, selectedBranch, page + 1, size)
                    .stream().map(CommitSummaryResponse::from).toList();
            return new PagedResponse<>(commits, page, size, -1, commits.size() < size ? page + 1 : -1);
        } catch (GitHubCredentialException exception) {
            connections.markRevoked(connection.connectionId());
            throw exception;
        }
    }

    public CommitDetailResponse commit(long repositoryId, String sha) {
        AggregatedCommit aggregate = authorizedCommit(repositoryId, sha);
        var author = aggregate.detail().commit() == null ? null : aggregate.detail().commit().author();
        var stats = aggregate.detail().stats();
        return new CommitDetailResponse(repositoryId, aggregate.detail().sha(),
                aggregate.detail().commit() == null ? null : aggregate.detail().commit().message(),
                author == null ? null : author.name(), author == null ? null : author.date(),
                aggregate.detail().parents() == null ? List.of() : aggregate.detail().parents().stream().map(p -> p.sha()).toList(),
                stats == null ? 0 : stats.additions(), stats == null ? 0 : stats.deletions(), stats == null ? 0 : stats.total(),
                aggregate.files(), aggregate.completeness(), aggregate.limitations());
    }

    public CommitDiffResponse diff(long repositoryId, String sha) {
        AggregatedCommit aggregate = authorizedCommit(repositoryId, sha);
        return new CommitDiffResponse(repositoryId, aggregate.detail().sha(), aggregate.files(),
                aggregate.completeness(), aggregate.limitations());
    }

    private AggregatedCommit authorizedCommit(long repositoryId, String sha) {
        var connection = connections.authorizedConnection();
        try {
            client.repository(connection.accessToken(), repositoryId);
            GitHubCommitDetailResponse first = client.commit(connection.accessToken(), repositoryId, sha, 1, FILE_PAGE_SIZE);
            List<GitHubCommitDetailResponse.FileChange> all = new ArrayList<>(safeFiles(first));
            int page = 2;
            List<GitHubCommitDetailResponse.FileChange> latest = safeFiles(first);
            while (latest.size() == FILE_PAGE_SIZE && page <= MAX_FILE_PAGES) {
                latest = safeFiles(client.commit(connection.accessToken(), repositoryId, sha, page++, FILE_PAGE_SIZE));
                all.addAll(latest);
            }
            LinkedHashSet<String> limitations = new LinkedHashSet<>();
            if (latest.size() == FILE_PAGE_SIZE && page > MAX_FILE_PAGES) {
                limitations.add("GitHub commit file pagination reached its 300-file API limit");
            }
            if (all.stream().anyMatch(file -> file.patch() == null)) {
                limitations.add("One or more patches were unavailable, binary, or omitted because of size");
            }
            List<CommitFileResponse> files = all.stream().map(CommitFileResponse::from).toList();
            return new AggregatedCommit(first, files, limitations.isEmpty() ? "COMPLETE" : "LIMITED", List.copyOf(limitations));
        } catch (GitHubCredentialException exception) {
            connections.markRevoked(connection.connectionId());
            throw exception;
        }
    }

    private List<GitHubCommitDetailResponse.FileChange> safeFiles(GitHubCommitDetailResponse detail) {
        return detail.files() == null ? List.of() : detail.files();
    }

    private record AggregatedCommit(GitHubCommitDetailResponse detail, List<CommitFileResponse> files,
                                    String completeness, List<String> limitations) {}
}
