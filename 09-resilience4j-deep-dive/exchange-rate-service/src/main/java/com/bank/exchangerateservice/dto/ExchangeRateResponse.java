package com.bank.exchangerateservice.dto;

/**
 * The response returned by GET /api/exchange-rate.
 *
 * @param from       the currency we are converting FROM, e.g. "USD"
 * @param to         the currency we are converting TO, e.g. "EUR"
 * @param rate       how many units of "to" you get for 1 unit of "from"
 * @param source     tells the caller where this rate came from
 *                   ("exchange-rate-service" for a real live answer)
 */
public record ExchangeRateResponse(String from, String to, double rate, String source) {
}
