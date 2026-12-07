package com.deployguard.identity.repository;

import com.deployguard.identity.domain.Role;
import com.deployguard.identity.domain.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByName(RoleName name);
}
