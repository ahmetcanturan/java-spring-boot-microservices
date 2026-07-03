package com.bank.ledgerservice.dto;

/**
 * The request body for POST /api/ledger/entries.
 *
 * @param accountId the account the entry is posted against
 * @param amount    the amount of money involved (positive number)
 */
public record LedgerEntryRequest(String accountId, double amount) {
}
