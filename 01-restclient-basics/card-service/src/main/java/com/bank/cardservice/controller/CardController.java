package com.bank.cardservice.controller;

import com.bank.cardservice.model.Card;
import com.bank.cardservice.service.CardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// @RestController tells Spring: "the methods in this class handle
// incoming HTTP requests, and their return values should be
// converted straight to JSON in the HTTP response body."
@RestController
public class CardController {

    private final CardService cardService;

    public CardController(CardService cardService) {
        this.cardService = cardService;
    }

    // This is the endpoint that account-service will call using RestClient.
    //
    // Example: GET http://localhost:8082/api/cards/account/1
    // Returns: a JSON array of cards that belong to account "1".
    //
    // If the account has no cards, this simply returns an empty JSON array "[]",
    // with HTTP 200 OK - not an error. Keeping "no cards" as a normal, valid
    // result (instead of throwing an error) makes life easier for the caller.
    @GetMapping("/api/cards/account/{accountId}")
    public List<Card> getCardsForAccount(@PathVariable("accountId") String accountId) {
        return cardService.getCardsForAccount(accountId);
    }
}
