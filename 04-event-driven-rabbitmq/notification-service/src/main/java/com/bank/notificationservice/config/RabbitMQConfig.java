package com.bank.notificationservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.retry.RepublishMessageRecoverer;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQConfig (notification-service side)
 * ===========================================
 * This class declares the SAME main exchange/queue/binding that
 * account-service declares, PLUS two extra pieces of topology that only
 * make sense on the consumer side: a Dead Letter Queue (DLQ) and a
 * TTL-based Retry Queue.
 *
 * WHY DOES notification-service ALSO DECLARE bank.exchange AND
 * account.debited.queue, EVEN THOUGH account-service ALREADY DOES?
 * RabbitMQ's "declare" operations (creating an exchange/queue/binding)
 * are IDEMPOTENT: if the thing already exists with the exact same
 * settings, declaring it again is a harmless no-op. It does NOT create a
 * duplicate or throw an error. This means it is safe - and a very common
 * real-world pattern - for both the publisher and every consumer of a
 * queue to each independently declare the topology they depend on. That
 * way, whichever service happens to start first, the required exchange
 * and queue will already exist by the time messages start flowing. It
 * also means notification-service does not have to trust that
 * account-service is even running, or was configured correctly, in order
 * to safely start up.
 *
 * ---------------------------------------------------------------------
 * NOW, THE NEW PARTS: DEAD LETTER QUEUE AND RETRY QUEUE.
 *
 * DEAD LETTER QUEUE (DLQ) - what and why:
 *   Sometimes a message simply cannot be processed successfully, no
 *   matter how many times you retry it (a "poison message") - maybe it
 *   has bad/corrupt data, or triggers a bug. If we just kept retrying
 *   forever, that message could block the whole queue, or we might give
 *   up and silently DISCARD it, losing information about a real customer
 *   transaction. Instead, once we've retried a reasonable number of
 *   times, we move the failed message to a separate "dead letter queue" -
 *   basically a parking lot for messages that need human attention. nAn
 *   engineer (or an automated alert) can inspect account.debited.dlq
 *   later, understand what went wrong, and decide whether to fix and
 *   replay it, or discard it deliberately. Nothing is silently lost.
 *
 * RETRY QUEUE (TTL + DLX pattern) - what and why, and how it differs
 * from Spring Retry:
 *   Spring AMQP's built-in listener retry (configured via
 *   spring.rabbitmq.listener.simple.retry.* in application.yml) retries
 *   a failed message IN-PROCESS: the same consumer thread, in the same
 *   JVM, catches the exception and calls the listener method again after
 *   a short in-memory delay - all without the message ever leaving
 *   RabbitMQ or being visibly "in flight" anywhere else. That's great
 *   for quick transient hiccups, but if the notification-service process
 *   crashes or restarts mid-retry, that in-memory retry state is lost.
 *
 *   The RETRY QUEUE pattern below is different and complementary: instead
 *   of retrying purely in memory, we deliberately send the message BACK
 *   INTO RABBITMQ, into a special queue (account.debited.retry.queue)
 *   that has a "TTL" (time-to-live) of 5 seconds and a "dead-letter
 *   exchange" pointing back at our main bank.exchange. Concretely:
 *     1. A message wemove into the retry queue just sits there for 5
 *        seconds (nobody consumes from the retry queue directly).
 *     2. Once its TTL expires, RabbitMQ automatically "dead-letters" it -
 *        which, despite the name, just means "re-publishes it" - to the
 *        queue's configured dead-letter-exchange (our main bank.exchange)
 *        using the original routing key.
 *     3. That lands it right back in account.debited.queue, where
 *        @RabbitListener picks it up again, as if it were a brand new
 *        message.
 *   Because this retry lives INSIDE RabbitMQ (not in notification-
 *   service's memory), it SURVIVES a consumer restart, a deploy, or even
 *   the consumer being down for a while - the broker remembers and
 *   redelivers on its own schedule. This is the classic "TTL + DLX as a
 *   poor-man's delayed retry" RabbitMQ pattern, used widely before
 *   RabbitMQ added native delayed-message plugins.
 *
 *   In this learning module we wire the RepublishMessageRecoverer (used
 *   after Spring Retry's in-process attempts are exhausted) to send
 *   straight to the DLQ, and we ALSO stand up the separate retry queue
 *   topology so you can see and experiment with both mechanisms. Look at
 *   the README for a step-by-step way to watch messages move between
 *   both, using the RabbitMQ Management UI.
 * ---------------------------------------------------------------------
 */
@Configuration
public class RabbitMQConfig {

    // ----- Main topology (mirrors account-service) -----------------------

    public static final String BANK_EXCHANGE = "bank.exchange";
    public static final String ACCOUNT_DEBITED_QUEUE = "account.debited.queue";
    public static final String ACCOUNT_DEBITED_ROUTING_KEY = "account.debited";

    // ----- Dead Letter Queue (DLQ) topology --------------------------------

    /** A separate exchange just for dead-lettered (permanently failed) messages. */
    public static final String DEAD_LETTER_EXCHANGE = "bank.dlx";

    /** Where permanently failed messages end up, for a human to inspect later. */
    public static final String ACCOUNT_DEBITED_DLQ = "account.debited.dlq";

    public static final String ACCOUNT_DEBITED_DLQ_ROUTING_KEY = "account.debited.dlq";

    // ----- Retry Queue (TTL + DLX delay pattern) ---------------------------

    /** Messages wait here for a while before being automatically retried. */
    public static final String ACCOUNT_DEBITED_RETRY_QUEUE = "account.debited.retry.queue";

    public static final String ACCOUNT_DEBITED_RETRY_ROUTING_KEY = "account.debited.retry";

    /** How long (ms) a message waits in the retry queue before being redelivered. */
    public static final int RETRY_TTL_MS = 5000;

    // ---------------------------------------------------------------------
    // Main exchange + queue + binding (same as account-service; safe to
    // redeclare - see the big comment above).
    // ---------------------------------------------------------------------

    @Bean
    public TopicExchange bankExchange() {
        return new TopicExchange(BANK_EXCHANGE, true, false);
    }

    @Bean
    public Queue accountDebitedQueue() {
        return new Queue(ACCOUNT_DEBITED_QUEUE, true);
    }

    @Bean
    public Binding accountDebitedBinding(Queue accountDebitedQueue, TopicExchange bankExchange) {
        return BindingBuilder.bind(accountDebitedQueue)
                .to(bankExchange)
                .with(ACCOUNT_DEBITED_ROUTING_KEY);
    }

    // ---------------------------------------------------------------------
    // Dead Letter Exchange + Dead Letter Queue.
    // ---------------------------------------------------------------------

    @Bean
    public TopicExchange deadLetterExchange() {
        return new TopicExchange(DEAD_LETTER_EXCHANGE, true, false);
    }

    @Bean
    public Queue accountDebitedDlq() {
        return new Queue(ACCOUNT_DEBITED_DLQ, true);
    }

    @Bean
    public Binding accountDebitedDlqBinding(Queue accountDebitedDlq, TopicExchange deadLetterExchange) {
        return BindingBuilder.bind(accountDebitedDlq)
                .to(deadLetterExchange)
                .with(ACCOUNT_DEBITED_DLQ_ROUTING_KEY);
    }

    // ---------------------------------------------------------------------
    // Retry Queue: a queue with a message TTL and a dead-letter-exchange
    // that points back to the MAIN exchange (not the DLX!). When a message
    // sits here for RETRY_TTL_MS without being consumed, RabbitMQ
    // automatically republishes ("dead-letters") it to bank.exchange with
    // the original routing key, landing it back in account.debited.queue
    // for another attempt.
    // ---------------------------------------------------------------------

    @Bean
    public Queue accountDebitedRetryQueue() {
        return QueueBuilder.durable(ACCOUNT_DEBITED_RETRY_QUEUE)
                // After sitting unconsumed for this long, the message is
                // automatically "dead-lettered" (i.e. moved onward).
                .withArgument("x-message-ttl", RETRY_TTL_MS)
                // Where to send it once the TTL expires: back to our main
                // exchange, not the DLQ - this is what turns "expiry" into
                // "a delayed retry" instead of "a permanent failure."
                .withArgument("x-dead-letter-exchange", BANK_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", ACCOUNT_DEBITED_ROUTING_KEY)
                .build();
    }

    /**
     * Bind the retry queue to the main exchange under its own routing key
     * (account.debited.retry), so that something wanting to send a
     * message to the "waiting room" can do so explicitly (e.g. a
     * @RabbitListener error handler that nacks/reroutes a message here
     * manually). In this learning module the retry queue is mainly shown
     * so you can observe it in the Management UI; feel free to
     * experiment with routing messages into it yourself.
     */
    @Bean
    public Binding accountDebitedRetryBinding(Queue accountDebitedRetryQueue, TopicExchange bankExchange) {
        return BindingBuilder.bind(accountDebitedRetryQueue)
                .to(bankExchange)
                .with(ACCOUNT_DEBITED_RETRY_ROUTING_KEY);
    }

    // ---------------------------------------------------------------------
    // JSON message conversion (see account-service's RabbitMQConfig for
    // the full explanation of why we prefer JSON over Java serialization).
    // ---------------------------------------------------------------------

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter jsonMessageConverter) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        rabbitTemplate.setMessageConverter(jsonMessageConverter);
        return rabbitTemplate;
    }

    /**
     * RepublishMessageRecoverer
     * =========================
     * This is the glue between Spring AMQP's built-in "listener retry"
     * (configured in application.yml under spring.rabbitmq.listener.simple.
     * retry) and our Dead Letter Queue.
     *
     * Without this bean, once Spring's retry attempts are exhausted for a
     * message, the DEFAULT behaviour is to simply reject the message,
     * which - depending on configuration - can mean it gets discarded
     * forever, or endlessly requeued and immediately retried again
     * (a "poison message loop" that can peg your CPU and fill your logs).
     *
     * By providing a RepublishMessageRecoverer, we tell Spring: "once
     * you've given up retrying a message, don't discard/requeue it -
     * instead, PUBLISH it to our dead-letter-exchange (bank.dlx), so it
     * safely lands in account.debited.dlq for a human to look at later."
     * This is exactly the safety net described above in the big DLQ
     * comment: no failed message is ever silently lost.
     */
    @Bean
    public RepublishMessageRecoverer republishMessageRecoverer(RabbitTemplate rabbitTemplate) {
        return new RepublishMessageRecoverer(rabbitTemplate, DEAD_LETTER_EXCHANGE, ACCOUNT_DEBITED_DLQ_ROUTING_KEY);
    }
}
