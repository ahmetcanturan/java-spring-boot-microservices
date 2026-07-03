package com.bank.fraudcheckservice.dto;

/**
 * The response we send back to payment-service after checking a payment
 * for fraud.
 *
 * - suspicious: true/false - is this payment flagged as risky?
 * - reason: a short, human readable explanation.
 * - riskScore: a made-up number between 0 (totally safe) and 100
 *              (definitely fraud), just so this feels like a real
 *              fraud-detection result.
 */
public record FraudCheckResponse(
        boolean suspicious,
        String reason,
        int riskScore
) {
}
