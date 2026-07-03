package com.bank.notificationservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Notification Service.
 *
 * This service is the CONSUMER in our event-driven example: it listens
 * for AccountDebitedEvent messages published by account-service and
 * reacts to them by simulating a customer notification (an SMS, just a
 * log line here). It also demonstrates RETRY and DEAD LETTER QUEUE (DLQ)
 * handling for messages that fail to process - see RabbitMQConfig and
 * the README in the parent folder for the full explanation.
 */
@SpringBootApplication
public class NotificationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
