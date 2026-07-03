package com.bank.fraudcheckservice.service;

/**
 * The three "misbehavior modes" that fraud-check-service can be switched
 * into, on purpose, so we can practice watching resilience patterns
 * react to a badly-behaving downstream service.
 *
 *   OK   - normal, fast, healthy response (this is the default).
 *   SLOW - sleep for a few seconds before answering. This is used to
 *          demonstrate a TIMEOUT: payment-service should give up waiting
 *          instead of hanging forever.
 *   FAIL - immediately throw an HTTP 500 error. This is used to
 *          demonstrate RETRY (payment-service tries a couple more times)
 *          and then CIRCUIT BREAKER (after enough failures in a row,
 *          payment-service stops calling us at all for a while).
 */
public enum FraudCheckMode {
    OK,
    SLOW,
    FAIL
}
