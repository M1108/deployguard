package com.deployguard.identity.web;

import com.deployguard.identity.domain.RoleName;
import com.deployguard.identity.domain.User;

import java.time.Instant;
import java.util.Set;
import java.util.stream.Collectors;

public record UserResponse(Long id, String username, String email, Set<RoleName> roles, Instant createdAt) {

    public static UserResponse from(User user) {
        Set<RoleName> roles = user.getRoles().stream()
                .map(role -> role.getName())
                .collect(Collectors.toUnmodifiableSet());
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), roles, user.getCreatedAt());
    }
}
