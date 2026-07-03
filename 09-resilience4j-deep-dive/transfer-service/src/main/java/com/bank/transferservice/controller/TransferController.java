package com.bank.transferservice.controller;

import com.bank.transferservice.dto.ExchangeRateDemoResponse;
import com.bank.transferservice.dto.LedgerDemoResponse;
import com.bank.transferservice.dto.StatementDemoResponse;
import com.bank.transferservice.service.TransferOrchestrationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Three demo endpoints, one per Resilience4j pattern covered by this
 * module. Each endpoint calls a DIFFERENT downstream service through
 * TransferOrchestrationService, where the actual @Retry, @CircuitBreaker,
 * @Bulkhead and @RateLimiter annotations live.
 *
 * This controller itself stays deliberately "dumb" - it just takes HTTP
 * input, calls the orchestration service, and returns whatever it gets
 * back (which might be a real answer, or might be a fallback response -
 * the "usedFallback" field in each response tells you which).
 *
 * See the module README.md for the full hands-on walkthrough of how to
 * trigger each pattern.
 */
@RestController
@RequestMapping("/api/transfer")
public class TransferController {

    private final TransferOrchestrationService orchestrationService;

    public TransferController(TransferOrchestrationService orchestrationService) {
        this.orchestrationService = orchestrationService;
    }

    /**
     * DEMO 1: RETRY + CIRCUIT BREAKER
     *
     * Example:
     *   curl -X POST "http://localhost:8097/api/transfer/exchange-rate-demo?from=USD&to=EUR"
     *
     * Combine this with exchange-rate-service's simulate endpoint
     * (GET http://localhost:8098/api/exchange-rate/simulate?mode=FAIL)
     * to watch Retry attempt the call 3 times, and after enough failed
     * calls, watch the Circuit Breaker open (check
     * GET http://localhost:8097/actuator/circuitbreakers).
     */
    @PostMapping("/exchange-rate-demo")
    public ExchangeRateDemoResponse exchangeRateDemo(@RequestParam String from, @RequestParam String to) {
        return orchestrationService.getExchangeRate(from, to);
    }

    /**
     * DEMO 2: BULKHEAD
     *
     * Example (a single call):
     *   curl -X POST http://localhost:8097/api/transfer/ledger-demo \
     *        -H "Content-Type: application/json" \
     *        -d '{"accountId":"ACC-1","amount":100.00}'
     *
     * See the README for how to fire SEVERAL of these at once in the
     * background (e.g. 5 concurrent requests) and observe that only 2
     * (maxConcurrentCalls) are processed normally at the same time,
     * while the rest wait briefly or get the "system busy" fallback.
     */
    @PostMapping("/ledger-demo")
    public LedgerDemoResponse ledgerDemo(@RequestParam(defaultValue = "ACC-1") String accountId,
                                         @RequestParam(defaultValue = "100.00") double amount) {
        return orchestrationService.postLedgerEntry(accountId, amount);
    }

    /**
     * DEMO 3: RATE LIMITER
     *
     * Example:
     *   curl http://localhost:8097/api/transfer/statement-demo/ACC-1
     *
     * See the README for how to call this 6 times quickly in a bash loop
     * and observe the first 3 (limitForPeriod) succeed normally, then
     * the rest get the rate-limited fallback, until the 10 second
     * (limitRefreshPeriod) window resets.
     */
    @GetMapping("/statement-demo/{accountId}")
    public StatementDemoResponse statementDemo(@PathVariable String accountId) {
        return orchestrationService.getStatement(accountId);
    }
}
