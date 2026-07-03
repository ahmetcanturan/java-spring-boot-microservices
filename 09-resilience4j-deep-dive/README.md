# Module 9: Resilience4j Deep Dive (Capstone)

This is the final module of the learning path, and it is a **capstone**:
it pulls together everything you learned about resilience in Module 3
(Timeout, Retry, Circuit Breaker) and goes further, teaching **all four**
of the most important Resilience4j patterns, side by side, on a busier
and more realistic set of banking service-to-service calls:

| Pattern | Protects against | Demonstrated on |
|---|---|---|
| **Retry** | Occasional, transient failures | Exchange Rate Service |
| **Circuit Breaker** | A dependency that is properly broken/unhealthy | Exchange Rate Service |
| **Bulkhead** | A dependency that is reliably *slow* (not broken) | Ledger Service |
| **Rate Limiter** | A dependency with a hard capacity limit per time window | Statement Service |

The goal is not just to "add annotations" - it's to build the intuition
for **which pattern to reach for, and why**, based on how a dependency
tends to misbehave.

---

## 1. The scenario

**Transfer Service** (port `8097`) is the orchestrator. A customer wants
to transfer money, and to do that, Transfer Service has to call **three**
different downstream services, each of which is used to demonstrate a
**different** resilience pattern:

```
                     ┌─────────────────────────┐
                     │     Transfer Service     │   (port 8097)
                     │   (all resilience code   │
                     │        lives here)       │
                     └────────────┬─────────────┘
                                  │
        ┌─────────────────────────┼─────────────────────────┐
        │                         │                         │
        ▼                         ▼                         ▼
┌───────────────────┐   ┌───────────────────┐   ┌───────────────────┐
│ Exchange Rate Svc  │   │   Ledger Service   │   │ Statement Service │
│    (port 8098)     │   │    (port 8099)     │   │   (port 8100)     │
│                    │   │                    │   │                    │
│  Currency lookup.  │   │ Posts the ledger   │   │ Fetches account    │
│  Can be made FLAKY │   │ entry. ALWAYS      │   │ history. Fast &   │
│  on purpose.       │   │ slow (2s), never   │   │ reliable, but      │
│                    │   │ fails.             │   │ backed by a        │
│  -> RETRY +        │   │                    │   │ "fragile reporting │
│     CIRCUIT BREAKER│   │  -> BULKHEAD       │   │  datastore".        │
│                    │   │                    │   │  -> RATE LIMITER   │
└───────────────────┘   └───────────────────┘   └───────────────────┘
```

Why three *different* services instead of one? Because in the real
world, different dependencies fail in different ways, and that's exactly
what determines which resilience pattern is the right tool:

- Exchange Rate Service can be **flaky** (sometimes down, sometimes just
  slow) -> that calls for **Retry** (try again, it might have just been a
  blip) backed up by a **Circuit Breaker** (but if it keeps failing, stop
  wasting time on it).
- Ledger Service is **always slow but never broken** (like a heavy,
  legitimate database write) -> retrying wouldn't help (it's not
  failing!) and a circuit breaker wouldn't help either (it's not
  unhealthy!). What you actually need is a **Bulkhead**, to cap how many
  of these slow calls can run at once, so they can't eat your entire
  thread pool.
- Statement Service is **fast and reliable**, but stands in for a shared
  reporting datastore with a hard **queries-per-second** budget -> that
  calls for a **Rate Limiter**, which caps total call volume over time,
  regardless of concurrency.

---

## 2. The four patterns, explained simply

### Retry - "try again, it might have just been a blip"

Some failures are **transient**: a packet got dropped, a server had a
one-off hiccup, a connection pool was briefly exhausted. If you just try
the exact same call again a moment later, it often just works.

**Retry** does exactly that: if a call fails, wait a bit, then try again,
up to a maximum number of attempts. Crucially, we use **exponential
backoff** - the wait time between attempts *grows* each time (500ms, then
1000ms, then 2000ms, ...) instead of staying fixed. This matters because
if the dependency really is struggling, hammering it with instant
identical retries only makes things worse; giving it a bit more breathing
room between each attempt gives it a better chance to recover.

> Configured in `transfer-service/src/main/resources/application.yml`
> under `resilience4j.retry.instances.exchangeRate`, applied with
> `@Retry(name = "exchangeRate", ...)`.

### Circuit Breaker - "stop calling a service that is clearly down"

Retry is great for occasional blips, but what if a dependency is
**properly broken** - down for minutes, not milliseconds? Retrying
against a truly dead service just wastes time (your caller still has to
wait through every retry attempt) and adds even more load to a service
that is already struggling.

