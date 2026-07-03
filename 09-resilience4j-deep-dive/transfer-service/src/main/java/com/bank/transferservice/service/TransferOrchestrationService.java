package com.bank.transferservice.service;

import com.bank.transferservice.client.ExchangeRateClient;
import com.bank.transferservice.client.LedgerClient;
import com.bank.transferservice.client.StatementClient;
import com.bank.transferservice.dto.ExchangeRateDemoResponse;
import com.bank.transferservice.dto.ExchangeRateResponse;
import com.bank.transferservice.dto.LedgerDemoResponse;
import com.bank.transferservice.dto.LedgerEntryRequest;
import com.bank.transferservice.dto.LedgerEntryResponse;
import com.bank.transferservice.dto.StatementDemoResponse;
import com.bank.transferservice.dto.StatementResponse;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * THIS CLASS IS THE HEART OF THE WHOLE MODULE.
 *
 * Every Resilience4j annotation you will learn in this deep dive lives
 * right here, one method per pattern, each wrapping a call to a
 * DIFFERENT downstream service:
 *
 *   1. getExchangeRate()  -> @Retry + @CircuitBreaker  (exchange-rate-service)
 *   2. postLedgerEntry()  -> @Bulkhead                 (ledger-service)
 *   3. getStatement()     -> @RateLimiter               (statement-service)
 *
 * Each method also has a matching "fallback" method with the exact same
 * parameters PLUS one extra parameter of type Throwable/Exception at the
 * end. Resilience4j calls the fallback method automatically whenever the
 * original call ultimately fails (after retries are exhausted, or the
 * circuit is open, or the bulkhead is full, or the rate limit is
 * exceeded) - so your controller code never has to deal with raw
 * exceptions, and the end user always gets a sensible response instead
 * of a stack trace.
 *
 * WHY ANNOTATIONS LIVE HERE, NOT ON THE FEIGN CLIENT:
 * Keeping "how do I call this HTTP endpoint" (the Feign client
 * interfaces) separate from "how resilient should this call be" (this
 * service class) is a common and recommended pattern. It means you
 * could swap Feign for RestClient, or add a second caller of the same
 * Feign client with DIFFERENT resilience settings, without touching the
 * client interface at all.
 */
@Service
public class TransferOrchestrationService {

    private static final Logger log = LoggerFactory.getLogger(TransferOrchestrationService.class);

    private final ExchangeRateClient exchangeRateClient;
    private final LedgerClient ledgerClient;
    private final StatementClient statementClient;

    public TransferOrchestrationService(ExchangeRateClient exchangeRateClient,
                                         LedgerClient ledgerClient,
                                         StatementClient statementClient) {
        this.exchangeRateClient = exchangeRateClient;
        this.ledgerClient = ledgerClient;
        this.statementClient = statementClient;
    }

