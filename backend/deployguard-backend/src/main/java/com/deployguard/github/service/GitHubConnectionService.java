package com.deployguard.github.service;

import com.deployguard.common.exception.ConflictException;
import com.deployguard.common.exception.ConfigurationException;
import com.deployguard.common.exception.NotFoundException;
import com.deployguard.common.exception.UnauthorizedException;
import com.deployguard.common.security.HashingService;
import com.deployguard.github.client.GitHubAccountResponse;
import com.deployguard.github.client.GitHubApiClient;
import com.deployguard.github.client.GitHubTokenResponse;
import com.deployguard.github.config.GitHubProperties;
import com.deployguard.github.domain.GitHubConnection;
import com.deployguard.github.domain.GitHubConnectionStatus;
import com.deployguard.github.domain.GitHubOAuthState;
import com.deployguard.github.repository.GitHubConnectionRepository;
import com.deployguard.github.repository.GitHubOAuthStateRepository;
import com.deployguard.github.security.TokenEncryptionService;
import com.deployguard.github.web.GitHubConnectionResponse;
import com.deployguard.identity.domain.User;
import com.deployguard.identity.repository.UserRepository;
import com.deployguard.identity.security.CurrentUserService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;

@Service
public class GitHubConnectionService {

    private final GitHubConnectionRepository connectionRepository;
    private final GitHubOAuthStateRepository stateRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;
    private final GitHubApiClient gitHubApiClient;
    private final TokenEncryptionService tokenEncryptionService;
    private final HashingService hashingService;
    private final SecureRandom secureRandom;
    private final GitHubProperties properties;
    private final Clock clock;

    public GitHubConnectionService(
            GitHubConnectionRepository connectionRepository,
            GitHubOAuthStateRepository stateRepository,
            UserRepository userRepository,
            CurrentUserService currentUserService,
            GitHubApiClient gitHubApiClient,
            TokenEncryptionService tokenEncryptionService,
            HashingService hashingService,
            SecureRandom secureRandom,
            GitHubProperties properties,
            Clock clock
    ) {
        this.connectionRepository = connectionRepository;
        this.stateRepository = stateRepository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
        this.gitHubApiClient = gitHubApiClient;
        this.tokenEncryptionService = tokenEncryptionService;
        this.hashingService = hashingService;
        this.secureRandom = secureRandom;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public URI authorizationUri() {
        if (!properties.oauthConfigured()) {
            throw new ConfigurationException("GitHub OAuth is not configured");
        }
        User user = userRepository.findById(currentUserService.requireUserId())
                .orElseThrow(() -> new NotFoundException("User not found"));
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant now = Instant.now(clock);
        stateRepository.save(new GitHubOAuthState(
                user, hashingService.sha256(state), now.plus(properties.oauthStateTtl()), now));
        return UriComponentsBuilder.fromUriString(properties.oauthBaseUrl() + "/login/oauth/authorize")
                .queryParam("client_id", properties.clientId())
                .queryParam("redirect_uri", properties.callbackUrl())
                .queryParam("scope", properties.scopes().replace(',', ' '))
                .queryParam("state", state)
                .build()
                .encode()
                .toUri();
    }

    @Transactional
    public void completeConnection(String code, String state) {
        GitHubOAuthState storedState = consumeState(state);
        Instant now = Instant.now(clock);

        GitHubTokenResponse token = gitHubApiClient.exchangeCode(code);
        GitHubAccountResponse account = gitHubApiClient.currentAccount(token.accessToken());
        User user = storedState.getUser();
        String encryptedToken = tokenEncryptionService.encrypt(token.accessToken(), user.getId());
        GitHubConnection connection = connectionRepository.findByUserId(user.getId())
                .orElseGet(() -> new GitHubConnection(
                        user, account.id(), account.login(), account.profileUrl(), encryptedToken,
                        token.scope() == null ? properties.scopes() : token.scope(), now));
        if (connection.getId() != null) {
            connection.update(
                    account.id(), account.login(), account.profileUrl(), encryptedToken,
                    token.scope() == null ? properties.scopes() : token.scope(), now);
        }
        try {
            connectionRepository.saveAndFlush(connection);
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("This GitHub account is already connected");
        }
    }

    @Transactional
    public void rejectConnection(String state) {
        consumeState(state);
    }

    private GitHubOAuthState consumeState(String state) {
        Instant now = Instant.now(clock);
        GitHubOAuthState storedState = stateRepository.findByStateHash(hashingService.sha256(state))
                .orElseThrow(() -> new UnauthorizedException("Invalid OAuth state"));
        if (storedState.getConsumedAt() != null) {
            throw new UnauthorizedException("OAuth state has already been used");
        }
        storedState.consume(now);
        if (!storedState.getExpiresAt().isAfter(now)) {
            throw new UnauthorizedException("OAuth state expired");
        }
        return storedState;
    }

    @Transactional(readOnly = true)
    public GitHubConnectionResponse status() {
        return connectionRepository.findByUserId(currentUserService.requireUserId())
                .map(GitHubConnectionResponse::from)
                .orElseGet(GitHubConnectionResponse::disconnected);
    }

    @Transactional
    public void disconnect() {
        connectionRepository.findByUserId(currentUserService.requireUserId())
                .ifPresent(connectionRepository::delete);
    }

    @Transactional(readOnly = true)
    public AuthorizedConnection authorizedConnection() {
        long userId = currentUserService.requireUserId();
        GitHubConnection connection = connectionRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("GitHub account is not connected"));
        if (connection.getStatus() != GitHubConnectionStatus.ACTIVE) {
            throw new UnauthorizedException("GitHub connection is not active");
        }
        return new AuthorizedConnection(
                connection.getId(), userId,
                tokenEncryptionService.decrypt(connection.getEncryptedAccessToken(), userId));
    }

    @Transactional
    public void markRevoked(long connectionId) {
        connectionRepository.findById(connectionId)
                .ifPresent(connection -> connection.markRevoked(Instant.now(clock)));
    }

    public record AuthorizedConnection(long connectionId, long userId, String accessToken) {
    }
}
