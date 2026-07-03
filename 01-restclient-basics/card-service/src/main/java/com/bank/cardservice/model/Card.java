package com.bank.cardservice.model;

// A simple "Card" object.
// We use a Java "record" here because it is a quick way to make a
// small, read-only data holder class. Spring Boot will automatically
// turn this into JSON (like {"cardNumber": "...", "cardType": "DEBIT", ...})
// when we return it from a REST controller.
public record Card(
        String cardNumber,   // masked number, e.g. "**** **** **** 1234" (we never show the real full number)
        CardType cardType,   // DEBIT or CREDIT
        CardStatus status,   // ACTIVE or BLOCKED
        String accountId     // which account this card belongs to
) {
}
