package com.bank.exchangerateservice.controller;

import com.bank.exchangerateservice.dto.ExchangeRateResponse;
import com.bank.exchangerateservice.service.SimulationMode;
import com.bank.exchangerateservice.service.SimulationModeHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/**
 * The main "business" endpoint of exchange-rate-service.
 *
 * transfer-service calls GET /api/exchange-rate before completing a
 * cross-currency transfer, to find out what conversion rate to apply.
 *
 * How this endpoint behaves depends entirely on the current mode set via
 * ExchangeRateSimulationController (GET /api/exchange-rate/simulate):
 *
 *   OK   -> answer immediately with a normal, made-up exchange rate.
 *   SLOW -> sleep 4 seconds first (long enough to feel painful, and to
 *           give Retry/Circuit Breaker something real to react to).
 *   FAIL -> throw an HTTP 500 immediately (this is what Retry tries
 *           again for, and what eventually trips the Circuit Breaker if
 *           it keeps happening).
 */
@RestController
public class ExchangeRateController {

    private static final Logger log = LoggerFactory.getLogger(ExchangeRateController.class);

    // A tiny hardcoded "rate table" - just enough made-up pairs to make
    // the demo feel realistic. Anything not listed falls back to 1.0.
    private static final Map<String, Double> RATES = Map.of(
            "USD-EUR", 0.92,
            "EUR-USD", 1.09,
            "USD-GBP", 0.79,
            "GBP-USD", 1.27,
            "USD-JPY", 156.50,
            "JPY-USD", 0.0064
    );

    private final SimulationModeHolder modeHolder;

    public ExchangeRateController(SimulationModeHolder modeHolder) {
        this.modeHolder = modeHolder;
    }

    @GetMapping("/api/exchange-rate")
    public ExchangeRateResponse getExchangeRate(@RequestParam String from, @RequestParam String to) {
        SimulationMode mode = modeHolder.getMode();
        log.info("Received exchange rate request {} -> {} (current mode={})", from, to, mode);

        switch (mode) {
            case SLOW -> simulateSlowResponse();
            case FAIL -> simulateFailure();
            case OK -> { /* fall through to the normal, fast response below */ }
        }

        String key = from.toUpperCase() + "-" + to.toUpperCase();
        double rate = RATES.getOrDefault(key, 1.0);

        return new ExchangeRateResponse(from.toUpperCase(), to.toUpperCase(), rate, "exchange-rate-service");
    }

    /**
     * SLOW mode: sleep for 4 seconds before answering.
     *
     * This simulates a downstream service that is alive, but painfully
     * slow (overloaded upstream FX data provider, network congestion,
     * etc). transfer-service's Retry will re-try the call, and if it
     * keeps being this slow/erroring out, the Circuit Breaker will
     * eventually open to stop wasting time on it.
     */
    private void simulateSlowResponse() {
        try {
            log.warn("Simulating a SLOW exchange rate lookup (sleeping 4 seconds)...");
            Thread.sleep(4000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * FAIL mode: immediately throw an HTTP 500 error.
     *
     * This simulates a downstream service that is properly broken (e.g.
     * its own upstream FX data feed is down). A single failure is
     * usually just retried by transfer-service's Retry. But if it FAILS
     * AGAIN AND AGAIN, that is exactly when the Circuit Breaker should
     * open, to stop hammering an already-struggling dependency.
     */
    private void simulateFailure() {
        log.error("Simulating a FAILURE (throwing HTTP 500)...");
        throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                "Simulated failure: exchange-rate-service is pretending to be down");
    }
}
