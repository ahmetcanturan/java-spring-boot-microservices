package com.bank.exchangerateservice.service;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Holds the CURRENT "misbehavior mode" for the whole service, in memory.
 *
 * This is deliberately a simple, shared, in-memory toggle (not a
 * database, not per-request) - the whole point is that you, the learner,
 * can flip a switch with one HTTP call (GET /api/exchange-rate/simulate)
 * and then every following GET /api/exchange-rate call behaves
 * differently, until you flip the switch again.
 *
 * AtomicReference is used instead of a plain field just so that changing
 * the mode is thread-safe (Spring MVC can handle multiple requests
 * concurrently, on different threads).
 */
@Component
public class SimulationModeHolder {

    private final AtomicReference<SimulationMode> currentMode =
            new AtomicReference<>(SimulationMode.OK);

    public SimulationMode getMode() {
        return currentMode.get();
    }

    public void setMode(SimulationMode mode) {
        currentMode.set(mode);
    }
}
