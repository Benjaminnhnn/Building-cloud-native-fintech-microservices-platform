package com.fintech.ledger.domain.port.out;

import com.fintech.ledger.domain.model.AccountBalance;
import java.util.Optional;
import java.util.UUID;

public interface AccountBalanceRepositoryPort {
    Optional<AccountBalance> findByAccountId(UUID accountId);
    AccountBalance save(AccountBalance accountBalance);
}
