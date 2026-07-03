package com.bank.transferservice.dto;

import java.util.List;

/**
 * Mirrors statement-service's response shape.
 *
 * @param accountId    the account the statement belongs to
 * @param transactions the list of recent transactions
 */
public record StatementResponse(String accountId, List<TransactionEntry> transactions) {
}
