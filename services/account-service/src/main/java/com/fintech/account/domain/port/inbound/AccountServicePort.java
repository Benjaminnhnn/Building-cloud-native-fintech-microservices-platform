package com.fintech.account.domain.port.inbound;

import com.fintech.account.domain.model.Account;
import com.fintech.account.domain.model.BalanceHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface AccountServicePort {
    Account createAccount(CreateAccountCommand command);
    Account getAccountById(UUID id);
    Account getAccountByNumber(String accountNumber);
    List<Account> getAccountsByUserId(UUID userId);
    Account updateBalance(UpdateBalanceCommand command);
    void freezeAccount(UUID id);
    void closeAccount(UUID id);
    Page<BalanceHistory> getBalanceHistory(UUID accountId, Pageable pageable);
}
