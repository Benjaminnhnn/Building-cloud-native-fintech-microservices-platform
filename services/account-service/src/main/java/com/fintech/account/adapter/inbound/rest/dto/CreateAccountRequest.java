package com.fintech.account.adapter.inbound.rest.dto;

import com.fintech.account.domain.model.AccountType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class CreateAccountRequest {
    @NotNull
    private UUID userId;
    @NotNull
    private AccountType accountType;
    private String currency = "VND";
    private BigDecimal dailyTransactionLimit;
}
