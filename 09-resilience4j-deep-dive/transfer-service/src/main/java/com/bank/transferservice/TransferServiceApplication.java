package com.bank.transferservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Main class that starts the transfer-service Spring Boot application.
 *
 * transfer-service is the "upstream" orchestrator in this module: it
 * receives a transfer/demo request and calls out to exchange-rate-service,
 * ledger-service and statement-service. This is where all four
 * Resilience4j patterns covered in this module are applied.
 *
 * @EnableFeignClients tells Spring Cloud OpenFeign to scan for interfaces
 * annotated with @FeignClient (see the client package) and create a
 * working HTTP client implementation for each of them automatically.
 */
@SpringBootApplication
@EnableFeignClients
public class TransferServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(TransferServiceApplication.class, args);
    }
}
