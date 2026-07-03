package com.bank.loanservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main class that starts the loan-service Spring Boot application.
 *
 * loan-service is the "downstream" service in this module. It just
 * stores some loans in memory and answers questions about them.
 * It does not call any other service, so there is nothing special
 * to learn here about OpenFeign - all the interesting Feign code
 * lives in customer-service.
 */
@SpringBootApplication
public class LoanServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(LoanServiceApplication.class, args);
    }
}
