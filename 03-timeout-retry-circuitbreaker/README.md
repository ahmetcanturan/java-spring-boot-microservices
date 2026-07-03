# Module 3: Timeout, Retry & Circuit Breaker

## Why this module exists

In **Module 1 (RestClient)** and **Module 2 (OpenFeign)** you learned how one
service can call another over HTTP. But those calls were "naive" - they
quietly assumed the other service is always fast and always healthy.

In the real world, that is never true. Networks are slow sometimes. Other
services crash, get overloaded, or have bugs. If you do not protect your
service-to-service calls, ONE slow or broken downstream service can make
YOUR service slow or broken too - and that failure can spread across your
whole system.

This module teaches the three most fundamental resilience patterns, one at
a time, using a library called **Resilience4j**:

1. **Timeout** - don't wait forever for a reply.
2. **Retry** - try again a couple of times before giving up.
3. **Circuit Breaker** - stop calling a service that is clearly down.

## The banking scenario

- **payment-service** (port `8085`) receives a payment request and, before
  approving it, calls **fraud-check-service** to ask "does this payment
  look suspicious?".
- **fraud-check-service** (port `8086`) is the "downstream" service. In real
  life, a fraud-detection system might call machine learning models,
  external data providers, etc - it can genuinely be slow or unreliable.
  For this lesson, you can remote-control exactly how it behaves using a
  `simulate` endpoint, so you can watch each resilience pattern react.

```
 [ you / curl ]
       |
       v
 payment-service (8085)  ---calls (Feign)--->  fraud-check-service (8086)
       |                                             ^
       | protected by:                               |
       |  - @TimeLimiter (timeout)                    | you control its
       |  - @Retry                                    | behavior with:
       |  - @CircuitBreaker                           | GET /api/fraud-check/simulate?mode=OK|SLOW|FAIL
       v
 PaymentResponse { paymentId, status, fraudCheckResult }
```

---

## The three concepts, explained simply

### 1) Timeout - "Don't wait forever for a reply"

Every network call should have a maximum time you are willing to wait. If
`fraud-check-service` hangs (see its `SLOW` mode below, which sleeps 5
seconds), `payment-service` should NOT sit there waiting indefinitely -
that would make the payment API itself feel frozen, and could eventually
tie up all of `payment-service`'s threads if it happened for every
request.

