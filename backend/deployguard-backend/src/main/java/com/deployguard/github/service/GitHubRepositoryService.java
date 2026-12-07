package com.deployguard.github.service;

import com.deployguard.github.client.GitHubApiClient;
import com.deployguard.github.client.GitHubCredentialException;
import com.deployguard.github.client.GitHubRepositoryResponse;
import com.deployguard.github.web.PagedResponse;
import com.deployguard.github.web.RepositoryResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

@Service
public class GitHubRepositoryService {

    private static final int GITHUB_PAGE_SIZE = 100;
    private static final int MAX_GITHUB_PAGES = 100;

    private final GitHubConnectionService connectionService;
    private final GitHubApiClient gitHubApiClient;

    public GitHubRepositoryService(GitHubConnectionService connectionService, GitHubApiClient gitHubApiClient) {
        this.connectionService = connectionService;
        this.gitHubApiClient = gitHubApiClient;
    }

    public PagedResponse<RepositoryResponse> repositories(
            String search,
            String visibility,
            String language,
            String sort,
            String direction,
            int page,
            int size
    ) {
        GitHubConnectionService.AuthorizedConnection connection = connectionService.authorizedConnection();
        try {
            List<GitHubRepositoryResponse> repositories = loadAll(connection.accessToken());
            Predicate<GitHubRepositoryResponse> filters = searchFilter(search)
                    .and(visibilityFilter(visibility))
                    .and(languageFilter(language));
            Comparator<GitHubRepositoryResponse> comparator = comparator(sort);
            if ("desc".equalsIgnoreCase(direction)) {
                comparator = comparator.reversed();
            }
            List<RepositoryResponse> filtered = repositories.stream()
                    .filter(filters)
                    .sorted(comparator)
                    .map(RepositoryResponse::from)
                    .toList();
            int from = Math.min(page * size, filtered.size());
            int to = Math.min(from + size, filtered.size());
            int totalPages = filtered.isEmpty() ? 0 : (filtered.size() + size - 1) / size;
            return new PagedResponse<>(filtered.subList(from, to), page, size, filtered.size(), totalPages);
        } catch (GitHubCredentialException exception) {
            connectionService.markRevoked(connection.connectionId());
            throw exception;
        }
    }

    public RepositoryResponse repository(long repositoryId) {
        GitHubConnectionService.AuthorizedConnection connection = connectionService.authorizedConnection();
        try {
            return RepositoryResponse.from(gitHubApiClient.repository(connection.accessToken(), repositoryId));
        } catch (GitHubCredentialException exception) {
            connectionService.markRevoked(connection.connectionId());
            throw exception;
        }
    }

    private List<GitHubRepositoryResponse> loadAll(String accessToken) {
        List<GitHubRepositoryResponse> repositories = new ArrayList<>();
        for (int page = 1; page <= MAX_GITHUB_PAGES; page++) {
            List<GitHubRepositoryResponse> nextPage = gitHubApiClient.repositories(accessToken, page, GITHUB_PAGE_SIZE);
            repositories.addAll(nextPage);
            if (nextPage.size() < GITHUB_PAGE_SIZE) {
                return repositories;
            }
        }
        throw new IllegalStateException("Authorized repository count exceeds supported pagination limit");
    }

    private Predicate<GitHubRepositoryResponse> searchFilter(String search) {
        if (search == null || search.isBlank()) {
            return repository -> true;
        }
        String value = search.trim().toLowerCase(Locale.ROOT);
        return repository -> repository.fullName().toLowerCase(Locale.ROOT).contains(value)
                || (repository.description() != null
                && repository.description().toLowerCase(Locale.ROOT).contains(value));
    }

    private Predicate<GitHubRepositoryResponse> visibilityFilter(String visibility) {
        if (visibility == null || visibility.isBlank() || "all".equalsIgnoreCase(visibility)) {
            return repository -> true;
        }
        boolean privateRepository = "private".equalsIgnoreCase(visibility);
        return repository -> repository.privateRepository() == privateRepository;
    }

    private Predicate<GitHubRepositoryResponse> languageFilter(String language) {
        if (language == null || language.isBlank()) {
            return repository -> true;
        }
        return repository -> language.equalsIgnoreCase(repository.language());
    }

    private Comparator<GitHubRepositoryResponse> comparator(String sort) {
        if ("name".equalsIgnoreCase(sort)) {
            return Comparator.comparing(GitHubRepositoryResponse::fullName, String.CASE_INSENSITIVE_ORDER);
        }
        return Comparator.comparing(
                GitHubRepositoryResponse::updatedAt,
                Comparator.nullsLast(Comparator.naturalOrder()));
    }
}
