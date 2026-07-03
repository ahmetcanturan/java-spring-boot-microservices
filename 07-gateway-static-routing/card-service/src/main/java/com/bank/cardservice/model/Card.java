package com.bank.cardservice.model;

// A simple "Card" object. We use a Java "record" (a compact way to
// declare a class that just holds data) since we don't need to add
// extra behaviour to it.
//
// Notice cardNumber is already MASKED (e.g. "**** **** **** 1111").
// A real bank would never return a full card number over an API like this.
public record Card(
        String cardNumber,   // masked card number, e.g. "**** **** **** 1111"
        CardType cardType,   // DEBIT or CREDIT
        CardStatus status,   // ACTIVE or BLOCKED
        String accountId     // which account this card belongs to
) {
}
