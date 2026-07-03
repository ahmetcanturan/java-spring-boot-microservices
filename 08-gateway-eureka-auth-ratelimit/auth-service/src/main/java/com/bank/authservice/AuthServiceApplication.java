package com.bank.authservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Main entry point for auth-service.
//
// Like account-service, this app auto-registers with Eureka just by
// having "spring-cloud-starter-netflix-eureka-client" on the classpath -
// no extra annotation needed.
@SpringBootApplication
public class AuthServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }
}
