package com.fintech.user.adapter.outbound.persistence;

import com.fintech.user.domain.model.Role;
import com.fintech.user.domain.model.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RoleJpaRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(RoleName name);
}
