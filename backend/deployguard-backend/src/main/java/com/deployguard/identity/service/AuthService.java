package com.deployguard.identity.service;

import com.deployguard.common.exception.ConflictException;
import com.deployguard.common.exception.NotFoundException;
import com.deployguard.common.exception.UnauthorizedException;
import com.deployguard.identity.domain.Role;
import com.deployguard.identity.domain.RoleName;
import com.deployguard.identity.domain.User;
import com.deployguard.identity.repository.RoleRepository;
import com.deployguard.identity.repository.UserRepository;
import com.deployguard.identity.security.JwtTokenService;
import com.deployguard.identity.security.UserPrincipal;
import com.deployguard.identity.web.AuthResponse;
import com.deployguard.identity.web.LoginRequest;
import com.deployguard.identity.web.RegistrationRequest;
import com.deployguard.identity.web.UserResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;
    private final RefreshTokenService refreshTokenService;
    private final Clock clock;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtTokenService jwtTokenService,
            RefreshTokenService refreshTokenService,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtTokenService = jwtTokenService;
        this.refreshTokenService = refreshTokenService;
        this.clock = clock;
    }

    @Transactional
    public UserResponse register(RegistrationRequest request) {
        String username = request.username().trim();
        String email = normalizeEmail(request.email());
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ConflictException("Password must not exceed 72 UTF-8 bytes");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email is already registered");
        }
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Username is already registered");
        }
        Role userRole = roleRepository.findByName(RoleName.USER)
                .orElseThrow(() -> new IllegalStateException("USER role is not configured"));
        User user = new User(username, email, passwordEncoder.encode(request.password()), userRole, Instant.now(clock));
        try {
            return UserResponse.from(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("Username or email is already registered");
        }
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        try {
            UserPrincipal principal = (UserPrincipal) authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(normalizeEmail(request.email()), request.password()))
                    .getPrincipal();
            User user = userRepository.findById(principal.userId())
                    .orElseThrow(() -> new NotFoundException("User not found"));
            return tokensFor(user, refreshTokenService.issue(user));
        } catch (BadCredentialsException exception) {
            throw new UnauthorizedException("Invalid credentials");
        }
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResponse refresh(String rawRefreshToken) {
        RefreshTokenService.RotatedRefreshToken rotated = refreshTokenService.rotate(rawRefreshToken);
        return tokensFor(rotated.user(), rotated.refreshToken());
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenService.logout(rawRefreshToken);
    }

    private AuthResponse tokensFor(User user, RefreshTokenService.IssuedRefreshToken refreshToken) {
        JwtTokenService.AccessToken accessToken = jwtTokenService.createAccessToken(user);
        return new AuthResponse(
                accessToken.value(), "Bearer", accessToken.expiresAt(),
                refreshToken.value(), refreshToken.expiresAt(), UserResponse.from(user));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
