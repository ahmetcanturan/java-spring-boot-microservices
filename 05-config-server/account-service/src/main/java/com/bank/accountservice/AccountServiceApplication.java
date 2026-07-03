package com.bank.accountservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Main entry point for account-service.
//
// Nothing special is needed here for Config Server support - all the
// "pull my config from config-server" behavior is driven by the
// "spring.config.import=configserver:..." line in application.yml (see
// that file for a full explanation), plus the spring-cloud-starter-config
// dependency in pom.xml. This class just starts the app normally.
@SpringBootApplication
public class AccountServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AccountServiceApplication.class, args);
    }
}
