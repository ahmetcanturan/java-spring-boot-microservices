package com.bank.transferservice.dto;

import java.util.List;

/**
 * The response returned by GET /api/transfer/statement-demo/{accountId}.
 *
 * @param accountId    the account requested
 * @param transactions the transaction list, or an empty list if the
 *                      Rate Limiter fallback was used
 * @param usedFallback true if this came from the @RateLimiter fallback
 *                      method (meaning too many calls to statement-service
 *                      already happened in the current time window)
 *                      instead of a real answer from statement-service
 * @param message      a short human-readable explanation of what happened
 */
public record StatementDemoResponse(String accountId, List<TransactionEntry> transactions, boolean usedFallback, String message) {
}
