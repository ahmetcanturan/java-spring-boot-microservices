package com.bank.fraudcheckservice.dto;

/**
 * The request body that payment-service sends us when it wants to know
 * "does this payment look suspicious?".
 *
 * Using a Java "record" here - it is a quick way to make a simple,
 * immutable data holder class (fields + constructor + getters, all
 * generated for us by the compiler).
 */
public record FraudCheckRequest(
        String fromAccountId,
        String toAccountId,
        double amount
) {
}
