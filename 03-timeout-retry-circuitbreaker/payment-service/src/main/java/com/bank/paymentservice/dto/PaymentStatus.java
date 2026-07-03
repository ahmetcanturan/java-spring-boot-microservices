package com.bank.paymentservice.dto;

/**
 * The final outcome of a payment request.
 *
 *   APPROVED               - fraud check came back clean, payment goes through.
 *   REJECTED               - fraud check flagged this payment as suspicious.
 *   MANUAL_REVIEW_REQUIRED - we could NOT get a reliable answer from
 *                             fraud-check-service (it was too slow, or
 *                             failing repeatedly). Rather than guessing,
 *                             or making the customer wait forever, we
 *                             play it safe: hold the payment for a human
 *                             to review later. This is the value our
 *                             fallback method returns whenever timeout,
 *                             retry and circuit breaker all end up
 *                             failing to get a real fraud check result.
 *   FAILED                 - something else entirely unexpected went
 *                             wrong (not related to fraud-check-service).
 */
public enum PaymentStatus {
    APPROVED,
    REJECTED,
    MANUAL_REVIEW_REQUIRED,
    FAILED
}
