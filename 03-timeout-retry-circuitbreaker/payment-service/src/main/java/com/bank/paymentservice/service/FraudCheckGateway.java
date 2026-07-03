package com.bank.paymentservice.service;

import com.bank.paymentservice.client.FraudCheckClient;
import com.bank.paymentservice.dto.FraudCheckRequest;
import com.bank.paymentservice.dto.FraudCheckResponse;
import com.bank.paymentservice.dto.PaymentRequest;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * ============================================================================
 *  THE HEART OF THIS LESSON: TIMEOUT + RETRY + CIRCUIT BREAKER
 * ============================================================================
 *
 * This class calls fraud-check-service (via Feign) and is where the three
 * resilience patterns for this module are applied. In modules 01 and 02,
 * a call like this was made "naively" - if the other service was slow or
 * broken, our service would just be slow or broken too. Here, we protect
 * the call with THREE resilience patterns, stacked together:
 *
 * 1) TIMEOUT ( @TimeLimiter )
 *    ---------------------------------------------------------------------
 *    "Don't wait forever for a reply."
 *    Every network call should have a maximum time we are willing to
 *    wait. If fraud-check-service takes too long to answer (see its SLOW
 *    mode, which sleeps 5 seconds), we do not want payment-service's
 *    thread stuck waiting indefinitely - that would make OUR api feel
 *    frozen too, and could eventually exhaust all our server's threads if
 *    it happened for every request. @TimeLimiter gives up and raises a
 *    TimeoutException after a configured duration (2 seconds here - see
 *    application.yml), instead of waiting forever.
 *
 * 2) RETRY ( @Retry )
 *    ---------------------------------------------------------------------
 *    "Try again a couple of times before giving up."
 *    Some failures are just temporary "hiccups" - a dropped packet, a
 *    momentary spike in load, one unlucky request. If we retry a couple
 *    of times (with a short pause in between, called "backoff"), the
 *    next attempt often succeeds. @Retry automatically re-invokes this
 *    method on failure, up to a configured number of attempts (see
 *    resilience4j.retry.instances.fraudCheck in application.yml).
 *
 * 3) CIRCUIT BREAKER ( @CircuitBreaker )
 *    ---------------------------------------------------------------------
 *    "Stop calling a service that is clearly down."
 *    Named after electrical circuit breakers: if there is a dangerous
 *    surge, the breaker "trips" and cuts the circuit to prevent damage.
 *    Here, if fraud-check-service fails repeatedly (see its FAIL mode),
 *    retrying every single request is pointless AND harmful - it wastes
 *    our time, and adds even more load onto a service that is already
 *    struggling. The circuit breaker tracks recent failures and has
 *    THREE states:
 *      - CLOSED    : normal operation, calls go through as usual.
 *      - OPEN       : too many recent failures -> STOP calling
 *                     fraud-check-service completely for a while, and
 *                     fail immediately (fall back) instead. This is
 *                     called "failing fast".
 *      - HALF_OPEN  : after the "wait duration in open state" passes,
 *                     the breaker cautiously allows a few test calls
 *                     through to see if the downstream service has
 *                     recovered. If those test calls succeed, the
 *                     breaker goes back to CLOSED. If they still fail,
 *                     it goes back to OPEN and waits again.
 *    You can literally watch these state changes by calling
 *    GET /actuator/circuitbreakers while running the hands-on exercise in
 *    the README.
 *
 * WHY THE ORDER MATTERS (conceptually):
 *    Timeout protects a SINGLE call from hanging too long.
 *    Retry re-attempts a call that failed (possibly because it timed out).
 *    Circuit breaker looks at the bigger picture across MANY calls over
 *    time, and stops us from even trying once it is clear the downstream
 *    service is unhealthy - so we do not keep retrying (and timing out)
 *    against a service that is obviously down.
 *    Resilience4j decides the ACTUAL wrapping order using each aspect's
 *    built-in priority (NOT the order you list the annotations in code!).
 *    By default that priority is: Retry is outermost, then CircuitBreaker,
 *    then TimeLimiter is innermost, closest to the real method body:
 *        Retry -> CircuitBreaker -> TimeLimiter -> (the actual Feign call)
 *    That means: TimeLimiter is the first to notice a single slow call
 *    and time it out; CircuitBreaker then records whether that attempt
 *    succeeded or failed and decides "should future calls even be
 *    attempted?"; Retry (outermost) decides whether to try the WHOLE
 *    CircuitBreaker+TimeLimiter-protected call again from scratch.
 *
 * FALLBACK METHOD - ONLY ON THE OUTERMOST ANNOTATION:
 *    Notice fallbackMethod is declared ONLY on @Retry below, not on
 *    @CircuitBreaker or @TimeLimiter. This is important! If an inner
 *    annotation (like @TimeLimiter) had its own fallback, it would catch
 *    the failure and quietly turn it into a "successful" result right
 *    there - before @CircuitBreaker or @Retry (which sit outside it) ever
 *    see that anything went wrong. That would silently break retry AND
 *    circuit breaker counting! By attaching the fallback only to the
 *    outermost annotation (@Retry here), a failure is allowed to
 *    propagate through the whole chain first - timing out, being counted
 *    by the circuit breaker, and being retried - and only once ALL of
 *    that is exhausted does fraudCheckFallback(...) finally run, INSTEAD
 *    of throwing the exception up to PaymentService / the end user. This
 *    means the customer always gets a clean, understandable
 *    PaymentResponse - never a raw stack trace or a hung request.
 *
 * IMPORTANT SPRING AOP GOTCHA (why this is its own class):
 *    Resilience4j's @TimeLimiter / @Retry / @CircuitBreaker annotations
 *    work by wrapping this bean in a Spring AOP proxy. That proxy only
 *    gets a chance to run when the annotated method is called FROM
 *    OUTSIDE the bean (e.g. PaymentService calling
 *    fraudCheckGateway.checkForFraudAsync(...)). If a method on this
 *    SAME class called another annotated method on itself
 *    ("self-invocation"), the call would skip the proxy entirely and
 *    none of the annotations would apply! That is why this resilient
 *    call lives in its own small class/bean (FraudCheckGateway), and
 *    PaymentService (a different bean) calls it through its injected
 *    reference.
 * ============================================================================
 */