    // =====================================================================
    // PATTERN 1: RETRY + CIRCUIT BREAKER  ->  exchange-rate-service
    // =====================================================================
    //
    // Exchange rate lookups can be "flaky" - a brief network hiccup, or a
    // temporary problem in exchange-rate-service's own upstream FX feed.
    // Two patterns team up here, each doing a different job:
    //
    //  @Retry ("exchangeRate"):
    //    If the call fails, DON'T give up immediately - try again a few
    //    times first, because many failures are TRANSIENT (temporary) and
    //    the very next attempt often just works. We wait a bit BETWEEN
    //    attempts, and that wait time GROWS after each attempt
    //    (exponential backoff, configured in application.yml with
    //    enableExponentialBackoff: true) - this avoids hammering an
    //    already-struggling service with instant repeated requests, which
    //    would only make things worse.
    //
    //  @CircuitBreaker ("exchangeRate"):
    //    If failures keep happening even after retries, at some point it
    //    stops making sense to keep trying at all - every attempt just
    //    wastes time and adds more load to a service that is clearly
    //    unwell. The Circuit Breaker watches the recent success/failure
    //    history (a "sliding window"). Once too many recent calls failed
    //    (failureRateThreshold), it "OPENS" - and while open, calls fail
    //    IMMEDIATELY (calling the fallback straight away) without even
    //    trying the network call, i.e. "fail fast". After a cooldown
    //    (waitDurationInOpenState), it moves to HALF_OPEN and lets a
    //    small number of test calls through to see if the dependency has
    //    recovered - if they succeed, the circuit CLOSES again (back to
    //    normal); if they fail, it re-OPENS for another cooldown.
    //
    // ORDER MATTERS: Resilience4j applies annotations on a method
    // outside-in in the order they are declared here. @CircuitBreaker is
    // declared OUTSIDE @Retry, meaning the circuit breaker wraps the
    // retry (retries happen "inside" one circuit-breaker-guarded call).
    // This is the standard/recommended order: it means the circuit
    // breaker sees "did the whole retry loop eventually succeed or
    // fail", not each individual attempt - which is what you want, since
    // a handful of retried-but-ultimately-successful calls should NOT
    // count against the circuit breaker.
    @CircuitBreaker(name = "exchangeRate", fallbackMethod = "exchangeRateFallback")
    @Retry(name = "exchangeRate", fallbackMethod = "exchangeRateFallback")
    public ExchangeRateDemoResponse getExchangeRate(String from, String to) {
        log.info("Calling exchange-rate-service for {} -> {}", from, to);
        ExchangeRateResponse response = exchangeRateClient.getExchangeRate(from, to);
        return new ExchangeRateDemoResponse(response.from(), response.to(), response.rate(), false,
                "Live rate fetched from exchange-rate-service");
    }

    /**
     * FALLBACK for getExchangeRate().
     *
     * Resilience4j calls this automatically when:
     *  - @Retry ran out of attempts, AND/OR
     *  - @CircuitBreaker's circuit is currently OPEN (failing fast)
     *
     * Notice the method signature: same parameters as getExchangeRate(),
     * plus one extra parameter for the exception that caused the
     * failure (or CallNotPermittedException if the circuit was open).
     * We return a safe, clearly-labeled DEFAULT exchange rate (1.0 =
     * "no conversion applied") instead of letting the customer's
     * transfer crash outright - usedFallback=true is the flag to watch
     * in the JSON response.
     */
    public ExchangeRateDemoResponse exchangeRateFallback(String from, String to, Throwable throwable) {
        log.warn("Exchange rate fallback triggered for {} -> {}: {}", from, to, throwable.toString());
        return new ExchangeRateDemoResponse(from, to, 1.0, true,
                "Used fallback default rate (1.0) because exchange-rate-service is unavailable. Cause: "
                        + throwable.getClass().getSimpleName());
    }

    // =====================================================================
    // PATTERN 2: BULKHEAD  ->  ledger-service
    // =====================================================================
    //
    // Posting a ledger entry is a genuinely SLOW operation (2 seconds,
    // always - see LedgerController). It is not "broken" and retrying it
    // would not make it faster - it would just add more load. The real
    // danger is CONCURRENCY: if many transfer requests arrive at once,
    // each one calling ledger-service, they could each tie up one of
    // transfer-service's threads for a full 2 seconds. Enough of that
    // happening simultaneously could exhaust transfer-service's ENTIRE
    // thread pool, meaning even completely unrelated requests (like
    // simple health checks) would start failing too - one slow
    // dependency taking down your whole service.
    //
    // @Bulkhead ("ledger") is like a ship's watertight bulkheads/compartments:
    // if one compartment floods (ledger-service gets slow/overloaded),
    // the flooding is contained to that one compartment and the rest of
    // the ship (the rest of transfer-service's capacity) stays afloat.
    // Concretely: type = SEMAPHORE means "use a permit counter" - only
    // maxConcurrentCalls (2, see application.yml) callers are allowed to
    // be INSIDE this method AT THE SAME TIME. A 3rd concurrent caller
    // will wait up to maxWaitDuration for a permit to free up; if none
    // frees up in time, it is rejected and the fallback runs immediately.
    @Bulkhead(name = "ledger", type = Bulkhead.Type.SEMAPHORE, fallbackMethod = "ledgerFallback")
    public LedgerDemoResponse postLedgerEntry(String accountId, double amount) {
        log.info("Calling ledger-service to post entry for account {} amount {}", accountId, amount);
        LedgerEntryResponse response = ledgerClient.postEntry(new LedgerEntryRequest(accountId, amount));
        return new LedgerDemoResponse(response.entryId(), response.accountId(), response.amount(), false,
                "Ledger entry posted successfully");
    }

