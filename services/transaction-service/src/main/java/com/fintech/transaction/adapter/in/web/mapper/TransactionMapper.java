package com.fintech.transaction.adapter.in.web.mapper;

import com.fintech.transaction.adapter.in.web.dto.CreateTransactionRequest;
import com.fintech.transaction.adapter.in.web.dto.TransactionResponse;
import com.fintech.transaction.domain.model.Transaction;
import com.fintech.transaction.port.in.CreateTransactionCommand;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TransactionMapper {
    @Mapping(target = "idempotencyKey", ignore = true)
    CreateTransactionCommand toCommand(CreateTransactionRequest request);
    
    TransactionResponse toResponse(Transaction transaction);
}
