package com.fintech.transaction.adapter.in.web;

import com.fintech.transaction.adapter.in.web.dto.CreateTransactionRequest;
import com.fintech.transaction.adapter.in.web.dto.TransactionFilterRequest;
import com.fintech.transaction.adapter.in.web.dto.TransactionResponse;
import com.fintech.transaction.adapter.in.web.mapper.TransactionMapper;
import com.fintech.transaction.port.in.CreateTransactionCommand;
import com.fintech.transaction.port.in.TransactionServicePort;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionServicePort transactionService;
    private final TransactionMapper mapper;

    @PostMapping
    public ResponseEntity<TransactionResponse> createTransaction(
            @RequestHeader("idempotency-key") String idempotencyKey,
            @Valid @RequestBody CreateTransactionRequest request) {
        
        CreateTransactionCommand command = mapper.toCommand(request);
        command.setIdempotencyKey(idempotencyKey);
        
        var transaction = transactionService.createTransaction(command);
        return ResponseEntity.ok(mapper.toResponse(transaction));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionResponse> getTransaction(@PathVariable UUID id) {
        return ResponseEntity.ok(mapper.toResponse(transactionService.getById(id)));
    }

    @GetMapping("/reference/{referenceId}")
    public ResponseEntity<TransactionResponse> getTransactionByReference(@PathVariable String referenceId) {
        return ResponseEntity.ok(mapper.toResponse(transactionService.getByReferenceId(referenceId)));
    }

    @GetMapping("/account/{accountId}")
    public ResponseEntity<Page<TransactionResponse>> listByAccount(
            @PathVariable UUID accountId, Pageable pageable) {
        return ResponseEntity.ok(transactionService.listByAccountId(accountId, pageable).map(mapper::toResponse));
    }

    @GetMapping
    public ResponseEntity<Page<TransactionResponse>> listAll(
            TransactionFilterRequest filter, Pageable pageable) {
        return ResponseEntity.ok(transactionService.listAll(pageable).map(mapper::toResponse));
    }

    @PostMapping("/{id}/reverse")
    public ResponseEntity<TransactionResponse> reverseTransaction(@PathVariable UUID id) {
        return ResponseEntity.ok(mapper.toResponse(transactionService.reverseTransaction(id)));
    }
}
