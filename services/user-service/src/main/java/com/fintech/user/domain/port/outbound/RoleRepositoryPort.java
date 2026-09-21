package com.fintech.user.domain.port.outbound;

import com.fintech.user.domain.model.Role;
import com.fintech.user.domain.model.RoleName;

import java.util.List;
import java.util.Optional;

public interface RoleRepositoryPort {
    Optional<Role> findByName(RoleName name);
    List<Role> findAll();
}
