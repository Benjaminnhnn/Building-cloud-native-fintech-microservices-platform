package com.fintech.payment.adapter.in.web.dto;

import com.fintech.payment.domain.model.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Data
public class ProcessPaymentRequest {
    @NotNull
    private UUID transactionId;
    @NotNull
    @Positive
    private BigDecimal amount;
    private String currency;
    @NotNull
    private PaymentMethod paymentMethod;
    private String provider;
    private Map<String, Object> metadata;
}
