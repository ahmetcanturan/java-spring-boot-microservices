package com.bank.fraudcheckservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main class that starts the fraud-check-service Spring Boot application.
 *
 * fraud-check-service is the "downstream" service in this module. It just
 * decides whether a payment looks suspicious. It does not call any other
 * service.
 *
 * What makes it special for this lesson: it can be switched into a
 * "SLOW" or "FAIL" mode on purpose (see FraudCheckModeController), so you
 * can watch payment-service's timeout, retry and circuit breaker
 * annotations react to a misbehaving downstream service.
 */
@SpringBootApplication
public class FraudCheckServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(FraudCheckServiceApplication.class, args);
    }
}
