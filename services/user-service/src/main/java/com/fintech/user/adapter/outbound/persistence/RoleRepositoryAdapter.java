package com.fintech.user.adapter.outbound.persistence;

import com.fintech.user.domain.model.Role;
import com.fintech.user.domain.model.RoleName;
import com.fintech.user.domain.port.outbound.RoleRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class RoleRepositoryAdapter implements RoleRepositoryPort {

    private final RoleJpaRepository jpaRepository;

    @Override
    public Optional<Role> findByName(RoleName name) {
        return jpaRepository.findByName(name);
    }

    @Override
    public List<Role> findAll() {
        return jpaRepository.findAll();
    }
}
