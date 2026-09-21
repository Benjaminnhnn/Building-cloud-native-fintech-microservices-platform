package com.fintech.transaction.port.in;

import com.fintech.transaction.domain.model.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.UUID;

public interface TransactionServicePort {
    Transaction createTransaction(CreateTransactionCommand command);
    Transaction getById(UUID id);
    Transaction getByReferenceId(String referenceId);
    Page<Transaction> listByAccountId(UUID accountId, Pageable pageable);
    Page<Transaction> listAll(Pageable pageable);
    void processTransaction(UUID id);
    Transaction reverseTransaction(UUID id);
}
