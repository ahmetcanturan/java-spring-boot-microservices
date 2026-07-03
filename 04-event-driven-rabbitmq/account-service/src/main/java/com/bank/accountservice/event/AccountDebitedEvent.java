package com.bank.accountservice.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * AccountDebitedEvent
 * ====================
 * This is the "event" (a fancy word for "a fact that already happened")
 * that account-service publishes to RabbitMQ whenever money is taken out
 * of an account.
 *
 * WHY A JAVA RECORD?
 * A record is just a small, immutable data holder - perfect for describing
 * a fact that has already happened and will never change (the debit
 * already occurred, we are just describing it).
 *
 * WHY DOES THIS CLASS ALSO EXIST, DUPLICATED, IN notification-service?
 * In a real company, teams often share event "contracts" (schemas) via a
 * shared library, a schema registry, or just solid documentation. In this
 * learning repo we keep things simple and duplicate this small class in
 * both services so each service can be run 100% independently, with no
 * shared module to build first. Just remember: the JSON shape must match
 * on both sides, since that is the actual "contract" between the two
 * services (see the note about JSON below).
 *
 * WHY JSON, NOT JAVA SERIALIZATION?
 * Java has a built-in way to turn objects into bytes (java.io.Serializable),
 * but it only works if the reader is ALSO a Java program using the exact
 * same class definition. That is a terrible fit for microservices, where
 * different services (maybe even written in Python, Node.js, Go, ...)
 * need to read the same messages. JSON is plain, human-readable text that
 * basically every language can parse. That is why we configure RabbitMQ's
 * Jackson2JsonMessageConverter (see RabbitMQConfig) instead of relying on
 * Java's default serialization.
 */
public record AccountDebitedEvent(

        // A unique ID for this specific event instance. Useful for logging,
        // tracing, and for consumers that want to de-duplicate messages
        // (e.g. "have I already processed event X?").
        UUID eventId,

        // Which account was debited.
        String accountId,

        // How much money was taken out.
        BigDecimal amount,

        // The account's balance AFTER the debit was applied.
        BigDecimal newBalance,

        // When the debit happened (helps with ordering / auditing).
        Instant timestamp
) {
}
