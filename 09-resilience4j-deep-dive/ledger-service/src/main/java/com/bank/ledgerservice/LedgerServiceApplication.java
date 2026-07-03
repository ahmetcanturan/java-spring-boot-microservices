package com.bank.ledgerservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main class that starts the ledger-service Spring Boot application.
 *
 * ledger-service is a "downstream" dependency in this module: it posts
 * ledger entries for transfer-service. It is deliberately, permanently
 * slow (see LedgerController), used to demonstrate the Bulkhead pattern.
 */
@SpringBootApplication
public class LedgerServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(LedgerServiceApplication.class, args);
    }
}
