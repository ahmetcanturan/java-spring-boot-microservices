package com.bank.statementservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main class that starts the statement-service Spring Boot application.
 *
 * statement-service is a "downstream" dependency in this module: it
 * returns account statement/history data for transfer-service. It is
 * fast and reliable in this demo, but represents a fragile reporting
 * datastore that must be protected with a Rate Limiter (configured over
 * in transfer-service).
 */
@SpringBootApplication
public class StatementServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(StatementServiceApplication.class, args);
    }
}
