package com.fintech.ledger.adapter.out.persistence;

import com.fintech.ledger.adapter.out.persistence.repository.AccountBalanceJpaRepository;
import com.fintech.ledger.domain.model.AccountBalance;
import com.fintech.ledger.domain.port.out.AccountBalanceRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AccountBalanceRepositoryAdapter implements AccountBalanceRepositoryPort {
    private final AccountBalanceJpaRepository repository;

    @Override
    public Optional<AccountBalance> findByAccountId(UUID accountId) {
        return repository.findByAccountId(accountId);
    }

    @Override
    public AccountBalance save(AccountBalance accountBalance) {
        return repository.save(accountBalance);
    }
}
