package com.bank.accountservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Main entry point for account-service.
// Running this class starts an embedded web server on port 8081
// (see application.yml) and wires up all our @Service, @RestController,
// and @Configuration classes automatically (this is called "component scanning").
@SpringBootApplication
public class AccountServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AccountServiceApplication.class, args);
    }
}
