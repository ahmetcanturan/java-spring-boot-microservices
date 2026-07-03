package com.bank.transferservice.dto;

/**
 * Mirrors exchange-rate-service's response shape.
 *
 * In a bigger real-world project you might share a small "api-contracts"
 * library between services instead of duplicating this class, but for a
 * learning module, keeping every service fully independent (its own copy
 * of the DTOs it needs) keeps things simple and easy to follow.
 *
 * @param from   the currency we are converting FROM
 * @param to     the currency we are converting TO
 * @param rate   how many units of "to" you get for 1 unit of "from"
 * @param source where this rate came from (real service, or a fallback)
 */
public record ExchangeRateResponse(String from, String to, double rate, String source) {
}
