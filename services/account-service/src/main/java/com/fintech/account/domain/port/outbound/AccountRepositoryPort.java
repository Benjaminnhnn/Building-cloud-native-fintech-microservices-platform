package com.fintech.account.domain.port.outbound;

import com.fintech.account.domain.model.Account;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountRepositoryPort {
    Account save(Account account);
    Optional<Account> findById(UUID id);
    Optional<Account> findByAccountNumber(String accountNumber);
    List<Account> findByUserId(UUID userId);
    boolean existsByAccountNumber(String accountNumber);
    void deleteById(UUID id);
}
