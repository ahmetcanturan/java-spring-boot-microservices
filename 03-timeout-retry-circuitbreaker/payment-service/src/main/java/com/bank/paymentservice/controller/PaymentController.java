package com.bank.paymentservice.controller;

import com.bank.paymentservice.dto.PaymentRequest;
import com.bank.paymentservice.dto.PaymentResponse;
import com.bank.paymentservice.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public REST API for submitting payments.
 *
 * This controller stays deliberately simple/"dumb" - all the resilience
 * logic (timeout, retry, circuit breaker, fallback) lives inside
 * PaymentService, not here. That is good practice: controllers should
 * focus on HTTP concerns, services on business + resilience logic.
 *
 * See the module README.md for a full hands-on exercise using this
 * endpoint together with fraud-check-service's simulate endpoint.
 */
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(@RequestBody PaymentRequest request) {
        PaymentResponse response = paymentService.processPayment(request);
        return ResponseEntity.ok(response);
    }
}
