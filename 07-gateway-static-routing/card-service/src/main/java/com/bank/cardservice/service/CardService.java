package com.bank.cardservice.service;

import com.bank.cardservice.model.Card;
import com.bank.cardservice.model.CardStatus;
import com.bank.cardservice.model.CardType;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// This class holds our "fake database" of cards.
// We keep this simple on purpose: no database, no JPA. Just a Java Map
// filled with hardcoded seed data. This module is about learning the
// API Gateway pattern, not persistence.
@Service
public class CardService {

    // Key = accountId, Value = list of cards that belong to that account.
    private final Map<String, List<Card>> cardsByAccountId = new LinkedHashMap<>();

    public CardService() {
        seedData();
    }

    private void seedData() {
        addCard(new Card("**** **** **** 1111", CardType.DEBIT, CardStatus.ACTIVE, "1"));
        addCard(new Card("**** **** **** 1112", CardType.CREDIT, CardStatus.ACTIVE, "1"));
        addCard(new Card("**** **** **** 2221", CardType.DEBIT, CardStatus.ACTIVE, "2"));
        addCard(new Card("**** **** **** 3331", CardType.CREDIT, CardStatus.BLOCKED, "3"));
        // Account "1" ends up with two cards, account "2" and "3" with one each.
        // Any other accountId simply returns an empty list - that is fine,
        // it just means "this account has no cards yet".
    }

    private void addCard(Card card) {
        cardsByAccountId
                .computeIfAbsent(card.accountId(), key -> new ArrayList<>())
                .add(card);
    }

    // Returns every card that belongs to the given accountId.
    // If the account has no cards (or does not exist here at all),
    // we simply return an empty list rather than an error - card-service
    // does not know anything about which accounts really exist, that is
    // account-service's job.
    public List<Card> getCardsForAccount(String accountId) {
        return List.copyOf(cardsByAccountId.getOrDefault(accountId, List.of()));
    }
}