@Component
public class FraudCheckGateway {

    private static final Logger log = LoggerFactory.getLogger(FraudCheckGateway.class);

    /**
     * A special marker value used only by fraudCheckFallback(...) to
     * signal "this is not a real fraud check result, we could not reach
     * fraud-check-service at all". A real risk score from
     * fraud-check-service is always between 0 and 100 (see its
     * FraudCheckController), so -1 can never happen naturally.
     */
    public static final int FALLBACK_RISK_SCORE = -1;

    private final FraudCheckClient fraudCheckClient;

    public FraudCheckGateway(FraudCheckClient fraudCheckClient) {
        this.fraudCheckClient = fraudCheckClient;
    }

    /**
     * Calls fraud-check-service, protected by timeout + retry + circuit
     * breaker.
     *
     * IMPORTANT: to combine @TimeLimiter with @Retry and @CircuitBreaker,
     * this method must return a CompletableFuture. @TimeLimiter runs the
     * method body on a separate thread pool and races it against a
     * clock; if the clock wins, it cancels the future and raises a
     * TimeoutException, which @Retry and @CircuitBreaker then react to
     * exactly like any other exception.
     *
     * "fraudCheck" is the shared NAME used to look up this method's
     * settings in application.yml under:
     *   resilience4j.retry.instances.fraudCheck
     *   resilience4j.circuitbreaker.instances.fraudCheck
     *   resilience4j.timelimiter.instances.fraudCheck
     *
     * Only @Retry carries fallbackMethod - see the "FALLBACK METHOD"
     * section in the class comment above for why.
     */
    @Retry(name = "fraudCheck", fallbackMethod = "fraudCheckFallback")
    @CircuitBreaker(name = "fraudCheck")
    @TimeLimiter(name = "fraudCheck")
    public CompletableFuture<FraudCheckResponse> checkForFraudAsync(PaymentRequest request) {
        return CompletableFuture.supplyAsync(() -> callFraudCheckService(request));
    }

    /**
     * The actual Feign HTTP call to fraud-check-service. This is what
     * @TimeLimiter races against the clock, and what @Retry re-attempts
     * on failure.
     */
    private FraudCheckResponse callFraudCheckService(PaymentRequest request) {
        FraudCheckRequest fraudCheckRequest = new FraudCheckRequest(
                request.fromAccountId(), request.toAccountId(), request.amount());

        log.info("Calling fraud-check-service for {} -> {} amount={}",
                request.fromAccountId(), request.toAccountId(), request.amount());

        return fraudCheckClient.checkForFraud(fraudCheckRequest);
    }

    /**
     * FALLBACK METHOD - our safety net.
     *
     * Resilience4j calls this method automatically instead of letting an
     * exception escape, whenever:
     *   - the circuit breaker is OPEN (failing fast, not even trying), OR
     *   - all retry attempts have been used up and still failed, OR
     *   - the time limiter's timeout was exceeded.
     *
     * Its signature must match the original method's parameters, PLUS one
     * extra final parameter for the exception that caused the fallback
     * (here: Throwable, so it catches everything - TimeoutException, the
     * Feign exception for a 500 error, etc), and it must return the SAME
     * type as the original method (CompletableFuture<FraudCheckResponse>).
     *
     * Instead of throwing an error back to the bank customer, we return a
     * SAFE DEFAULT: treat the payment as needing a human to manually
     * review it. This is a very common, realistic pattern in banking
     * systems - when in doubt, do not silently approve a payment we could
     * not properly fraud-check!
     */
    public CompletableFuture<FraudCheckResponse> fraudCheckFallback(PaymentRequest request, Throwable throwable) {
        log.warn("Fraud check FAILED/TIMED OUT/CIRCUIT OPEN for {} -> {} amount={}. Falling back. Reason: {}",
                request.fromAccountId(), request.toAccountId(), request.amount(),
                throwable.toString());

        FraudCheckResponse fallbackResponse = new FraudCheckResponse(
                false, // Not necessarily "suspicious" - we simply could not check.
                "Could not reach fraud-check-service (" + throwable.getClass().getSimpleName()
                        + ") - routed to manual review",
                FALLBACK_RISK_SCORE);

        return CompletableFuture.completedFuture(fallbackResponse);
    }
}
