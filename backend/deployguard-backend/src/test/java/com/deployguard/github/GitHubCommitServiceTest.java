package com.deployguard.github;

import com.deployguard.github.client.GitHubApiClient;
import com.deployguard.github.client.GitHubCommitDetailResponse;
import com.deployguard.github.client.GitHubCommitSummaryResponse;
import com.deployguard.github.client.GitHubRepositoryResponse;
import com.deployguard.github.service.GitHubCommitService;
import com.deployguard.github.service.GitHubConnectionService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GitHubCommitServiceTest {
    private final GitHubConnectionService connections = mock(GitHubConnectionService.class);
    private final GitHubApiClient client = mock(GitHubApiClient.class);
    private final GitHubCommitService service = new GitHubCommitService(connections, client);

    GitHubCommitServiceTest() {
        when(connections.authorizedConnection())
                .thenReturn(new GitHubConnectionService.AuthorizedConnection(9, 4, "token"));
        when(client.repository("token", 22)).thenReturn(repository());
    }

    @Test
    void usesDefaultOrExplicitBranchForPagedHistory() {
        var summary = new GitHubCommitSummaryResponse("abcdef1234567",
                new GitHubCommitSummaryResponse.GitCommit("message",
                        new GitHubCommitSummaryResponse.GitAuthor("Dev", null, Instant.parse("2026-01-01T00:00:00Z"))),
                List.of(new GitHubCommitSummaryResponse.Parent("1111111", null)));
        when(client.commits("token", 22, "main", 1, 20)).thenReturn(List.of(summary));
        assertThat(service.commits(22, null, 0, 20).content()).singleElement()
                .extracting(c -> c.sha()).isEqualTo("abcdef1234567");
        verify(client).repository("token", 22);
        verify(client).commits("token", 22, "main", 1, 20);
    }

    @Test
    void reportsMissingPatchAsLimitedEvidenceAndPreservesRenameMetadata() {
        when(client.commit("token", 22, "abcdef1", 1, 100)).thenReturn(detail(null, "renamed", "old.txt"));
        var result = service.commit(22, "abcdef1");
        assertThat(result.evidenceCompleteness()).isEqualTo("LIMITED");
        assertThat(result.evidenceLimitations()).isNotEmpty();
        assertThat(result.files()).singleElement().satisfies(file -> {
            assertThat(file.status()).isEqualTo("renamed");
            assertThat(file.previousPath()).isEqualTo("old.txt");
            assertThat(file.patchAvailable()).isFalse();
        });
    }

    @Test
    void returnsAvailableDiffWithoutLosingChangeStatistics() {
        when(client.commit("token", 22, "abcdef1", 1, 100)).thenReturn(detail("@@ -1 +1 @@", "modified", null));
        var result = service.diff(22, "abcdef1");
        assertThat(result.evidenceCompleteness()).isEqualTo("COMPLETE");
        assertThat(result.files()).singleElement().satisfies(file -> {
            assertThat(file.additions()).isEqualTo(2);
            assertThat(file.deletions()).isEqualTo(1);
        });
    }

    private GitHubCommitDetailResponse detail(String patch, String status, String previous) {
        return new GitHubCommitDetailResponse("abcdef1",
                new GitHubCommitSummaryResponse.GitCommit("change",
                        new GitHubCommitSummaryResponse.GitAuthor("Dev", null, Instant.parse("2026-01-01T00:00:00Z"))),
                List.of(), new GitHubCommitDetailResponse.Stats(2, 1, 3),
                List.of(new GitHubCommitDetailResponse.FileChange("blob", "new.txt", status, 2, 1, 3, previous, patch)));
    }

    private GitHubRepositoryResponse repository() {
        return new GitHubRepositoryResponse(22, "repo", "owner/repo",
                new GitHubRepositoryResponse.GitHubOwner("owner"), null, false, false, false,
                true, "https://github.com/owner/repo", "main", "Java", Instant.now());
    }
}
