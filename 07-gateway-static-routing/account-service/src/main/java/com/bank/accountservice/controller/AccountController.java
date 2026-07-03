package com.bank.accountservice.controller;

import com.bank.accountservice.model.Account;
import com.bank.accountservice.service.AccountService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// @RestController = this class handles incoming HTTP requests and
// returns JSON directly (Spring converts our Java objects to JSON for us).
//
// IMPORTANT for this module: these endpoints can be called in TWO ways:
//   1. Directly: curl http://localhost:8093/api/accounts/1
//   2. Through the gateway: curl http://localhost:8080/api/accounts/1
// Both return the exact same data, because the gateway is just forwarding
// the request to this exact same controller. account-service itself has
// no idea whether a request came directly or via the gateway.
@RestController
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    // GET /api/accounts -> list every account we have.
    // Direct call:  curl http://localhost:8093/api/accounts
    // Via gateway:  curl http://localhost:8080/api/accounts
    @GetMapping("/api/accounts")
    public List<Account> getAllAccounts() {
        return accountService.getAllAccounts();
    }

    // GET /api/accounts/{id} -> details for one account.
    // Direct call:  curl http://localhost:8093/api/accounts/1
    // Via gateway:  curl http://localhost:8080/api/accounts/1
    @GetMapping("/api/accounts/{id}")
    public Account getAccountById(@PathVariable String id) {
        return accountService.getAccountById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No account found with id " + id));
    }
}
