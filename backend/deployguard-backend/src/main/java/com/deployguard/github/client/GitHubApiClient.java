package com.deployguard.github.client;

import com.deployguard.common.exception.ExternalServiceException;
import com.deployguard.common.exception.NotFoundException;
import com.deployguard.common.exception.RateLimitException;
import com.deployguard.github.config.GitHubProperties;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Component
public class GitHubApiClient {

    private final RestClient restClient;
    private final GitHubProperties properties;

    public GitHubApiClient(RestClient gitHubRestClient, GitHubProperties properties) {
        this.restClient = gitHubRestClient;
        this.properties = properties;
    }

    public GitHubTokenResponse exchangeCode(String code) {
        try {
            GitHubTokenResponse response = restClient.post()
                    .uri(properties.oauthBaseUrl() + "/login/oauth/access_token")
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "client_id", properties.clientId(),
                            "client_secret", properties.clientSecret(),
                            "code", code,
                            "redirect_uri", properties.callbackUrl()
                    ))
                    .retrieve()
                    .body(GitHubTokenResponse.class);
            if (response == null || response.accessToken() == null || response.error() != null) {
                throw new ExternalServiceException("GitHub rejected the authorization code");
            }
            return response;
        } catch (RestClientResponseException exception) {
            throw mapException(exception);
        }
    }

    public GitHubAccountResponse currentAccount(String accessToken) {
        return get(properties.apiBaseUrl() + "/user", accessToken, GitHubAccountResponse.class);
    }

    public List<GitHubRepositoryResponse> repositories(String accessToken, int page, int perPage) {
        GitHubRepositoryResponse[] response = get(
                properties.apiBaseUrl() + "/user/repos?affiliation=owner,collaborator,organization_member"
                        + "&visibility=all&sort=updated&direction=desc&per_page=" + perPage + "&page=" + page,
                accessToken,
                GitHubRepositoryResponse[].class);
        return response == null ? List.of() : Arrays.asList(response);
    }

    public List<GitHubRepositoryResponse> publicRepositories(String username, int page, int perPage) {
        GitHubRepositoryResponse[] response = get(
                properties.apiBaseUrl() + "/users/{username}/repos?type=owner&sort=updated&direction=desc"
                        + "&per_page={perPage}&page={page}",
                null, GitHubRepositoryResponse[].class, username, perPage, page);
        return response == null ? List.of() : Arrays.asList(response);
    }

    public GitHubRepositoryResponse publicRepository(String owner, String repository) {
        return get(properties.apiBaseUrl() + "/repos/{owner}/{repository}", null,
                GitHubRepositoryResponse.class, owner, repository);
    }

    public List<GitHubCommitSummaryResponse> publicCommits(
            String owner, String repository, String branch, int page, int perPage) {
        GitHubCommitSummaryResponse[] response = get(properties.apiBaseUrl()
                        + "/repos/{owner}/{repository}/commits?sha={branch}&per_page={perPage}&page={page}",
                null, GitHubCommitSummaryResponse[].class, owner, repository, branch, perPage, page);
        return response == null ? List.of() : Arrays.asList(response);
    }

    public GitHubCommitDetailResponse publicCommit(
            String owner, String repository, String sha, int page, int perPage) {
        return get(properties.apiBaseUrl()
                        + "/repos/{owner}/{repository}/commits/{sha}?per_page={perPage}&page={page}",
                null, GitHubCommitDetailResponse.class, owner, repository, sha, perPage, page);
    }

    public GitHubRepositoryResponse repository(String accessToken, long repositoryId) {
        return get(properties.apiBaseUrl() + "/repositories/" + repositoryId,
                accessToken, GitHubRepositoryResponse.class);
    }

    public List<GitHubCommitSummaryResponse> commits(
            String accessToken, long repositoryId, String branch, int page, int perPage
    ) {
        GitHubCommitSummaryResponse[] response = get(properties.apiBaseUrl() + "/repositories/" + repositoryId
                        + "/commits?sha={branch}&per_page={perPage}&page={page}", accessToken,
                GitHubCommitSummaryResponse[].class, branch, perPage, page);
        return response == null ? List.of() : Arrays.asList(response);
    }

    public GitHubCommitDetailResponse commit(
            String accessToken, long repositoryId, String sha, int page, int perPage
    ) {
        return get(properties.apiBaseUrl() + "/repositories/" + repositoryId
                        + "/commits/{sha}?per_page={perPage}&page={page}", accessToken,
                GitHubCommitDetailResponse.class, sha, perPage, page);
    }

    public GitHubCommitDetailResponse revision(String token, long repositoryId, String ref) {
        return get(properties.apiBaseUrl() + "/repositories/{id}/commits/{ref}?per_page=1",
                token, GitHubCommitDetailResponse.class, repositoryId, ref);
    }

    public record Comparison(String status, List<GitHubCommitDetailResponse.FileChange> files) {}

    public Comparison compare(String token, long repositoryId, String base, String head) {
        return get(properties.apiBaseUrl() + "/repositories/{id}/compare/{base}...{head}?per_page=1",
                token, Comparison.class, repositoryId, base, head);
    }

    private <T> T get(String url, String accessToken, Class<T> responseType, Object... uriVariables) {
        try {
            return restClient.get()
                    .uri(url, uriVariables)
                    .headers(headers -> {
                        if (accessToken != null && !accessToken.isBlank()) {
                            headers.setBearerAuth(accessToken);
                        }
                        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
                        headers.set("X-GitHub-Api-Version", "2022-11-28");
                    })
                    .retrieve()
                    .body(responseType);
        } catch (RestClientResponseException exception) {
            throw mapException(exception);
        } catch (RuntimeException exception) {
            throw new ExternalServiceException("GitHub is unavailable", exception);
        }
    }

    private RuntimeException mapException(RestClientResponseException exception) {
        if (exception.getStatusCode().value() == 401) {
            return new GitHubCredentialException("GitHub credential is invalid or revoked");
        }
        if (exception.getStatusCode().value() == 404) {
            return new NotFoundException("GitHub repository was not found or is not accessible");
        }
        String remaining = exception.getResponseHeaders() == null
                ? null : exception.getResponseHeaders().getFirst("X-RateLimit-Remaining");
        if (exception.getStatusCode().value() == 403 && "0".equals(remaining)) {
            return new RateLimitException("GitHub API rate limit exceeded");
        }
        return new ExternalServiceException("GitHub request failed with status " + exception.getStatusCode().value());
    }
}
