package com.bank.accountservice.controller;

import com.bank.accountservice.model.Account;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

// GET /api/accounts/{id} - returns account details.
//
// IMPORTANT: This service does NOT check any JWT itself! It simply
// trusts that if a request arrives here, it already passed through
// api-gateway's AuthenticationGatewayFilterFactory, which rejected any
// request without a valid token BEFORE it ever got this far.
//
// This is the "authenticate once at the edge, trust it downstream"
// pattern: instead of every single microservice re-implementing "is this
// JWT valid?" logic, ONE place (the gateway) does it, and everything
// behind the gateway can simply assume the request is already
// authenticated. It's simpler to build and easier to keep consistent
// across many services.
//
// The gateway also forwards an "X-Authenticated-User" header containing
// the username it extracted from the JWT. This controller reads that
// header just to prove the pattern works end-to-end (in a bigger, real
// app, you might use this header to check "is this the account OWNER
// asking?", log an audit trail, etc). We don't do anything fancy with it
// here - it's just printed into the response so you can see it arrive.
@RestController
public class AccountController {

    // A tiny "fake database" - just a Map held in memory. Restarting this
    // app resets it back to these two starter accounts. No real database
    // is used anywhere in this learning module.
    private final Map<Long, Account> accounts = Map.of(
            1L, new Account(1L, "Alice Johnson", 15234.50),
            2L, new Account(2L, "Bob Smith", 4899.10)
    );

    @GetMapping("/api/accounts/{id}")
    public ResponseEntity<?> getAccount(
            @PathVariable Long id,
            // "required = false" because this header will be missing if you
            // call account-service DIRECTLY (bypassing the gateway) - useful
            // while learning/debugging, but in a real system you'd usually
            // lock account-service down so it is ONLY reachable through the
            // gateway (e.g. via network rules), since this header is not
            // guaranteed to be present otherwise.
            @RequestHeader(value = "X-Authenticated-User", required = false) String authenticatedUser) {

        Account account = accounts.get(id);
        if (account == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(Map.of(
                "accountId", account.accountId(),
                "ownerName", account.ownerName(),
                "balance", account.balance(),
                // Shows who the gateway said made this request. If you call
                // account-service directly (not through the gateway), this
                // will be null, since nothing set that header.
                "requestedBy", authenticatedUser == null ? "unknown (no gateway header present)" : authenticatedUser
        ));
    }
}
