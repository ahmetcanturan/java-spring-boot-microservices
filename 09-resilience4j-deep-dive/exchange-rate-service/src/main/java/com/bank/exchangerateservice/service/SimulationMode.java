package com.bank.exchangerateservice.service;

/**
 * The three "personalities" exchange-rate-service can be switched into,
 * on purpose, by calling GET /api/exchange-rate/simulate?mode=...
 *
 *   OK   - normal, fast, healthy response.
 *   SLOW - sleeps for 4 seconds before answering.
 *   FAIL - immediately throws an HTTP 500 error.
 */
public enum SimulationMode {
    OK,
    SLOW,
    FAIL
}