In this module, `@TimeLimiter` gives up and raises a `TimeoutException`
after **2 seconds** (configured in `payment-service`'s `application.yml`)
instead of waiting forever.

### 2) Retry - "Try again a couple of times before giving up"

Some failures are just temporary "hiccups" - a dropped network packet, a
brief spike in load, one unlucky request. If we automatically retry a
couple of times (with a short pause in between - called "backoff"), the
next attempt often succeeds, and the caller never even notices there was
a problem.

In this module, `@Retry` re-attempts the fraud check up to **3 total
attempts** (1 original + 2 retries), waiting **500ms** between attempts.

### 3) Circuit Breaker - "Stop calling a service that is clearly down"

Named after electrical circuit breakers: when there is a dangerous power
surge, the breaker "trips" and cuts the circuit to prevent damage. The
same idea applies to service calls: if `fraud-check-service` fails over
and over, retrying every single request is pointless AND harmful - it
wastes time and piles even more load onto a service that is already
struggling.

The circuit breaker watches recent call results and has **three states**:

- **CLOSED** - normal operation. Calls go through as usual.
- **OPEN** - too many recent failures. STOP calling `fraud-check-service`
  completely for a while, and fail immediately (fall back) instead. This
  is called "failing fast".
- **HALF_OPEN** - after a "wait duration in open state" passes, the
  breaker cautiously lets a few test calls through to check if the
  downstream service has recovered. If those succeed, it goes back to
  CLOSED. If they still fail, it goes back to OPEN and waits again.

In this module, the breaker looks at the last **10** calls, needs at
least **5** recorded calls before it will act, opens if **50%** or more
failed, stays OPEN for **10 seconds**, then allows **3** test calls
through while HALF_OPEN.

### Why the order matters (conceptually)

- **Timeout** protects a SINGLE call from hanging too long.
- **Retry** re-attempts a call that failed (maybe it timed out, maybe the
  server briefly errored).
- **Circuit breaker** looks at the bigger picture across MANY calls over
  time, and stops us from even trying once it's clear the downstream
  service is unhealthy - so we don't keep retrying (and timing out)
  against a service that is obviously down.

Resilience4j wraps these around `FraudCheckGateway.checkForFraudAsync(...)`
in this order (outermost to innermost): **Retry -> CircuitBreaker ->
TimeLimiter -> the real Feign call**. See the comments in
`FraudCheckGateway.java` for full detail, including an important gotcha
about where the fallback method must be attached.

### The fallback: never leave the customer with a raw error

If the timeout trips, retries are exhausted, or the circuit is OPEN,
Resilience4j calls `fraudCheckFallback(...)` INSTEAD OF throwing an
exception back to the caller. Our fallback returns a safe default:
`MANUAL_REVIEW_REQUIRED` - meaning "we could not reliably check this
payment for fraud, so let's hold it for a human to review", rather than
either hanging forever or silently approving a payment we couldn't
actually check.

---

## Project layout

```
03-timeout-retry-circuitbreaker/
├── pom.xml                     (parent pom for this module, packaging=pom)
├── payment-service/             (port 8085 - calls fraud-check-service)
│   └── src/main/java/com/bank/paymentservice/
│       ├── PaymentServiceApplication.java
│       ├── client/FraudCheckClient.java        (Feign client)
│       ├── controller/PaymentController.java
│       ├── dto/...
│       └── service/
│           ├── FraudCheckGateway.java   <- @TimeLimiter/@Retry/@CircuitBreaker live here
│           └── PaymentService.java      <- orchestrates the payment
└── fraud-check-service/         (port 8086 - the "flaky" downstream service)
    └── src/main/java/com/bank/fraudcheckservice/
        ├── FraudCheckServiceApplication.java
        ├── controller/
        │   ├── FraudCheckController.java            (POST /api/fraud-check)
        │   └── FraudCheckSimulationController.java  (GET /api/fraud-check/simulate)
        └── service/FraudCheckModeHolder.java
```

---

## Hands-on exercise

You will need **two terminal windows** (one per service) plus a third one
for `curl` commands - or run each service in the background as shown
below.

### Step 0: Build and start both services

From the repo root:

```bash
mvn -q -f 03-timeout-retry-circuitbreaker/pom.xml clean package -DskipTests
```

Then start both services (in separate terminals, or in the background as
shown here):

```bash
# Terminal 1 (or background job 1)
java -jar 03-timeout-retry-circuitbreaker/fraud-check-service/target/fraud-check-service.jar

# Terminal 2 (or background job 2)
java -jar 03-timeout-retry-circuitbreaker/payment-service/target/payment-service.jar
```

Wait until both print `Started ...Application in ... seconds`.

### Step 1: Normal payment - see APPROVED

`fraud-check-service` starts in `OK` mode by default, so this call should
be fast and clean:

```bash
curl -s http://localhost:8085/api/payments \
  -X POST -H 'Content-Type: application/json' \
  -d '{"fromAccountId":"ACC-1001","toAccountId":"ACC-2002","amount":250}'
```

Expected response (fast, a few tens of milliseconds):

```json
{"paymentId":"PAY-XXXXXXXX","status":"APPROVED","fraudCheckResult":"No fraud indicators found"}
```

Try a large amount to see a REJECTED result (our fraud rule flags
anything over 10,000):

```bash
curl -s http://localhost:8085/api/payments \
  -X POST -H 'Content-Type: application/json' \
  -d '{"fromAccountId":"ACC-1001","toAccountId":"ACC-2002","amount":50000}'
```

```json
{"paymentId":"PAY-XXXXXXXX","status":"REJECTED","fraudCheckResult":"Amount exceeds normal transfer limit"}
```

### Step 2: Simulate SLOW mode - watch the TIMEOUT trigger

Tell `fraud-check-service` to sleep 5 seconds before answering every
fraud check:

```bash
curl -s "http://localhost:8086/api/fraud-check/simulate?mode=SLOW"
```

Now call a payment again, and time it:

```bash
time curl -s http://localhost:8085/api/payments \
  -X POST -H 'Content-Type: application/json' \
  -d '{"fromAccountId":"ACC-1001","toAccountId":"ACC-2002","amount":250}'
```

What you should see: the call does **not** take 5 seconds. Because
`@Retry` re-attempts up to 3 times and each attempt is timed out at 2
seconds by `@TimeLimiter`, the whole call takes roughly **~7 seconds**
(2s timeout x 3 attempts, plus a little backoff) and then falls back:

```json
{"paymentId":"PAY-XXXXXXXX","status":"MANUAL_REVIEW_REQUIRED","fraudCheckResult":"Could not reach fraud-check-service (TimeoutException) - routed to manual review"}
```

Look at `payment-service`'s console output - you will see log lines like:

```
Calling fraud-check-service for ACC-1001 -> ACC-2002 amount=250.0
... TimeLimiter 'fraudCheck' recorded a timeout exception.
Fraud check FAILED/TIMED OUT/CIRCUIT OPEN ... Falling back. Reason: java.util.concurrent.TimeoutException...
```

repeated up to 3 times (once per retry attempt), before the final
`MANUAL_REVIEW_REQUIRED` response.

### Step 3: Simulate FAIL mode - watch RETRY, then the CIRCUIT BREAKER open

Switch `fraud-check-service` into `FAIL` mode - it will now throw an
HTTP 500 immediately on every fraud check:

```bash
curl -s "http://localhost:8086/api/fraud-check/simulate?mode=FAIL"
```

Check the circuit breaker's current state (should be `CLOSED`):

```bash
curl -s http://localhost:8085/actuator/circuitbreakers
```

Now call payments **repeatedly** (do this 5-10 times) and watch what
happens:

```bash
for i in $(seq 1 8); do
  echo "--- call $i ---"
  curl -s http://localhost:8085/api/payments \
    -X POST -H 'Content-Type: application/json' \
    -d '{"fromAccountId":"ACC-1001","toAccountId":"ACC-2002","amount":250}'
  echo
done
```

Every call returns `MANUAL_REVIEW_REQUIRED`, but watch the
`fraudCheckResult` message and the `payment-service` console logs
closely:

- On the **first call**, you will see `payment-service` actually retrying
  (3 attempts, ~1 second total) before falling back - the reason will
  mention `InternalServerError`. Each of those 3 attempts is recorded by
  the circuit breaker.
- Because our circuit breaker needs at least **5** recorded calls before
  it can act (`minimum-number-of-calls: 5`), and each payment call here
  produces 3 recorded attempts, the breaker usually **trips OPEN after
  just the 2nd payment call** (3 + 3 = 6 recorded calls, 100% failed,
  well past the 50% threshold). From that point on, calls fail
  **instantly** (no retries, no waiting) with a reason mentioning
  `CallNotPermittedException` - that is the circuit breaker failing fast
  instead of even trying to call the clearly-broken service. Keep calling
  a few more times to see this repeat consistently.

Check the circuit breaker's state again - it should now say `OPEN`:

```bash
curl -s http://localhost:8085/actuator/circuitbreakers
```

```json
{"circuitBreakers":{"fraudCheck":{"state":"OPEN", "failureRate":"100.0%", ...}}}
```

You can also check the retry metrics:

```bash
curl -s http://localhost:8085/actuator/retries
```

### Step 4: Simulate OK mode again - watch recovery (OPEN -> HALF_OPEN -> CLOSED)

Switch `fraud-check-service` back to healthy behavior:

```bash
curl -s "http://localhost:8086/api/fraud-check/simulate?mode=OK"
```

The circuit breaker will stay OPEN for its configured
`wait-duration-in-open-state` (**10 seconds**) before it automatically
tries again. Wait a little, then check the state:

```bash
sleep 11
curl -s http://localhost:8085/actuator/circuitbreakers
```

You should now see `"state":"HALF_OPEN"` - the breaker is cautiously
willing to let a few test calls through again.

Send a few payments to supply those "test calls" (the breaker allows 3
while HALF_OPEN):

```bash
curl -s http://localhost:8085/api/payments -X POST -H 'Content-Type: application/json' -d '{"fromAccountId":"ACC-1001","toAccountId":"ACC-2002","amount":250}'
curl -s http://localhost:8085/api/payments -X POST -H 'Content-Type: application/json' -d '{"fromAccountId":"ACC-1001","toAccountId":"ACC-2002","amount":250}'
curl -s http://localhost:8085/api/payments -X POST -H 'Content-Type: application/json' -d '{"fromAccountId":"ACC-1001","toAccountId":"ACC-2002","amount":250}'
```

Each one should now come back `APPROVED` again. Check the circuit
breaker one more time:

```bash
curl -s http://localhost:8085/actuator/circuitbreakers
```

```json
{"circuitBreakers":{"fraudCheck":{"state":"CLOSED", ...}}}
```

Because those test calls succeeded, the breaker closed again - full
circle: **CLOSED -> OPEN -> HALF_OPEN -> CLOSED**.

---

## Other useful endpoints while experimenting

```bash
# Overall health, including the circuit breaker's health indicator
curl -s http://localhost:8085/actuator/health

# List of registered circuit breakers and their live state/metrics
curl -s http://localhost:8085/actuator/circuitbreakers

# A stream of recent circuit breaker events (state transitions, etc)
curl -s http://localhost:8085/actuator/circuitbreakerevents

# List of registered retries
curl -s http://localhost:8085/actuator/retries

# Manually flip fraud-check-service's behavior at any time
curl -s "http://localhost:8086/api/fraud-check/simulate?mode=OK"
curl -s "http://localhost:8086/api/fraud-check/simulate?mode=SLOW"
curl -s "http://localhost:8086/api/fraud-check/simulate?mode=FAIL"
```

---

## Key takeaways

- A call to another service should **never** be allowed to wait forever -
  always set a **timeout**.
- Not every failure means "give up" - a **retry** with a short backoff
  handles temporary hiccups gracefully, without the caller ever knowing
  there was a problem.
- But retrying is not free, and it is actively harmful against a service
  that is truly down - that's what the **circuit breaker** is for: it
  learns "this dependency is unhealthy" and stops wasting time on it,
  failing fast instead, until the dependency proves it has recovered.
- A good **fallback** means your own service stays healthy and gives
  useful, honest answers (like "needs manual review") even when a
  downstream dependency is having a bad day - instead of crashing or
  hanging for your end users.
- This was an **introduction**. Module 9 (`09-resilience4j-deep-dive`)
  goes further into Resilience4j, adding **Bulkhead** (limiting
  concurrent calls) and **Rate Limiter** (limiting calls per second) on
  top of what you learned here.
