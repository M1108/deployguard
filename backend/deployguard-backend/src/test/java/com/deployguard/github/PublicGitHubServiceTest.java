package com.deployguard.github;

import com.deployguard.github.client.GitHubApiClient;
import com.deployguard.github.client.GitHubRepositoryResponse;
import com.deployguard.github.service.PublicGitHubService;
import com.deployguard.analysis.engine.RiskAnalysisEngine;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PublicGitHubServiceTest {
    @Test
    void returnsOnlyPublicRepositoriesWithoutCredentials() {
        GitHubApiClient client = mock(GitHubApiClient.class);
        when(client.publicRepositories("octocat", 1, 12)).thenReturn(List.of(
                repository(1, "public-repo", false), repository(2, "private-repo", true)));

        var result = new PublicGitHubService(client, mock(RiskAnalysisEngine.class)).repositories("octocat", 0, 12);

        assertThat(result.content()).extracting(repo -> repo.name()).containsExactly("public-repo");
        assertThat(result.content().getFirst().visibility()).isEqualTo("public");
    }

    private GitHubRepositoryResponse repository(long id, String name, boolean privateRepository) {
        return new GitHubRepositoryResponse(id, name, "octocat/" + name,
                new GitHubRepositoryResponse.GitHubOwner("octocat"), "Description", false, false, false,
                privateRepository, "https://github.com/octocat/" + name, "main", "Java", Instant.EPOCH);
    }
}
