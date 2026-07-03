package com.bank.accountservice.service;

import com.bank.accountservice.config.RabbitMQConfig;
import com.bank.accountservice.event.AccountDebitedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AccountService
 * ==============
 * Holds a fake, in-memory "database" of account balances (a simple Map)
 * and handles debiting money from an account.
 *
 * The interesting part for THIS module is what happens after the debit:
 * we PUBLISH an AccountDebitedEvent to RabbitMQ. Note that this method
 * does not know (and does not need to know) that notification-service
 * exists at all. It just tells RabbitMQ "here is a fact that happened,"
 * and moves on. Compare this to modules 01/02, where account-service
 * would have had to call another service directly over HTTP and wait
 * for its response.
 */
@Service
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    // Fake "database": accountId -> balance. Starts every account off
    // with a comfortable balance of 1000 the first time it is touched.
    private final Map<String, BigDecimal> balances = new ConcurrentHashMap<>();

    private final RabbitTemplate rabbitTemplate;

    public AccountService(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public BigDecimal debit(String accountId, BigDecimal amount) {
        // getOrDefault + compute keeps this thread-safe-ish and simple for
        // a learning example; a real bank would use a proper database
        // transaction here.
        BigDecimal currentBalance = balances.getOrDefault(accountId, new BigDecimal("1000.00"));
        BigDecimal newBalance = currentBalance.subtract(amount);
        balances.put(accountId, newBalance);

        log.info("Debited {} from account {}. New balance: {}", amount, accountId, newBalance);

        // Build the event describing the fact that just happened.
        AccountDebitedEvent event = new AccountDebitedEvent(
                UUID.randomUUID(),
                accountId,
                amount,
                newBalance,
                Instant.now()
        );

        publishAccountDebitedEvent(event);

        return newBalance;
    }

    /**
     * PUBLISHING an event, explained:
     *
     * rabbitTemplate.convertAndSend(exchange, routingKey, event) does two
     * things:
     *   1. "convert" - turns our Java "event" record into a JSON message
     *      body (thanks to the Jackson2JsonMessageConverter we configured
     *      in RabbitMQConfig).
     *   2. "send"    - hands that JSON message to RabbitMQ, addressed to
     *      the given exchange with the given routing key.
     *
     * After this call returns, account-service's job is DONE. It does not
     * block waiting for a consumer to process the message - it might be
     * picked up in a millisecond, or (if notification-service happens to
     * be down) it will simply wait safely in the queue until a consumer
     * is available again. This is the key difference from a synchronous
     * HTTP call: the publisher and the consumer are decoupled in time.
     */
    private void publishAccountDebitedEvent(AccountDebitedEvent event) {
        log.info("Publishing AccountDebitedEvent: {}", event);
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.BANK_EXCHANGE,
                RabbitMQConfig.ACCOUNT_DEBITED_ROUTING_KEY,
                event
        );
        log.info("Published event {} to exchange '{}' with routing key '{}'",
                event.eventId(), RabbitMQConfig.BANK_EXCHANGE, RabbitMQConfig.ACCOUNT_DEBITED_ROUTING_KEY);
    }
}
