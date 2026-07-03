package com.bank.paymentservice.dto;

/**
 * The request body we send to fraud-check-service's POST /api/fraud-check
 * endpoint.
 *
 * This must match the shape fraud-check-service expects (see its own
 * FraudCheckRequest record) - the two services are not sharing Java
 * code, just agreeing on the same JSON shape, exactly like real
 * microservices do over HTTP.
 */
public record FraudCheckRequest(
        String fromAccountId,
        String toAccountId,
        double amount
) {
}
