package com.bank.accountservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQConfig
 * ==============
 * This class sets up the RabbitMQ "topology" that account-service needs:
 * the exchange, the queue, and the binding that connects them. It also
 * configures HOW messages are converted to bytes on the wire (JSON).
 *
 * ---------------------------------------------------------------------
 * A QUICK GLOSSARY (read this before the code below):
 *
 * EXCHANGE
 *   Think of an exchange as a "post office sorting room." A publisher
 *   never sends a message directly to a queue - it always sends it to
 *   an EXCHANGE, along with a "routing key" (see below). The exchange's
 *   job is to look at the routing key and decide which queue(s), if any,
 *   should receive a copy of the message. This extra layer of indirection
 *   is what lets you add new consumers later (e.g. a future
 *   "fraud-detection-service" that also wants to see debit events)
 *   WITHOUT changing anything in account-service - you would just add a
 *   new queue and bind it to the same exchange with the same routing key.
 *
 *   We use a "topic exchange" here (TopicExchange), which routes messages
 *   based on pattern-matching the routing key (e.g. "account.*" would
 *   match "account.debited" and "account.credited"). We only use one
 *   exact routing key in this module, but a topic exchange is a common,
 *   flexible default choice in real systems.
 *
 * ROUTING KEY
 *   A short label attached to a message when it's published, e.g.
 *   "account.debited". The exchange uses this label to decide where the
 *   message should go, based on the BINDINGS that exist (see below).
 *   It's a bit like the subject line on an envelope that a sorting room
 *   worker reads to decide which mailbox to put it in.
 *
 * QUEUE
 *   A queue is where messages actually wait to be picked up by a
 *   consumer. Unlike an exchange, a queue really does store messages
 *   (in memory and/or on disk) until a consumer acknowledges having
 *   processed them. Multiple consumers can read from the same queue
 *   (RabbitMQ will share the work between them), but each individual
 *   message is normally handled by only one consumer.
 *
 * BINDING
 *   A binding is the rule that connects an exchange to a queue, using a
 *   routing key (or pattern). "Deliver any message sent to bank.exchange
 *   with routing key account.debited into the account.debited.queue" is
 *   an example of a binding - exactly what we set up below.
 *
 * PUBLISH
 *   "Publishing" simply means sending a message to an exchange. It is a
 *   fire-and-forget action from the caller's point of view: account-
 *   service calls rabbitTemplate.convertAndSend(...) and immediately
 *   moves on. It does NOT wait for notification-service to receive or
 *   process anything. That is the essence of asynchronous, event-driven
 *   communication, as opposed to the synchronous HTTP calls from earlier
 *   modules where the caller blocks until it gets a response.
 * ---------------------------------------------------------------------
 */
@Configuration
public class RabbitMQConfig {

    /** Name of our topic exchange - the "sorting room" for bank events. */
    public static final String BANK_EXCHANGE = "bank.exchange";

    /** Name of the queue where "account debited" events land. */
    public static final String ACCOUNT_DEBITED_QUEUE = "account.debited.queue";

    /** Routing key used when publishing an "account debited" event. */
    public static final String ACCOUNT_DEBITED_ROUTING_KEY = "account.debited";

    /**
     * Declare the topic exchange.
     * durable(true) means it survives a RabbitMQ broker restart (it is
     * saved to disk, not just kept in memory) - normal for real systems.
     */
    @Bean
    public TopicExchange bankExchange() {
        return new TopicExchange(BANK_EXCHANGE, true, false);
    }

    /**
     * Declare the queue that notification-service will consume from.
     * durable(true) again means "survives a broker restart."
     */
    @Bean
    public Queue accountDebitedQueue() {
        return new Queue(ACCOUNT_DEBITED_QUEUE, true);
    }

    /**
     * Bind the queue to the exchange using our routing key. Without this
     * binding, the exchange would have nowhere to send messages published
     * with routing key "account.debited" and they would simply be
     * dropped (topic/direct exchanges discard unroutable messages unless
     * configured otherwise).
     */
    @Bean
    public Binding accountDebitedBinding(Queue accountDebitedQueue, TopicExchange bankExchange) {
        return BindingBuilder.bind(accountDebitedQueue)
                .to(bankExchange)
                .with(ACCOUNT_DEBITED_ROUTING_KEY);
    }

    /**
     * Tell Spring AMQP to convert messages to/from JSON using Jackson,
     * instead of Java's default serialization mechanism.
     *
     * Why this matters: Java's default serialization turns an object into
     * a Java-specific binary blob that only another Java program (with
     * the exact same class on its classpath) can read back. That is a bad
     * fit for a message broker, where the whole point is that different
     * services - maybe even written in different languages - might want
     * to read the same message. JSON is plain text, documented, and
     * readable by virtually every programming language and even by a
     * human looking at the RabbitMQ Management UI. That is why we always
     * prefer JSON (or another language-neutral format like Avro/Protobuf)
     * for messages that cross service boundaries.
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /**
     * RabbitTemplate is the class we actually use to PUBLISH messages
     * (see AccountService). We wire it up here so it uses our JSON
     * message converter instead of the default one.
     */
    @Bean
    public RabbitTemplate rabbitTemplate(
            org.springframework.amqp.rabbit.connection.ConnectionFactory connectionFactory,
            MessageConverter jsonMessageConverter) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        rabbitTemplate.setMessageConverter(jsonMessageConverter);
        return rabbitTemplate;
    }
}
