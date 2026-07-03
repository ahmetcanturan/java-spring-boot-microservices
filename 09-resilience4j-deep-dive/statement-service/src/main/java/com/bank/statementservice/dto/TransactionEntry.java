package com.bank.statementservice.dto;

/**
 * One line item in a fake account statement.
 *
 * @param transactionId a made-up id for this transaction
 * @param description    a short made-up description, e.g. "Grocery store"
 * @param amount         positive for money in, negative for money out
 */
public record TransactionEntry(String transactionId, String description, double amount) {
}
