package com.fintech.payment.domain.port.in;

import com.fintech.payment.domain.model.PaymentMethod;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data @Builder
public class ProcessPaymentCommand {
    private UUID transactionId;
    private BigDecimal amount;
    private String currency;
    private PaymentMethod paymentMethod;
    private String provider;
    private String metadata;
}
