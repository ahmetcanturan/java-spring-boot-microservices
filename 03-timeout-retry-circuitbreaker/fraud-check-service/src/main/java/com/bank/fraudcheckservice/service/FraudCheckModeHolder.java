package com.bank.fraudcheckservice.service;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Holds the CURRENT "misbehavior mode" for the whole service, in memory.
 *
 * This is deliberately a simple, shared, in-memory toggle (not a
 * database, not per-request) - the whole point is that you, the learner,
 * can flip a switch with one HTTP call (GET /api/fraud-check/simulate)
 * and then every following POST /api/fraud-check call behaves
 * differently, until you flip the switch again.
 *
 * AtomicReference is used instead of a plain field just so that changing
 * the mode is thread-safe (Spring MVC can handle multiple requests
 * concurrently, on different threads).
 */
@Component
public class FraudCheckModeHolder {

    private final AtomicReference<FraudCheckMode> currentMode =
            new AtomicReference<>(FraudCheckMode.OK);

    public FraudCheckMode getMode() {
        return currentMode.get();
    }

    public void setMode(FraudCheckMode mode) {
        currentMode.set(mode);
    }
}
