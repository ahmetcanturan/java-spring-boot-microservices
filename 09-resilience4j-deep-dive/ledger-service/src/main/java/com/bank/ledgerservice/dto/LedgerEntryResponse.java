package com.bank.ledgerservice.dto;

/**
 * The response returned by POST /api/ledger/entries once the (slow)
 * ledger posting has finished.
 *
 * @param entryId   a made-up id for the posted entry
 * @param accountId the account the entry was posted against
 * @param amount    the amount that was posted
 * @param status    always "POSTED" here - ledger-service never fails in
 *                  this demo, it is only ever slow
 */
public record LedgerEntryResponse(String entryId, String accountId, double amount, String status) {
}
