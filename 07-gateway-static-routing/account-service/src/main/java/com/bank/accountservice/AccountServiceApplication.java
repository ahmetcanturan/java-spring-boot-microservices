package com.bank.accountservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Main entry point for account-service.
//
// Running this class starts an embedded web server on port 8093
// (see application.yml) and wires up all our @Service, @RestController,
// and @Configuration classes automatically (this is called "component scanning").
//
// Notice this class has NOTHING to do with the gateway. account-service
// does not know it is being called through api-gateway - it just handles
// plain HTTP requests, exactly like it would if there was no gateway at all.
@SpringBootApplication
public class AccountServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AccountServiceApplication.class, args);
    }
}
