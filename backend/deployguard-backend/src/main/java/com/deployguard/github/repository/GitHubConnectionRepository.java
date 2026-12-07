package com.deployguard.github.repository;

import com.deployguard.github.domain.GitHubConnection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GitHubConnectionRepository extends JpaRepository<GitHubConnection, Long> {

    Optional<GitHubConnection> findByUserId(long userId);
}
