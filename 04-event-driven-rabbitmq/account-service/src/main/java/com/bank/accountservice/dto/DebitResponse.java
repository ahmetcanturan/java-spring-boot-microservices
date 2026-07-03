package com.bank.accountservice.dto;

import java.math.BigDecimal;

/**
 * Response body returned to the caller of POST /api/accounts/{id}/debit.
 * This is the normal, synchronous HTTP response - separate from (and much
 * simpler than) the AccountDebitedEvent we publish to RabbitMQ in the
 * background. The HTTP caller gets this response immediately; it does NOT
 * wait for notification-service to do anything.
 */
public record DebitResponse(String accountId, BigDecimal amount, BigDecimal newBalance) {
}
