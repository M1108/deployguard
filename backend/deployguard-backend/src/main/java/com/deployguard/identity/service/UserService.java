package com.deployguard.identity.service;

import com.deployguard.common.exception.NotFoundException;
import com.deployguard.identity.repository.UserRepository;
import com.deployguard.identity.security.CurrentUserService;
import com.deployguard.identity.web.UserResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;

    public UserService(UserRepository userRepository, CurrentUserService currentUserService) {
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public UserResponse currentUser() {
        return userRepository.findById(currentUserService.requireUserId())
                .map(UserResponse::from)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }
}
