package com.bank.accountservice.model;

// Simple, plain data holder for account details. No database involved -
// see AccountController for the in-memory "fake database" (a Map) that
// this class's instances live in.
public record Account(Long accountId, String ownerName, double balance) {
}
