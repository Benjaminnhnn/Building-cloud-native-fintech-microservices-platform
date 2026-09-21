package com.fintech.payment.adapter.out.gateway;

import com.fintech.payment.domain.port.out.PaymentGatewayPort;
import com.fintech.payment.domain.port.out.PaymentGatewayResponse;
import com.fintech.payment.domain.port.out.PaymentRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Component
public class MockPaymentGatewayAdapter implements PaymentGatewayPort {

    @Override
    public PaymentGatewayResponse processPayment(PaymentRequest request) {
        log.info("Mocking payment process for transaction: {}", request.getTransactionId());
        boolean success = Math.random() > 0.1; // 90% success rate
        return PaymentGatewayResponse.builder()
                .success(success)
                .providerReference("MOCK-" + UUID.randomUUID())
                .message(success ? "Success" : "Insufficient funds or gateway error")
                .responseCode(success ? "00" : "99")
                .build();
    }

    @Override
    public PaymentGatewayResponse refundPayment(String providerReference, BigDecimal amount) {
        log.info("Mocking refund for provider ref: {}", providerReference);
        return PaymentGatewayResponse.builder()
                .success(true)
                .providerReference(providerReference + "-REF")
                .message("Refund successful")
                .responseCode("00")
                .build();
    }

    @Override
    public PaymentGatewayResponse checkStatus(String providerReference) {
        return PaymentGatewayResponse.builder()
                .success(true)
                .providerReference(providerReference)
                .message("Completed")
                .responseCode("00")
                .build();
    }
}