    /**
     * FALLBACK for postLedgerEntry().
     *
     * Resilience4j calls this automatically when the bulkhead is FULL:
     * maxConcurrentCalls callers are already inside postLedgerEntry(),
     * and this new caller either didn't want to wait or waited
     * maxWaitDuration without a permit freeing up.
     *
     * We return a friendly "system busy, please try again" response
     * instead of making the customer wait indefinitely - this keeps
     * transfer-service responsive even when ledger-service is
     * momentarily saturated.
     */
    public LedgerDemoResponse ledgerFallback(String accountId, double amount, Throwable throwable) {
        log.warn("Ledger fallback triggered for account {} amount {}: {}", accountId, amount, throwable.toString());
        return new LedgerDemoResponse(null, accountId, amount, true,
                "System busy - too many ledger postings in flight right now, please try again shortly. Cause: "
                        + throwable.getClass().getSimpleName());
    }

    // =====================================================================
    // PATTERN 3: RATE LIMITER  ->  statement-service
    // =====================================================================
    //
    // Fetching a statement is fast and reliable in this demo - so why
    // protect it at all? Imagine the REAL statement data comes from a
    // shared reporting database/data warehouse used across the whole
    // bank, which can only handle a certain number of QUERIES PER SECOND
    // no matter how quick each individual query is. That's a totally
    // different kind of risk than "slow calls" (Bulkhead) or "failing
    // calls" (Retry/Circuit Breaker) - it's about total THROUGHPUT over
    // time, regardless of how many calls happen to be concurrent right
    // now.
    //
    // @RateLimiter ("statement") caps how many calls are allowed to
    // START in each refresh window: limitForPeriod (3, see
    // application.yml) calls are allowed every limitRefreshPeriod (10
    // seconds). If a call arrives after the limit for the current window
    // is used up, it waits up to timeoutDuration for the next window to
    // start; if the window doesn't refresh in time, the call is rejected
    // and the fallback runs immediately. This protects statement-service
    // (and whatever is behind it) from ever receiving more than the
    // configured rate, no matter how much traffic transfer-service
    // itself is receiving.
    @RateLimiter(name = "statement", fallbackMethod = "statementFallback")
    public StatementDemoResponse getStatement(String accountId) {
        log.info("Calling statement-service for account {}", accountId);
        StatementResponse response = statementClient.getStatement(accountId);
        return new StatementDemoResponse(response.accountId(), response.transactions(), false,
                "Statement fetched successfully");
    }

    /**
     * FALLBACK for getStatement().
     *
     * Resilience4j calls this automatically when the rate limiter has
     * already let limitForPeriod calls through in the current window and
     * this call couldn't get a "permit" within timeoutDuration. The
     * exception passed in is typically a RequestNotPermitted.
     *
     * We return a friendly "429-style" message (Too Many Requests, in
     * spirit) with an empty transaction list, instead of piling more
     * load onto the slow reporting datastore behind statement-service.
     */
    public StatementDemoResponse statementFallback(String accountId, Throwable throwable) {
        log.warn("Statement fallback triggered for account {}: {}", accountId, throwable.toString());
        String cause = throwable instanceof RequestNotPermitted
                ? "rate limit exceeded (too many requests in this time window)"
                : throwable.getClass().getSimpleName();
        return new StatementDemoResponse(accountId, List.of(), true,
                "Too many requests right now - please slow down and try again shortly. Cause: " + cause);
    }
}
