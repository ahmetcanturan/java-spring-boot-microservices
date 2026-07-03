package com.bank.cardservice.service;

import com.bank.cardservice.model.Card;
import com.bank.cardservice.model.CardStatus;
import com.bank.cardservice.model.CardType;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// This class holds our "fake database" of cards.
// We keep it simple on purpose: no database, no JPA. Just a Java Map
// in memory. This lets us focus 100% on learning HTTP calls between
// services, not on database setup.
@Service
public class CardService {

    // Key = accountId, Value = list of cards for that account.
    private final Map<String, List<Card>> cardsByAccountId;

    public CardService() {
        this.cardsByAccountId = new java.util.HashMap<>();

        // Seed data: account "1" has two cards (one debit, one credit).
        cardsByAccountId.put("1", new ArrayList<>(List.of(
                new Card("**** **** **** 1111", CardType.DEBIT, CardStatus.ACTIVE, "1"),
                new Card("**** **** **** 1112", CardType.CREDIT, CardStatus.ACTIVE, "1")
        )));

        // Seed data: account "2" has one blocked debit card.
        cardsByAccountId.put("2", new ArrayList<>(List.of(
                new Card("**** **** **** 2221", CardType.DEBIT, CardStatus.BLOCKED, "2")
        )));

        // Seed data: account "3" has one active credit card.
        cardsByAccountId.put("3", new ArrayList<>(List.of(
                new Card("**** **** **** 3331", CardType.CREDIT, CardStatus.ACTIVE, "3")
        )));

        // Note: account "4" exists in account-service but has NO cards here on purpose.
        // This lets you test the "empty list" case (an account with zero cards).
    }

    // Returns all cards for a given account id.
    // If the account has no cards, we return an empty list (not null,
    // not an error) - this is a friendlier way to say "nothing found".
    public List<Card> getCardsForAccount(String accountId) {
        return cardsByAccountId.getOrDefault(accountId, List.of())
                .stream()
                .collect(Collectors.toList());
    }
}
