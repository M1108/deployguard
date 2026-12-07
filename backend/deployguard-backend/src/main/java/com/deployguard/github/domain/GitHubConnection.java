package com.deployguard.github.domain;

import com.deployguard.identity.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "github_connections")
public class GitHubConnection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "github_account_id", nullable = false, unique = true)
    private long githubAccountId;

    @Column(name = "github_username", nullable = false, length = 100)
    private String githubUsername;

    @Column(name = "github_profile_url", nullable = false, length = 500)
    private String githubProfileUrl;

    @Column(name = "encrypted_access_token", nullable = false, columnDefinition = "TEXT")
    private String encryptedAccessToken;

    @Column(nullable = false, length = 500)
    private String scopes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GitHubConnectionStatus status;

    @Column(name = "connected_at", nullable = false)
    private Instant connectedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected GitHubConnection() {
    }

    public GitHubConnection(
            User user,
            long githubAccountId,
            String githubUsername,
            String githubProfileUrl,
            String encryptedAccessToken,
            String scopes,
            Instant now
    ) {
        this.user = user;
        update(githubAccountId, githubUsername, githubProfileUrl, encryptedAccessToken, scopes, now);
        this.connectedAt = now;
    }

    public void update(
            long githubAccountId,
            String githubUsername,
            String githubProfileUrl,
            String encryptedAccessToken,
            String scopes,
            Instant now
    ) {
        this.githubAccountId = githubAccountId;
        this.githubUsername = githubUsername;
        this.githubProfileUrl = githubProfileUrl;
        this.encryptedAccessToken = encryptedAccessToken;
        this.scopes = scopes;
        this.status = GitHubConnectionStatus.ACTIVE;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public long getGitHubAccountId() {
        return githubAccountId;
    }

    public String getGitHubUsername() {
        return githubUsername;
    }

    public String getGitHubProfileUrl() {
        return githubProfileUrl;
    }

    public String getEncryptedAccessToken() {
        return encryptedAccessToken;
    }

    public String getScopes() {
        return scopes;
    }

    public GitHubConnectionStatus getStatus() {
        return status;
    }

    public Instant getConnectedAt() {
        return connectedAt;
    }

    public void markRevoked(Instant now) {
        this.status = GitHubConnectionStatus.REVOKED;
        this.updatedAt = now;
    }
}
