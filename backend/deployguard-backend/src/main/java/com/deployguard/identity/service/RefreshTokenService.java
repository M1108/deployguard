package com.deployguard.identity.service;

import com.deployguard.common.exception.UnauthorizedException;
import com.deployguard.common.security.HashingService;
import com.deployguard.identity.domain.RefreshToken;
import com.deployguard.identity.domain.User;
import com.deployguard.identity.repository.RefreshTokenRepository;
import com.deployguard.identity.security.JwtProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final HashingService hashingService;
    private final SecureRandom secureRandom;
    private final JwtProperties properties;
    private final Clock clock;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            HashingService hashingService,
            SecureRandom secureRandom,
            JwtProperties properties,
            Clock clock
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.hashingService = hashingService;
        this.secureRandom = secureRandom;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public IssuedRefreshToken issue(User user) {
        return create(user, UUID.randomUUID().toString());
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public RotatedRefreshToken rotate(String rawToken) {
        Instant now = Instant.now(clock);
        RefreshToken current = refreshTokenRepository.findByTokenHashForUpdate(hashingService.sha256(rawToken))
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if (current.isRevoked()) {
            refreshTokenRepository.revokeActiveFamily(current.getFamilyId(), now);
            throw new UnauthorizedException("Refresh token reuse detected");
        }
        if (!current.getExpiresAt().isAfter(now)) {
            current.revoke(now);
            throw new UnauthorizedException("Refresh token expired");
        }

        IssuedRefreshToken replacement = create(current.getUser(), current.getFamilyId());
        current.rotate(now, hashingService.sha256(replacement.value()));
        return new RotatedRefreshToken(current.getUser(), replacement);
    }

    @Transactional
    public void logout(String rawToken) {
        Instant now = Instant.now(clock);
        refreshTokenRepository.findByTokenHashForUpdate(hashingService.sha256(rawToken))
                .ifPresent(token -> refreshTokenRepository.revokeActiveFamily(token.getFamilyId(), now));
    }

    private IssuedRefreshToken create(User user, String familyId) {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant now = Instant.now(clock);
        Instant expiresAt = now.plus(properties.refreshTokenTtl());
        refreshTokenRepository.save(new RefreshToken(
                user, hashingService.sha256(rawToken), familyId, expiresAt, now));
        return new IssuedRefreshToken(rawToken, expiresAt);
    }

    public record IssuedRefreshToken(String value, Instant expiresAt) {
    }

    public record RotatedRefreshToken(User user, IssuedRefreshToken refreshToken) {
    }
}