A **Circuit Breaker** watches the recent history of calls (a "sliding
window"). If too many of them failed, it **opens** the circuit: for a
cooldown period, further calls fail **immediately** ("fail fast") without
even attempting the network call, and control jumps straight to the
fallback. After the cooldown, the breaker moves to **half-open** and lets
a small number of test calls through - if they succeed, the circuit
**closes** again (back to normal); if they still fail, it re-opens for
another cooldown.

Think of the three states like this:

- **CLOSED** - normal operation, calls go through as usual.
- **OPEN** - too many recent failures; fail fast, don't even try.
- **HALF_OPEN** - cooldown is over; cautiously test with a few calls to
  see if the dependency has recovered.

> Configured under `resilience4j.circuitbreaker.instances.exchangeRate`,
> applied with `@CircuitBreaker(name = "exchangeRate", ...)`.

### Bulkhead - "limit how many calls can happen AT THE SAME TIME"

Picture a ship built with watertight bulkheads (compartments). If one
compartment floods, the water is contained to that compartment - the
rest of the ship stays afloat. Without bulkheads, a single leak could
sink the whole ship.

The same idea applies to a service that depends on something **slow**.
Ledger Service in this module is always slow (2 real seconds per call),
by design - representing a heavy-but-legitimate operation like durable
double-entry bookkeeping writes. If dozens of transfer requests all try
to post a ledger entry at the same time, each one ties up one of
Transfer Service's threads for 2 whole seconds. Enough concurrent
requests like that could exhaust Transfer Service's *entire* thread pool
- meaning even totally unrelated requests (like a health check) would
start failing too.

**Bulkhead** limits how many calls into a specific dependency are allowed
**in flight at the same time**. In this module we use the `SEMAPHORE`
type: only `maxConcurrentCalls` (2) callers may be executing the
ledger-posting method at once. A 3rd concurrent caller waits up to
`maxWaitDuration` for a slot to free up; if none does, it gets the
fallback immediately. The slow dependency can only ever drag down a
*limited* number of threads/callers - never your whole service.

> Configured under `resilience4j.bulkhead.instances.ledger`, applied with
> `@Bulkhead(name = "ledger", type = Bulkhead.Type.SEMAPHORE, ...)`.

### Rate Limiter - "limit how many calls are allowed per time window"

Statement Service in this module is fast and never fails - so why protect
it at all? Imagine the *real* statement data lives in a big, shared
reporting database/data warehouse used across the whole bank. Even
though each individual query is cheap, that database can only handle a
certain number of **queries per second** across all its callers before
it falls over, or you blow through a paid usage quota. This has nothing
to do with concurrency (how many calls are happening *right now*) - it's
about total **throughput over time**.

**Rate Limiter** caps how many calls are allowed to **start** within a
refresh window, regardless of concurrency. In this module,
`limitForPeriod: 3` and `limitRefreshPeriod: 10s` mean: only 3 calls are
allowed to start every 10 seconds. A 4th call in the same window either
waits up to `timeoutDuration` for the next window, or (since we set
`timeoutDuration: 0s` here) is rejected immediately and gets the
fallback.

> Configured under `resilience4j.ratelimiter.instances.statement`,
> applied with `@RateLimiter(name = "statement", ...)`.

---

## 3. Choosing between them: a quick-reference table

| Use... | When the dependency... | Because... |
|---|---|---|
| **Retry** | Fails occasionally, for short, transient reasons (network blip, momentary overload) | The very next attempt often just succeeds; growing backoff avoids piling on |
| **Circuit Breaker** | Can become properly unhealthy/down for a while | Failing fast saves time and stops adding load to an already-struggling service; half-open lets you detect recovery automatically |
| **Bulkhead** | Is reliably *slow*, not broken (a heavy-but-legitimate operation) | Limiting concurrency stops one slow dependency from exhausting your entire thread pool/capacity |
| **Rate Limiter** | Has a hard capacity limit per second/window (e.g. a shared, expensive datastore, or a paid API quota) | Capping total call volume over time protects it regardless of how many callers you have right now |

In real systems these patterns are **not mutually exclusive** - you will
often combine Retry + Circuit Breaker on the same call (as we do here for
Exchange Rate Service), and it's common to add a Bulkhead or Rate Limiter
on top of that too. The trick is recognizing *which* failure mode you're
protecting against for *each* dependency.

---

## 4. Project layout

```
09-resilience4j-deep-dive/
├── pom.xml                    (parent pom for this module, packaging=pom)
├── exchange-rate-service/     (port 8098 - flaky-on-demand currency lookup)
├── ledger-service/            (port 8099 - always-slow ledger posting)
├── statement-service/         (port 8100 - fast, rate-limit-protected lookups)
└── transfer-service/          (port 8097 - orchestrator; ALL Resilience4j
                                 annotations live here)
```

---

## 5. Building and running

Build everything from the repo root (this also happens automatically if
you build the whole repo's parent pom):

```bash
mvn -f 09-resilience4j-deep-dive/pom.xml clean package -DskipTests
```

Then start all four apps, each in its own terminal tab (or use `&` to
background them):

```bash
# Terminal 1
java -jar 09-resilience4j-deep-dive/exchange-rate-service/target/exchange-rate-service.jar

# Terminal 2
java -jar 09-resilience4j-deep-dive/ledger-service/target/ledger-service.jar

# Terminal 3
java -jar 09-resilience4j-deep-dive/statement-service/target/statement-service.jar

# Terminal 4
java -jar 09-resilience4j-deep-dive/transfer-service/target/transfer-service.jar
```

Confirm everything is up:

```bash
curl http://localhost:8097/actuator/health
```

---

## 6. Hands-on walkthrough

### Demo 1: Retry + Circuit Breaker (Exchange Rate Service)

First, try a normal call - Exchange Rate Service starts in `OK` mode, so
this should return instantly with `usedFallback: false`:

```bash
curl -X POST "http://localhost:8097/api/transfer/exchange-rate-demo?from=USD&to=EUR"
```

**Trigger Retry:** switch Exchange Rate Service into `FAIL` mode. Every
call will now immediately throw an HTTP 500.

```bash
curl "http://localhost:8098/api/exchange-rate/simulate?mode=FAIL"
```

Now call the demo endpoint again:

```bash
curl -X POST "http://localhost:8097/api/transfer/exchange-rate-demo?from=USD&to=EUR"
```

Watch the **transfer-service** console: you should see the call attempted
3 times total (1 original + 2 retries, with a growing delay between each
- 500ms, then ~1000ms), before finally giving up and returning the
fallback response with `"usedFallback": true`.

**Trigger the Circuit Breaker:** keep `FAIL` mode on and fire several
more requests in a row (each one burns through its own 3 retry attempts,
so this may take a few seconds per call):

```bash
for i in 1 2 3 4 5; do
  curl -s -X POST "http://localhost:8097/api/transfer/exchange-rate-demo?from=USD&to=EUR"
  echo
done
```

After enough recent calls have failed (our config: at least 5 calls
recorded, 50% or more failed, out of the last 10), the circuit **opens**.
Check its state live:

```bash
curl -s http://localhost:8097/actuator/circuitbreakers | python3 -m json.tool
```

Look for `"state": "OPEN"` under the `exchangeRate` instance. While OPEN,
new calls to the demo endpoint should return the fallback **instantly**
(no more waiting through 3 retries + backoff) - that's the "fail fast"
behavior in action.

**Watch recovery:** switch Exchange Rate Service back to healthy mode:

```bash
curl "http://localhost:8098/api/exchange-rate/simulate?mode=OK"
```

Wait ~5 seconds (our configured `waitDurationInOpenState`), then call the
demo endpoint again. The breaker should move to `HALF_OPEN`, let a test
call through, see it succeed, and **close** again - check
`/actuator/circuitbreakers` once more to confirm `"state": "CLOSED"`.

You can also try `mode=SLOW` (sleeps 4 seconds) to see the "slow call"
side of the circuit breaker kick in, since we configured
`slowCallDurationThreshold: 2s`.

Inspect retry stats any time with:

```bash
curl -s http://localhost:8097/actuator/retries | python3 -m json.tool
```

---

### Demo 2: Bulkhead (Ledger Service)

A single call works normally (and takes ~2 seconds, since Ledger Service
always sleeps):

```bash
time curl -X POST http://localhost:8097/api/transfer/ledger-demo \
     -H "Content-Type: application/json" \
     -d '{}'
```

(The endpoint also accepts `accountId`/`amount` as query params if you
prefer: `POST /api/transfer/ledger-demo?accountId=ACC-1&amount=250.00`.)

Now the interesting part: fire **5 concurrent requests at once** using a
simple bash loop that backgrounds each `curl` with `&`:

```bash
for i in 1 2 3 4 5; do
  curl -s -X POST "http://localhost:8097/api/transfer/ledger-demo?accountId=ACC-$i&amount=100.00" \
       -w " [request $i -> HTTP %{http_code}, took %{time_total}s]\n" &
done
wait
```

Our bulkhead only allows `maxConcurrentCalls: 2` calls into
`postLedgerEntry()` at the same time, with `maxWaitDuration: 1s` for a
free slot. With 5 concurrent requests you should see a mix of:

- A couple of requests that succeed normally after ~2 seconds
  (`"usedFallback": false`) - they got one of the 2 bulkhead slots.
- Some that wait ~1 second for a slot, don't get one in time, and come
  back almost immediately with the **fallback** response
  (`"usedFallback": true`, `"message": "System busy..."`).

Check the bulkhead's live state (available vs. max concurrent calls):

```bash
curl -s http://localhost:8097/actuator/bulkheads | python3 -m json.tool
```

Try changing `maxConcurrentCalls` in `transfer-service/src/main/resources/application.yml`
to `5` and re-running the same loop - you should see far fewer (or zero)
fallbacks, since there's now enough room for all 5 concurrent calls.

---

### Demo 3: Rate Limiter (Statement Service)

A single call works instantly:

```bash
curl http://localhost:8097/api/transfer/statement-demo/ACC-1
```

Our rate limiter only allows `limitForPeriod: 3` calls to start every
`limitRefreshPeriod: 10s`. Call the endpoint **6 times quickly** in a
tight loop:

```bash
for i in 1 2 3 4 5 6; do
  echo "Request $i:"
  curl -s http://localhost:8097/api/transfer/statement-demo/ACC-1 | python3 -m json.tool
  echo
done
```

You should see the **first 3** calls return real statement data
(`"usedFallback": false`), and calls **4, 5 and 6** immediately return the
rate-limited fallback (`"usedFallback": true`,
`"message": "Too many requests right now..."`) - because we set
`timeoutDuration: 0s`, rejected calls fail instantly instead of queueing.

Wait 10 seconds for the window to refresh, then try again - the limit
resets and you get 3 more "free" calls:

```bash
sleep 10
curl -s http://localhost:8097/api/transfer/statement-demo/ACC-1 | python3 -m json.tool
```

Check the rate limiter's live state (available permissions in the
current window):

```bash
curl -s http://localhost:8097/actuator/ratelimiters | python3 -m json.tool
```

---

## 7. All actuator endpoints at a glance

```bash
curl http://localhost:8097/actuator/health
curl http://localhost:8097/actuator/circuitbreakers
curl http://localhost:8097/actuator/retries
curl http://localhost:8097/actuator/bulkheads
curl http://localhost:8097/actuator/ratelimiters
```

Each one shows you the **live, current state** of every configured
instance of that pattern - no need to guess from logs alone (though the
console logs are verbose too, since `io.github.resilience4j` is set to
`DEBUG` in `transfer-service/application.yml`).

---

## 8. Simulate control endpoint reference (Exchange Rate Service)

```bash
curl "http://localhost:8098/api/exchange-rate/simulate?mode=OK"    # normal, fast
curl "http://localhost:8098/api/exchange-rate/simulate?mode=SLOW"  # sleeps 4s
curl "http://localhost:8098/api/exchange-rate/simulate?mode=FAIL"  # throws HTTP 500
```

This mode is a single, shared, in-memory switch - it affects **every**
subsequent call to `GET /api/exchange-rate` until you change it again,
exactly like the `fraud-check-service` simulate endpoint from Module 3.

---

## 9. Where everything lives (for quick reference)

| What | File |
|---|---|
| Retry config | `transfer-service/src/main/resources/application.yml` -> `resilience4j.retry.instances.exchangeRate` |
| Circuit Breaker config | same file -> `resilience4j.circuitbreaker.instances.exchangeRate` |
| Bulkhead config | same file -> `resilience4j.bulkhead.instances.ledger` |
| Rate Limiter config | same file -> `resilience4j.ratelimiter.instances.statement` |
| All 4 annotations + fallback methods | `transfer-service/src/main/java/com/bank/transferservice/service/TransferOrchestrationService.java` |
| Demo HTTP endpoints | `transfer-service/src/main/java/com/bank/transferservice/controller/TransferController.java` |
| Exchange rate flakiness toggle | `exchange-rate-service/.../controller/ExchangeRateSimulationController.java` |
| Always-slow ledger posting | `ledger-service/.../controller/LedgerController.java` |
| Statement lookups | `statement-service/.../controller/StatementController.java` |

---

## 10. Key takeaway

You now have all four core Resilience4j patterns in your toolbox. The
skill that matters most isn't memorizing the annotations - it's learning
to ask, for each dependency you call: **"How does this thing actually
fail - randomly? completely? slowly? or just too much volume?"** - and
picking the pattern (or combination of patterns) that matches.
