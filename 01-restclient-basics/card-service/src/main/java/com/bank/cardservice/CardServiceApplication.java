package com.bank.cardservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// This is the "main" class that starts the whole Spring Boot app.
// When you run this, Spring Boot starts an embedded web server
// (on the port we set in application.yml, which is 8082 for this service).
@SpringBootApplication
public class CardServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CardServiceApplication.class, args);
    }
}
