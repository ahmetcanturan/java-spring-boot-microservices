package com.bank.cardservice.model;

// ACTIVE means the card can be used right now.
// BLOCKED means the card was frozen (for example, lost or stolen card).
public enum CardStatus {
    ACTIVE,
    BLOCKED
}
