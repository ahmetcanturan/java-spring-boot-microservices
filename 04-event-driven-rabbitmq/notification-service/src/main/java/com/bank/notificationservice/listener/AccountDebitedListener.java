package com.bank.notificationservice.listener;

import com.bank.notificationservice.config.RabbitMQConfig;
import com.bank.notificationservice.event.AccountDebitedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * AccountDebitedListener
 * ======================
 * This is the CONSUMER: a method annotated with @RabbitListener that
 * Spring AMQP automatically calls whenever a new message arrives on
 * account.debited.queue. You never call this method yourself - Spring's
 * listener container is constantly polling/waiting for messages and
 * invokes this method for you, on a background thread pool.
 *
 * Because we registered a Jackson2JsonMessageConverter as our
 * MessageConverter bean, Spring automatically turns the incoming JSON
 * message body back into an AccountDebitedEvent object for us - we don't
 * have to parse any JSON ourselves.
 */
@Component
public class AccountDebitedListener {

    private static final Logger log = LoggerFactory.getLogger(AccountDebitedListener.class);

    /**
     * THE "POISON MESSAGE" TRICK, EXPLAINED:
     * To make retry and DLQ behaviour easy to trigger and observe by
     * hand, we treat amount == 666 as a magic "please simulate a
     * failure" signal. In a real system you would never do this on
     * purpose - failures happen for real reasons (a downstream SMS
     * provider being down, a bug, bad data, etc). But for LEARNING, it is
     * extremely useful to have an easy, repeatable way to force a
     * failure so you can watch retries and the DLQ in action. See the
     * README for the exact curl command that uses this trick.
     */
    private static final BigDecimal POISON_AMOUNT = new BigDecimal("666");

    @RabbitListener(queues = RabbitMQConfig.ACCOUNT_DEBITED_QUEUE)
    public void handleAccountDebited(AccountDebitedEvent event) {
        log.info("Received AccountDebitedEvent: {}", event);

        // Simulate a processing failure for our "poison" test amount.
        // compareTo == 0 is the correct way to check BigDecimal equality
        // by numeric value (equals() would also compare scale, e.g.
        // 666 vs 666.00, which is not what we want here).
        if (event.amount().compareTo(POISON_AMOUNT) == 0) {
            log.error("Simulating a notification failure for event {} (amount = 666, our poison-message trigger)",
                    event.eventId());
            // Throwing here is what makes Spring AMQP's retry/DLQ
            // machinery kick in: the listener container catches this
            // exception, and (per our application.yml retry settings)
            // redelivers the SAME message up to max-attempts times,
            // waiting a bit longer between each attempt. Once attempts
            // are exhausted, our RepublishMessageRecoverer bean (see
            // RabbitMQConfig) publishes the message to the Dead Letter
            // Queue instead of losing it.
            throw new RuntimeException("Simulated notification failure");
        }

        // Normal path: simulate sending an SMS to the customer.
        // In a real service, this is where you'd call an SMS/push
        // notification provider (e.g. Twilio) instead of just logging.
        log.info("Sending SMS: Your account {} was debited by {}, new balance {}",
                event.accountId(), event.amount(), event.newBalance());
    }
}
