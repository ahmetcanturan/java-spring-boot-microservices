package com.bank.notificationservice.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * AccountDebitedEvent
 * ====================
 * This is the CONSUMER side's copy of the event contract published by
 * account-service (see account-service's own AccountDebitedEvent class
 * for the full explanation of why we use a record and why JSON).
 *
 * IMPORTANT LEARNING POINT: this class is intentionally a separate copy,
 * not a shared/imported class. account-service and notification-service
 * are two completely independent Spring Boot applications - neither one
 * depends on the other's code. The only thing that actually connects
 * them is the AGREED-UPON JSON SHAPE of the message flowing through
 * RabbitMQ. As long as the field names here match the JSON that
 * account-service publishes, Jackson can deserialize it into this record
 * without either service knowing anything about the other's Java code.
 * (In bigger real-world systems, teams often formalize this "contract"
 * with a shared schema library or a schema registry, but the underlying
 * idea - producer and consumer agree on a message shape - is the same.)
 */
public record AccountDebitedEvent(
        UUID eventId,
        String accountId,
        BigDecimal amount,
        BigDecimal newBalance,
        Instant timestamp
) {
}
