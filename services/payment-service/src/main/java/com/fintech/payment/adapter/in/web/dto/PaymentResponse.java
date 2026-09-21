package com.fintech.payment.adapter.in.web.dto;

import com.fintech.payment.domain.model.PaymentMethod;
import com.fintech.payment.domain.model.PaymentStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
public class PaymentResponse {
    private UUID id;
    private UUID transactionId;
    private BigDecimal amount;
    private String currency;
    private PaymentMethod paymentMethod;
    private PaymentStatus status;
    private String providerReference;
    private String providerName;
    private String failureReason;
    private Instant processedAt;
    private String metadata;
    private Instant createdAt;
    private Instant updatedAt;
}
