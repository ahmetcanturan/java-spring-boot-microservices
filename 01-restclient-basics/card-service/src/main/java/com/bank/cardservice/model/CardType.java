package com.bank.cardservice.model;

// A card can be a DEBIT card (spends money straight from the account)
// or a CREDIT card (borrows money that you pay back later).
public enum CardType {
    DEBIT,
    CREDIT
}
