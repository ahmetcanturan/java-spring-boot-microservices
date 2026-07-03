package com.bank.cardservice.controller;

import com.bank.cardservice.model.Card;
import com.bank.cardservice.service.CardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// @RestController = this class handles incoming HTTP requests and
// returns JSON directly (Spring converts our Java objects to JSON for us).
//
// Just like account-service, this can be called either directly on 8094
// or through the gateway on 8080 - card-service does not know or care
// which one happened.
@RestController
public class CardController {

    private final CardService cardService;

    public CardController(CardService cardService) {
        this.cardService = cardService;
    }

    // GET /api/cards/account/{accountId} -> list of cards for that account.
    // Direct call:  curl http://localhost:8094/api/cards/account/1
    // Via gateway:  curl http://localhost:8080/api/cards/account/1
    @GetMapping("/api/cards/account/{accountId}")
    public List<Card> getCardsForAccount(@PathVariable String accountId) {
        return cardService.getCardsForAccount(accountId);
    }
}
