package com.fintech.ledger.adapter.out.persistence.repository;

import com.fintech.ledger.domain.model.AccountBalance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface AccountBalanceJpaRepository extends JpaRepository<AccountBalance, UUID> {
    Optional<AccountBalance> findByAccountId(UUID accountId);
}
