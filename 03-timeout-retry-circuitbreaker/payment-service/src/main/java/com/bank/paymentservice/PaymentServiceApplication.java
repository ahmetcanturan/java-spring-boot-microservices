package com.bank.paymentservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Main class that starts the payment-service Spring Boot application.
 *
 * payment-service is the "upstream" service in this module: it receives
 * a payment request, calls fraud-check-service to check it, and then
 * approves or rejects the payment.
 *
 * @EnableFeignClients tells Spring Cloud OpenFeign to scan for interfaces
 * annotated with @FeignClient (see client.FraudCheckClient) and create a
 * working HTTP client implementation for them automatically.
 */
@SpringBootApplication
@EnableFeignClients
public class PaymentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaymentServiceApplication.class, args);
    }
}
