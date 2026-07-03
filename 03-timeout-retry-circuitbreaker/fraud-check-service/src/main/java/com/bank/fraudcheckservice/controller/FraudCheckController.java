package com.bank.fraudcheckservice.controller;

import com.bank.fraudcheckservice.dto.FraudCheckRequest;
import com.bank.fraudcheckservice.dto.FraudCheckResponse;
import com.bank.fraudcheckservice.service.FraudCheckMode;
import com.bank.fraudcheckservice.service.FraudCheckModeHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * The main "business" endpoint of fraud-check-service.
 *
 * payment-service calls POST /api/fraud-check for every payment, BEFORE
 * approving it, to ask "does this look like fraud?".
 *
 * How this endpoint behaves depends entirely on the current mode set via
 * FraudCheckSimulationController (GET /api/fraud-check/simulate):
 *
 *   OK   -> answer immediately with a normal fraud check result.
 *   SLOW -> sleep 5 seconds first (payment-service's timeout should trip
 *           before we even finish sleeping).
 *   FAIL -> throw an HTTP 500 immediately (payment-service's retry
 *           should kick in, and if this keeps happening, its circuit
 *           breaker should open).
 */
@RestController
@RequestMapping("/api/fraud-check")
public class FraudCheckController {

    private static final Logger log = LoggerFactory.getLogger(FraudCheckController.class);

    private final FraudCheckModeHolder modeHolder;

    public FraudCheckController(FraudCheckModeHolder modeHolder) {
        this.modeHolder = modeHolder;
    }

    @PostMapping
    public ResponseEntity<FraudCheckResponse> checkForFraud(@RequestBody FraudCheckRequest request) {
        FraudCheckMode mode = modeHolder.getMode();
        log.info("Received fraud check request for {} -> {} amount={} (current mode={})",
                request.fromAccountId(), request.toAccountId(), request.amount(), mode);

        switch (mode) {
            case SLOW -> simulateSlowResponse();
            case FAIL -> simulateFailure();
            case OK -> { /* fall through to the normal, fast response below */ }
        }

        // Normal, healthy behavior: a very simple made-up fraud rule.
        // Large transfers are flagged as "suspicious" just to make the
        // demo more realistic; everything else is approved.
        boolean suspicious = request.amount() > 10_000;
        FraudCheckResponse response = suspicious
                ? new FraudCheckResponse(true, "Amount exceeds normal transfer limit", 85)
                : new FraudCheckResponse(false, "No fraud indicators found", 5);

        return ResponseEntity.ok(response);
    }

    /**
     * SLOW mode: sleep for 5 seconds before answering.
     *
     * This simulates a downstream service that is alive, but painfully
     * slow (overloaded database, network congestion, etc). Without a
     * timeout, payment-service's HTTP client thread would sit here
     * waiting - possibly forever, if the delay were infinite - tying up
     * resources and making the payment API feel frozen to the end user.
     */
    private void simulateSlowResponse() {
        try {
            log.warn("Simulating a SLOW fraud check (sleeping 5 seconds)...");
            Thread.sleep(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * FAIL mode: immediately throw an HTTP 500 error.
     *
     * This simulates a downstream service that is broken/crashing. A
     * single failure is usually just retried. But if it FAILS AGAIN AND
     * AGAIN, retrying endlessly would only waste time and add more load
     * to an already struggling service - that is exactly the situation a
     * circuit breaker is designed to protect against.
     */
    private void simulateFailure() {
        log.error("Simulating a FAILURE (throwing HTTP 500)...");
        throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                "Simulated failure: fraud-check-service is pretending to be down");
    }
}
