package com.bank.paymentservice.dto;

/**
 * The response we get back from fraud-check-service's POST
 * /api/fraud-check endpoint, when the call actually succeeds.
 */
public record FraudCheckResponse(
        boolean suspicious,
        String reason,
        int riskScore
) {
}
