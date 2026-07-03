package com.bank.statementservice.dto;

import java.util.List;

/**
 * The response returned by GET /api/statements/{accountId}.
 *
 * @param accountId    the account the statement belongs to
 * @param transactions a fake, fixed list of recent transactions
 */
public record StatementResponse(String accountId, List<TransactionEntry> transactions) {
}
