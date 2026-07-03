package com.bank.accountservice.dto;

import java.math.BigDecimal;

/**
 * Request body for POST /api/accounts/{id}/debit.
 *
 * Example JSON body: { "amount": 100.00 }
 *
 * TIP FOR TESTING THIS MODULE: if you send amount = 666, the
 * notification-service will deliberately pretend to fail when it
 * receives the resulting event. That is our "poison message" trick for
 * hands-on testing retry and DLQ behaviour - see the README.
 */
public record DebitRequest(BigDecimal amount) {
}
