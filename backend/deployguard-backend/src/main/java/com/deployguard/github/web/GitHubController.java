package com.deployguard.github.web;

import com.deployguard.github.config.GitHubProperties;
import com.deployguard.github.service.GitHubConnectionService;
import com.deployguard.github.service.GitHubCommitService;
import com.deployguard.github.service.GitHubRepositoryService;
import com.deployguard.github.service.PublicGitHubService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@Validated
@RestController
@RequestMapping("/api/v1/github")
public class GitHubController {

    private final GitHubConnectionService connectionService;
    private final GitHubRepositoryService repositoryService;
    private final GitHubCommitService commitService;
    private final GitHubProperties properties;
    private final PublicGitHubService publicGitHubService;

    public GitHubController(
            GitHubConnectionService connectionService,
            GitHubRepositoryService repositoryService,
            GitHubCommitService commitService,
            GitHubProperties properties,
            PublicGitHubService publicGitHubService
    ) {
        this.connectionService = connectionService;
        this.repositoryService = repositoryService;
        this.commitService = commitService;
        this.properties = properties;
        this.publicGitHubService = publicGitHubService;
    }

    @GetMapping("/public/users/{username}/repositories")
    PagedResponse<RepositoryResponse> publicRepositories(
            @PathVariable @Pattern(regexp = "^[A-Za-z0-9](?:[A-Za-z0-9-]{0,37}[A-Za-z0-9])?$") String username,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "12") @Min(1) @Max(100) int size
    ) {
        return publicGitHubService.repositories(username, page, size);
    }

    @GetMapping("/public/repositories/{owner}/{repository}")
    RepositoryResponse publicRepository(@PathVariable @Pattern(regexp = "^[A-Za-z0-9-]{1,39}$") String owner,
                                        @PathVariable @Pattern(regexp = "^[A-Za-z0-9._-]{1,100}$") String repository) {
        return publicGitHubService.repository(owner, repository);
    }

    @GetMapping("/public/repositories/{owner}/{repository}/commits")
    PagedResponse<CommitSummaryResponse> publicCommits(
            @PathVariable @Pattern(regexp = "^[A-Za-z0-9-]{1,39}$") String owner,
            @PathVariable @Pattern(regexp = "^[A-Za-z0-9._-]{1,100}$") String repository,
            @RequestParam(required = false) String branch,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "30") @Min(1) @Max(100) int size) {
        return publicGitHubService.commits(owner, repository, branch, page, size);
    }

    @GetMapping("/public/repositories/{owner}/{repository}/commits/{sha}")
    CommitDetailResponse publicCommit(@PathVariable @Pattern(regexp = "^[A-Za-z0-9-]{1,39}$") String owner,
                                      @PathVariable @Pattern(regexp = "^[A-Za-z0-9._-]{1,100}$") String repository,
                                      @PathVariable @Pattern(regexp = "^[0-9a-fA-F]{7,40}$") String sha) {
        return publicGitHubService.commit(owner, repository, sha);
    }

    @GetMapping("/public/repositories/{owner}/{repository}/commits/{sha}/analysis")
    com.deployguard.analysis.web.PublicAnalysisResponse publicAnalysis(
            @PathVariable @Pattern(regexp = "^[A-Za-z0-9-]{1,39}$") String owner,
            @PathVariable @Pattern(regexp = "^[A-Za-z0-9._-]{1,100}$") String repository,
            @PathVariable @Pattern(regexp = "^[0-9a-fA-F]{7,40}$") String sha) {
        return publicGitHubService.analyze(owner, repository, sha);
    }

    @GetMapping("/connect")
    GitHubAuthorizationResponse connect() {
        return new GitHubAuthorizationResponse(connectionService.authorizationUri().toString());
    }

    @GetMapping("/callback")
    ResponseEntity<Void> callback(
            @RequestParam(required = false) String code,
            @RequestParam String state,
            @RequestParam(required = false) String error
    ) {
        if (error != null || code == null || code.isBlank()) {
            connectionService.rejectConnection(state);
            return ResponseEntity.status(302)
                    .location(URI.create(properties.frontendFailureUrl()))
                    .build();
        }
        connectionService.completeConnection(code, state);
        return ResponseEntity.status(302)
                .location(URI.create(properties.frontendSuccessUrl()))
                .build();
    }

    @GetMapping("/connection")
    GitHubConnectionResponse connection() {
        return connectionService.status();
    }

    @DeleteMapping("/connection")
    ResponseEntity<Void> disconnect() {
        connectionService.disconnect();
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/repositories")
    PagedResponse<RepositoryResponse> repositories(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "all") @Pattern(regexp = "all|public|private") String visibility,
            @RequestParam(required = false) String language,
            @RequestParam(defaultValue = "updated") @Pattern(regexp = "updated|name") String sort,
            @RequestParam(defaultValue = "desc") @Pattern(regexp = "asc|desc") String direction,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return repositoryService.repositories(search, visibility, language, sort, direction, page, size);
    }

    @GetMapping("/repositories/{repositoryId}")
    RepositoryResponse repository(@PathVariable @Min(1) long repositoryId) {
        return repositoryService.repository(repositoryId);
    }

    @GetMapping("/repositories/{repositoryId}/commits")
    PagedResponse<CommitSummaryResponse> commits(
            @PathVariable @Min(1) long repositoryId,
            @RequestParam(required = false) String branch,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "30") @Min(1) @Max(100) int size
    ) {
        return commitService.commits(repositoryId, branch, page, size);
    }

    @GetMapping("/repositories/{repositoryId}/commits/{sha}")
    CommitDetailResponse commit(@PathVariable @Min(1) long repositoryId,
                                @PathVariable @Pattern(regexp = "^[0-9a-fA-F]{7,40}$") String sha) {
        return commitService.commit(repositoryId, sha);
    }

    @GetMapping("/repositories/{repositoryId}/commits/{sha}/diff")
    CommitDiffResponse diff(@PathVariable @Min(1) long repositoryId,
                            @PathVariable @Pattern(regexp = "^[0-9a-fA-F]{7,40}$") String sha) {
        return commitService.diff(repositoryId, sha);
    }
}
