package com.fintech.account.adapter.inbound.rest.dto;

import com.fintech.account.domain.model.OperationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class UpdateBalanceRequest {
    @NotNull
    @Positive
    private BigDecimal amount;
    @NotNull
    private OperationType operationType;
    @NotBlank
    private String referenceId;
    private String referenceType;
}
