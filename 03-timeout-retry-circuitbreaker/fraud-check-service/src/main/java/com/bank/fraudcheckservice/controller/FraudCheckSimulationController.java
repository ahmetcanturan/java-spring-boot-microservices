package com.bank.fraudcheckservice.controller;

import com.bank.fraudcheckservice.service.FraudCheckMode;
import com.bank.fraudcheckservice.service.FraudCheckModeHolder;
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
 * fraud-check-service behaves - without changing any code or restarting
 * anything. Just call this endpoint with a different "mode" query
 * parameter, and every future POST /api/fraud-check call will behave
 * differently until you change the mode again.
 *
 * Usage (see the module README.md for the full hands-on exercise):
 *   GET /api/fraud-check/simulate?mode=OK    -> back to normal, fast, healthy
 *   GET /api/fraud-check/simulate?mode=SLOW  -> every check now sleeps 5s
 *   GET /api/fraud-check/simulate?mode=FAIL  -> every check now throws 500
 */
@RestController
@RequestMapping("/api/fraud-check/simulate")
public class FraudCheckSimulationController {

    private static final Logger log = LoggerFactory.getLogger(FraudCheckSimulationController.class);

    private final FraudCheckModeHolder modeHolder;

    public FraudCheckSimulationController(FraudCheckModeHolder modeHolder) {
        this.modeHolder = modeHolder;
    }

    @GetMapping
    public String setMode(@RequestParam("mode") FraudCheckMode mode) {
        modeHolder.setMode(mode);
        log.info("Fraud check simulation mode switched to: {}", mode);
        return "fraud-check-service simulation mode is now: " + mode;
    }
}
