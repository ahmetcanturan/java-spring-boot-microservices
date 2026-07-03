package com.bank.transferservice.dto;

/**
 * Mirrors one line item from statement-service's response.
 *
 * @param transactionId a made-up id for this transaction
 * @param description   a short made-up description
 * @param amount        positive for money in, negative for money out
 */
public record TransactionEntry(String transactionId, String description, double amount) {
}
