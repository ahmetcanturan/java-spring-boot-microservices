package com.bank.paymentservice.dto;

/**
 * The response payment-service sends back after processing a payment.
 *
 *  - paymentId:        a made-up ID for this payment attempt (in-memory
 *                       only, no database in this module).
 *  - status:           APPROVED / REJECTED / MANUAL_REVIEW_REQUIRED / FAILED
 *                       (see PaymentStatus for what each one means).
 *  - fraudCheckResult:  a short, human readable message describing what
 *                       the fraud check found (or why we could not get
 *                       an answer from fraud-check-service at all).
 */
public record PaymentResponse(
        String paymentId,
        PaymentStatus status,
        String fraudCheckResult
) {
}
