package com.deployguard.github;

import com.deployguard.github.client.GitHubApiClient;
import com.deployguard.github.client.GitHubCredentialException;
import com.deployguard.github.client.GitHubRepositoryResponse;
import com.deployguard.github.service.GitHubConnectionService;
import com.deployguard.github.service.GitHubRepositoryService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GitHubRepositoryServiceTest {

    private final GitHubConnectionService connections = mock(GitHubConnectionService.class);
    private final GitHubApiClient client = mock(GitHubApiClient.class);
    private final GitHubRepositoryService service = new GitHubRepositoryService(connections, client);

    @Test
    void filtersSortsAndPaginatesAuthorizedRepositories() {
        when(connections.authorizedConnection())
                .thenReturn(new GitHubConnectionService.AuthorizedConnection(7, 3, "secret"));
        when(client.repositories("secret", 1, 100)).thenReturn(List.of(
                repository(1, "zeta", true, "Java", "2026-01-01T00:00:00Z"),
                repository(2, "alpha", true, "Java", "2026-02-01T00:00:00Z"),
                repository(3, "public", false, "Java", "2026-03-01T00:00:00Z")));

        var result = service.repositories(null, "private", "java", "name", "asc", 0, 1);

        assertThat(result.totalElements()).isEqualTo(2);
        assertThat(result.totalPages()).isEqualTo(2);
        assertThat(result.content()).singleElement().extracting(r -> r.name()).isEqualTo("alpha");
    }

    @Test
    void revokedCredentialMarksConnectionRevoked() {
        when(connections.authorizedConnection())
                .thenReturn(new GitHubConnectionService.AuthorizedConnection(7, 3, "secret"));
        when(client.repository("secret", 99)).thenThrow(new GitHubCredentialException("revoked"));

        assertThatThrownBy(() -> service.repository(99)).isInstanceOf(GitHubCredentialException.class);
        verify(connections).markRevoked(7);
    }

    private GitHubRepositoryResponse repository(long id, String name, boolean privateRepository,
                                                  String language, String updatedAt) {
        return new GitHubRepositoryResponse(id, name, "owner/" + name,
                new GitHubRepositoryResponse.GitHubOwner("owner"), "description", false, false, false,
                privateRepository, "https://github.com/owner/" + name, "main", language, Instant.parse(updatedAt));
    }
}
