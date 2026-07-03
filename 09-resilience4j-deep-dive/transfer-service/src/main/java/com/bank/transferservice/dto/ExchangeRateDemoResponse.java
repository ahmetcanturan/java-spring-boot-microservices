package com.bank.transferservice.dto;

/**
 * The response returned by POST /api/transfer/exchange-rate-demo.
 *
 * @param from         currency we converted from
 * @param to           currency we converted to
 * @param rate         the rate that was used (real, or fallback default)
 * @param usedFallback true if this came from the @Retry/@CircuitBreaker
 *                     fallback method instead of a real answer from
 *                     exchange-rate-service - this is the flag the
 *                     learner should watch to know resilience kicked in
 * @param message      a short human-readable explanation of what happened
 */
public record ExchangeRateDemoResponse(String from, String to, double rate, boolean usedFallback, String message) {
}
