package com.bank.accountservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Main entry point for account-service.
//
// This app does NOT have @EnableEurekaClient / @EnableDiscoveryClient on
// purpose - as of modern Spring Cloud, simply having the
// "spring-cloud-starter-netflix-eureka-client" dependency on the
// classpath is enough to auto-register this app with Eureka on startup.
// (Older tutorials show the annotation; it is optional now, but adding
// it does no harm either.)
@SpringBootApplication
public class AccountServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AccountServiceApplication.class, args);
    }
}
