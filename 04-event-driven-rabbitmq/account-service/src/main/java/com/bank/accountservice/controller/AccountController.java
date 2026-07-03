package com.bank.accountservice.controller;

import com.bank.accountservice.dto.DebitRequest;
import com.bank.accountservice.dto.DebitResponse;
import com.bank.accountservice.service.AccountService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/**
 * AccountController
 * ==================
 * A plain, synchronous REST endpoint - just like the ones from modules
 * 01-03. The asynchronous, event-driven part happens BEHIND this
 * endpoint (inside AccountService), not instead of it. In real systems
 * it is common to combine both styles: a normal HTTP API for clients to
 * call, which then fans out an event for other interested services.
 */
@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    /**
     * POST /api/accounts/{id}/debit
     * Body: { "amount": 100.00 }
     *
     * Simulates debiting an account, then publishes an AccountDebitedEvent
     * to RabbitMQ in the background. The HTTP response below is returned
     * immediately and does NOT wait for notification-service to do
     * anything with the event.
     *
     * TIP: send amount = 666 to trigger the "poison message" demo in
     * notification-service (see the README for the full retry/DLQ
     * walkthrough).
     */
    @PostMapping("/{id}/debit")
    public DebitResponse debit(@PathVariable("id") String accountId, @RequestBody DebitRequest request) {
        BigDecimal newBalance = accountService.debit(accountId, request.amount());
        return new DebitResponse(accountId, request.amount(), newBalance);
    }
}
