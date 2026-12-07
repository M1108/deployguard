package com.deployguard.github.repository;

import com.deployguard.github.domain.GitHubOAuthState;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface GitHubOAuthStateRepository extends JpaRepository<GitHubOAuthState, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<GitHubOAuthState> findByStateHash(String stateHash);
}
