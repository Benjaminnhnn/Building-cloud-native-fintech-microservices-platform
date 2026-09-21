package com.fintech.payment.domain.port.out;

import lombok.Builder;
import lombok.Data;

@Data @Builder
public class PaymentGatewayResponse {
    private boolean success;
    private String providerReference;
    private String message;
    private String responseCode;
}
