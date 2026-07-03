package com.bank.exchangerateservice.controller;

import com.bank.exchangerateservice.service.SimulationMode;
import com.bank.exchangerateservice.service.SimulationModeHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * THE MOST IMPORTANT ENDPOINT FOR THIS LESSON!
 *
 * This is the "remote control" that lets you, the learner, decide how
 * exchange-rate-service behaves - without changing any code or
 * restarting anything. Just call this endpoint with a different "mode"
 * query parameter, and every future GET /api/exchange-rate call will
 * behave differently until you change the mode again.
 *
 * Usage (see the module README.md for the full hands-on exercise):
 *   GET /api/exchange-rate/simulate?mode=OK    -> back to normal, fast, healthy
 *   GET /api/exchange-rate/simulate?mode=SLOW  -> every lookup now sleeps 4s
 *   GET /api/exchange-rate/simulate?mode=FAIL  -> every lookup now throws 500
 */
@RestController
@RequestMapping("/api/exchange-rate/simulate")
public class ExchangeRateSimulationController {

    private static final Logger log = LoggerFactory.getLogger(ExchangeRateSimulationController.class);

    private final SimulationModeHolder modeHolder;

    public ExchangeRateSimulationController(SimulationModeHolder modeHolder) {
        this.modeHolder = modeHolder;
    }

    @GetMapping
    public String setMode(@RequestParam("mode") SimulationMode mode) {
        modeHolder.setMode(mode);
        log.info("Exchange rate simulation mode switched to: {}", mode);
        return "exchange-rate-service simulation mode is now: " + mode;
    }
}
