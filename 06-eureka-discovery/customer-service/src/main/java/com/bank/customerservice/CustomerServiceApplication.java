package com.bank.customerservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Main class that starts the customer-service Spring Boot application.
 *
 * @EnableFeignClients turns on OpenFeign for this application, exactly
 * like in module 2. Without it, Spring would completely ignore any
 * @FeignClient interfaces we write (like LoanServiceClient) - they
 * would just be plain, unused Java interfaces. With it, Spring scans
 * for @FeignClient interfaces at startup and creates a real, working
 * implementation for each one, ready to be injected wherever we need it
 * (see LoanSummaryService).
 *
 * There is no extra annotation needed to make this app a Eureka CLIENT
 * - just having spring-cloud-starter-netflix-eureka-client on the
 * classpath (see pom.xml) is enough. Spring Boot auto-configuration:
 *   1. registers THIS app ("customer-service") with Eureka on startup
 *   2. AND, combined with @FeignClient(name = "loan-service") below,
 *      lets Feign ask Eureka "where is loan-service running right now?"
 *      instead of using a hardcoded address.
 */
@SpringBootApplication
@EnableFeignClients
public class CustomerServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CustomerServiceApplication.class, args);
    }
}
