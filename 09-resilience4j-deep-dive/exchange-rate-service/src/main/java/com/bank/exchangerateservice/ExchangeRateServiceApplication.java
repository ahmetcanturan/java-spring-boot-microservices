package com.bank.exchangerateservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main class that starts the exchange-rate-service Spring Boot application.
 *
 * exchange-rate-service is a "downstream" dependency in this module: it
 * answers currency conversion rate lookups for transfer-service, and can
 * be switched into a flaky mode on purpose (see SimulationController) so
 * you can watch transfer-service's Retry and Circuit Breaker react.
 */
@SpringBootApplication
public class ExchangeRateServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ExchangeRateServiceApplication.class, args);
    }
}
