package com.bank.transferservice.dto;

/**
 * The response returned by POST /api/transfer/ledger-demo.
 *
 * @param entryId       the posted entry id, or null if the Bulkhead
 *                      fallback was used instead
 * @param accountId     the account the entry was for
 * @param amount        the amount involved
 * @param usedFallback  true if this came from the @Bulkhead fallback
 *                      method (meaning the bulkhead was FULL - too many
 *                      concurrent calls to ledger-service already in
 *                      flight) instead of a real ledger posting
 * @param message       a short human-readable explanation of what happened
 */
public record LedgerDemoResponse(String entryId, String accountId, double amount, boolean usedFallback, String message) {
}
