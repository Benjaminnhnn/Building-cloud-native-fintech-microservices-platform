package com.fintech.payment.domain.port.out;

import java.math.BigDecimal;

public interface PaymentGatewayPort {
    PaymentGatewayResponse processPayment(PaymentRequest request);
    PaymentGatewayResponse refundPayment(String providerReference, BigDecimal amount);
    PaymentGatewayResponse checkStatus(String providerReference);
}
