package com.bank.transferservice.dto;

/**
 * Mirrors ledger-service's request shape.
 *
 * @param accountId the account the entry is posted against
 * @param amount    the amount of money involved
 */
public record LedgerEntryRequest(String accountId, double amount) {
}
