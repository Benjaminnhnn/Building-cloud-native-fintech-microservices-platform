package com.fintech.account.adapter.inbound.rest;

import com.fintech.account.adapter.inbound.rest.dto.AccountResponse;
import com.fintech.account.adapter.inbound.rest.dto.BalanceHistoryResponse;
import com.fintech.account.adapter.inbound.rest.dto.CreateAccountRequest;
import com.fintech.account.adapter.inbound.rest.dto.UpdateBalanceRequest;
import com.fintech.account.adapter.inbound.rest.mapper.AccountMapper;
import com.fintech.account.domain.port.inbound.AccountServicePort;
import com.fintech.account.domain.port.inbound.CreateAccountCommand;
import com.fintech.account.domain.port.inbound.UpdateBalanceCommand;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountServicePort accountServicePort;
    private final AccountMapper accountMapper;

    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody CreateAccountRequest request) {
        CreateAccountCommand command = CreateAccountCommand.builder()
                .userId(request.getUserId())
                .accountType(request.getAccountType())
                .currency(request.getCurrency())
                .dailyTransactionLimit(request.getDailyTransactionLimit())
                .build();
        return new ResponseEntity<>(accountMapper.toResponse(accountServicePort.createAccount(command)), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> getAccount(@PathVariable UUID id) {
        return ResponseEntity.ok(accountMapper.toResponse(accountServicePort.getAccountById(id)));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<AccountResponse>> getAccountsByUser(@PathVariable UUID userId) {
        return ResponseEntity.ok(accountServicePort.getAccountsByUserId(userId).stream()
                .map(accountMapper::toResponse)
                .collect(Collectors.toList()));
    }

    @GetMapping("/number/{accountNumber}")
    public ResponseEntity<AccountResponse> getAccountByNumber(@PathVariable String accountNumber) {
        return ResponseEntity.ok(accountMapper.toResponse(accountServicePort.getAccountByNumber(accountNumber)));
    }

    @PutMapping("/{id}/balance")
    public ResponseEntity<AccountResponse> updateBalance(@PathVariable UUID id, @Valid @RequestBody UpdateBalanceRequest request) {
        UpdateBalanceCommand command = UpdateBalanceCommand.builder()
                .accountId(id)
                .amount(request.getAmount())
                .operationType(request.getOperationType())
                .referenceId(request.getReferenceId())
                .referenceType(request.getReferenceType())
                .build();
        return ResponseEntity.ok(accountMapper.toResponse(accountServicePort.updateBalance(command)));
    }

    @PatchMapping("/{id}/freeze")
    public ResponseEntity<Void> freezeAccount(@PathVariable UUID id) {
        accountServicePort.freezeAccount(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/close")
    public ResponseEntity<Void> closeAccount(@PathVariable UUID id) {
        accountServicePort.closeAccount(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/balance-history")
    public ResponseEntity<Page<BalanceHistoryResponse>> getBalanceHistory(@PathVariable UUID id, Pageable pageable) {
        return ResponseEntity.ok(accountServicePort.getBalanceHistory(id, pageable)
                .map(accountMapper::toBalanceHistoryResponse));
    }
}
