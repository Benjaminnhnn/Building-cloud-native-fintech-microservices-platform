package com.fintech.payment.adapter.in.web;

import com.fintech.payment.adapter.in.web.dto.PaymentResponse;
import com.fintech.payment.adapter.in.web.dto.ProcessPaymentRequest;
import com.fintech.payment.adapter.in.web.dto.RefundRequest;
import com.fintech.payment.adapter.in.web.mapper.PaymentMapper;
import com.fintech.payment.domain.port.in.PaymentServicePort;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentServicePort paymentService;
    private final PaymentMapper paymentMapper;

    @PostMapping
    public ResponseEntity<PaymentResponse> processPayment(@Valid @RequestBody ProcessPaymentRequest request) {
        var command = paymentMapper.toCommand(request);
        var payment = paymentService.processPayment(command);
        return ResponseEntity.ok(paymentMapper.toResponse(payment));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> getPayment(@PathVariable UUID id) {
        return ResponseEntity.ok(paymentMapper.toResponse(paymentService.getById(id)));
    }

    @GetMapping("/transaction/{transactionId}")
    public ResponseEntity<PaymentResponse> getByTransactionId(@PathVariable UUID transactionId) {
        return ResponseEntity.ok(paymentMapper.toResponse(paymentService.getByTransactionId(transactionId)));
    }

    @GetMapping
    public ResponseEntity<Page<PaymentResponse>> listPayments(Pageable pageable) {
        return ResponseEntity.ok(paymentService.listPayments(pageable).map(paymentMapper::toResponse));
    }

    @PostMapping("/{id}/refund")
    public ResponseEntity<PaymentResponse> refundPayment(@PathVariable UUID id, @RequestBody(required = false) RefundRequest request) {
        var payment = paymentService.refundPayment(id, request != null ? request.getReason() : null);
        return ResponseEntity.ok(paymentMapper.toResponse(payment));
    }
}
