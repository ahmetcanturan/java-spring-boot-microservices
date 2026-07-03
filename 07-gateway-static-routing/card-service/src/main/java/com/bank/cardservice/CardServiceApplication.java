package com.bank.cardservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Main entry point for card-service.
//
// Running this class starts an embedded web server on port 8094
// (see application.yml). Just like account-service, this app has no
// knowledge of api-gateway - it just handles plain HTTP requests.
@SpringBootApplication
public class CardServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CardServiceApplication.class, args);
    }
}
