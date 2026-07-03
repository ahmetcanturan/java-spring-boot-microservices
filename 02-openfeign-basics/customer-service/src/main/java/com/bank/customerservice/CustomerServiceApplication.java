package com.bank.customerservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Main class that starts the customer-service Spring Boot application.
 *
 * The @EnableFeignClients annotation below is what turns on OpenFeign
 * for this whole application. Without it, Spring will completely ignore
 * any @FeignClient interfaces we write (like LoanServiceClient) - they
 * would just be plain, unused Java interfaces. With it, Spring scans
 * this application's packages for @FeignClient interfaces at startup
 * and creates a real, working implementation for each one, ready to be
 * injected wherever we need it (see LoanSummaryService).
 */
@SpringBootApplication
@EnableFeignClients
public class CustomerServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CustomerServiceApplication.class, args);
    }
}
