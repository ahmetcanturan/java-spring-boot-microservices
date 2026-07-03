package com.bank.accountservice.controller;

import com.bank.accountservice.config.BankConfigProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

// A tiny REST controller so you, the learner, can SEE with your own eyes
// what values this running service currently believes are true for
// "bank.interest-rate" and "bank.feature.new-dashboard-enabled".
//
// These values are NOT hardcoded anywhere in this service's own
// application.yml. They were pulled from config-server at startup
// (over HTTP, from http://localhost:8888) and are held inside the
// @RefreshScope bean BankConfigProperties.
//
// Try this:
//   1. curl http://localhost:8089/api/config/current
//   2. edit config-server's account-service.yml, restart config-server
//   3. curl -X POST http://localhost:8089/actuator/refresh
//   4. curl http://localhost:8089/api/config/current   <- new value,
//      and account-service itself was never restarted!
@RestController
public class ConfigController {

    private final BankConfigProperties bankConfigProperties;

    public ConfigController(BankConfigProperties bankConfigProperties) {
        this.bankConfigProperties = bankConfigProperties;
    }

    @GetMapping("/api/config/current")
    public Map<String, Object> currentConfig() {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("source", "these values came from config-server (http://localhost:8888), not from this service's own application.yml");
        response.put("interestRate", bankConfigProperties.getInterestRate());
        response.put("newDashboardEnabled", bankConfigProperties.isNewDashboardEnabled());
        return response;
    }
}
