package com.bank.transferservice.dto;

/**
 * Mirrors ledger-service's response shape.
 *
 * @param entryId   the id of the posted ledger entry
 * @param accountId the account the entry was posted against
 * @param amount    the amount that was posted
 * @param status    "POSTED" for a real answer from ledger-service
 */
public record LedgerEntryResponse(String entryId, String accountId, double amount, String status) {
}
