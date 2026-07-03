package com.bank.accountservice.model;

import java.util.List;

// This is the COMBINED response we send back from the
// "/api/accounts/{id}/summary" endpoint.
//
// It merges data from TWO different services:
//   1. "account"  -> data that account-service already owns
//   2. "cards"    -> data fetched over HTTP from card-service
//
// This is a very common pattern in microservices: one service acts
// as an "aggregator" and combines data from other services into a
// single, convenient response for the client (for example, a mobile app).
public record AccountSummaryResponse(
        Account account,
        List<Card> cards
) {
}
