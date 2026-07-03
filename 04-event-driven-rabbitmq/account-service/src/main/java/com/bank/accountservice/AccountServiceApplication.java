package com.bank.accountservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Account Service.
 *
 * This service owns account balances (in-memory only, for learning
 * purposes) and PUBLISHES an event to RabbitMQ every time an account
 * is debited. It does not talk to notification-service directly at
 * all - it just drops a message into RabbitMQ and trusts that whoever
 * cares about it will pick it up.
 */
@SpringBootApplication
public class AccountServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AccountServiceApplication.class, args);
    }
}
