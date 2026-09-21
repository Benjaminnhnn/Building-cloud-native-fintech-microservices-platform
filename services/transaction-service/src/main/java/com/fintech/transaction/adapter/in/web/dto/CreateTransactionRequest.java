package com.fintech.transaction.adapter.in.web.dto;

import com.fintech.transaction.domain.model.TransactionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import java.math.BigDecimal;
import java.util.UUID;

@Data
public class CreateTransactionRequest {
    private UUID sourceAccountId;
    private UUID destinationAccountId;

    @NotNull
    @Positive
    private BigDecimal amount;

    private String currency = "VND";

    @NotNull
    private TransactionType type;

    private String description;
}
