package com.bank.paymentservice.dto;

/**
 * The request body a client sends to POST /api/payments.
 *
 * Example:
 * {
 *   "fromAccountId": "ACC-1001",
 *   "toAccountId":   "ACC-2002",
 *   "amount":        250.00
 * }
 */
public record PaymentRequest(
        String fromAccountId,
        String toAccountId,
        double amount
) {
}
