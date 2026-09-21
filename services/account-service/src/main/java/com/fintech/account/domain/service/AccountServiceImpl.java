package com.fintech.account.domain.service;

import com.fintech.account.adapter.outbound.kafka.AccountCreatedEvent;
import com.fintech.account.adapter.outbound.kafka.BalanceUpdatedEvent;
import com.fintech.account.domain.model.Account;
import com.fintech.account.domain.model.AccountStatus;
import com.fintech.account.domain.model.BalanceHistory;
import com.fintech.account.domain.model.OperationType;
import com.fintech.account.domain.port.inbound.AccountServicePort;
import com.fintech.account.domain.port.inbound.CreateAccountCommand;
import com.fintech.account.domain.port.inbound.UpdateBalanceCommand;
import com.fintech.account.domain.port.outbound.AccountRepositoryPort;
import com.fintech.account.domain.port.outbound.BalanceHistoryRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountServicePort {

    private final AccountRepositoryPort accountRepositoryPort;
    private final BalanceHistoryRepositoryPort balanceHistoryRepositoryPort;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Override
    @Transactional
    public Account createAccount(CreateAccountCommand command) {
        String accountNumber = generateAccountNumber();
        while (accountRepositoryPort.existsByAccountNumber(accountNumber)) {
            accountNumber = generateAccountNumber();
        }

        Account account = Account.builder()
                .userId(command.getUserId())
                .accountType(command.getAccountType())
                .accountNumber(accountNumber)
                .currency(command.getCurrency() != null ? command.getCurrency() : "VND")
                .status(AccountStatus.ACTIVE)
                .balance(BigDecimal.ZERO)
                .dailyTransactionLimit(command.getDailyTransactionLimit() != null ? 
                        command.getDailyTransactionLimit() : new BigDecimal("100000000"))
                .build();

        Account savedAccount = accountRepositoryPort.save(account);

        AccountCreatedEvent event = AccountCreatedEvent.builder()
                .accountId(savedAccount.getId())
                .userId(savedAccount.getUserId())
                .accountNumber(savedAccount.getAccountNumber())
                .accountType(savedAccount.getAccountType())
                .currency(savedAccount.getCurrency())
                .build();
        kafkaTemplate.send("account.created", event);

        return savedAccount;
    }

    @Override
    @Transactional(readOnly = true)
    public Account getAccountById(UUID id) {
        return accountRepositoryPort.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Account not found: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Account getAccountByNumber(String accountNumber) {
        return accountRepositoryPort.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Account not found: " + accountNumber));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Account> getAccountsByUserId(UUID userId) {
        return accountRepositoryPort.findByUserId(userId);
    }

    @Override
    @Transactional
    public Account updateBalance(UpdateBalanceCommand command) {
        Account account = getAccountById(command.getAccountId());
        BigDecimal previousBalance = account.getBalance();

        if (command.getOperationType() == OperationType.CREDIT) {
            account.credit(command.getAmount());
        } else {
            account.debit(command.getAmount());
        }

        Account savedAccount = accountRepositoryPort.save(account);

        BalanceHistory history = BalanceHistory.builder()
                .accountId(account.getId())
                .previousBalance(previousBalance)
                .newBalance(savedAccount.getBalance())
                .changeAmount(command.getAmount())
                .operationType(command.getOperationType())
                .referenceId(command.getReferenceId())
                .referenceType(command.getReferenceType())
                .build();
        balanceHistoryRepositoryPort.save(history);

        BalanceUpdatedEvent event = BalanceUpdatedEvent.builder()
                .accountId(savedAccount.getId())
                .previousBalance(previousBalance)
                .newBalance(savedAccount.getBalance())
                .changeAmount(command.getAmount())
                .operationType(command.getOperationType())
                .referenceId(command.getReferenceId())
                .build();
        kafkaTemplate.send("account.balance.updated", event);

        return savedAccount;
    }

    @Override
    @Transactional
    public void freezeAccount(UUID id) {
        Account account = getAccountById(id);
        account.freeze();
        accountRepositoryPort.save(account);
    }

    @Override
    @Transactional
    public void closeAccount(UUID id) {
        Account account = getAccountById(id);
        account.close();
        accountRepositoryPort.save(account);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BalanceHistory> getBalanceHistory(UUID accountId, Pageable pageable) {
        return balanceHistoryRepositoryPort.findByAccountId(accountId, pageable);
    }

    private String generateAccountNumber() {
        return String.format("FIN-%04d-%04d-%04d",
                ThreadLocalRandom.current().nextInt(10000),
                ThreadLocalRandom.current().nextInt(10000),
                ThreadLocalRandom.current().nextInt(10000));
    }
}
