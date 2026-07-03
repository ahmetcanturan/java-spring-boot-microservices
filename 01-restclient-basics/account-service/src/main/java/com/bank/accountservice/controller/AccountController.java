package com.bank.accountservice.controller;

import com.bank.accountservice.client.CardServiceClient;
import com.bank.accountservice.model.Account;
import com.bank.accountservice.model.AccountSummaryResponse;
import com.bank.accountservice.model.Card;
import com.bank.accountservice.service.AccountService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// @RestController = this class handles incoming HTTP requests and
// returns JSON directly (Spring converts our Java objects to JSON for us).
@RestController
public class AccountController {

    private final AccountService accountService;
    private final CardServiceClient cardServiceClient;

    public AccountController(AccountService accountService, CardServiceClient cardServiceClient) {
        this.accountService = accountService;
        this.cardServiceClient = cardServiceClient;
    }

    // GET /api/accounts -> list every account we have.
    // Try it: curl http://localhost:8081/api/accounts
    @GetMapping("/api/accounts")
    public List<Account> getAllAccounts() {
        return accountService.getAllAccounts();
    }

    // GET /api/accounts/{id} -> details for one account.
    // Try it: curl http://localhost:8081/api/accounts/1
    @GetMapping("/api/accounts/{id}")
    public Account getAccountById(@PathVariable("id") String id) {
        return accountService.getAccountById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No account found with id " + id));
    }

    // GET /api/accounts/{id}/summary
    // This is the star of this module! It does TWO things:
    //   1. Looks up the account locally (in this same service).
    //   2. Calls card-service OVER HTTP (using RestClient, through
    //      CardServiceClient) to fetch the cards for this account.
    // Then it combines both pieces of data into one AccountSummaryResponse.
    //
    // Try it: curl http://localhost:8081/api/accounts/1/summary
    //
    // What to look for in the response: you should see the account's own
    // details (owner name, balance, type) AND a "cards" array that actually
    // came from a totally separate application (card-service) running on
    // a different port (8082). That is a real service-to-service call!
    @GetMapping("/api/accounts/{id}/summary")
    public AccountSummaryResponse getAccountSummary(@PathVariable("id") String id) {
        Account account = accountService.getAccountById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No account found with id " + id));

        // This next line is where the real HTTP call to card-service happens.
        // If card-service is down, CardServiceClient already handles the
        // error for us and simply gives back an empty list here instead
        // of blowing up this request.
        List<Card> cards = cardServiceClient.getCardsForAccount(id);

        return new AccountSummaryResponse(account, cards);
    }
}
