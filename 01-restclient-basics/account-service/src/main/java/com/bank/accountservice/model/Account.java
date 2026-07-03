package com.bank.accountservice.model;

import java.math.BigDecimal;

// A simple "Account" object. We use a Java "record" (a compact way to
// declare a class that just holds data) since we don't need to add
// extra behaviour to it.
public record Account(
        String accountId,     // unique id of the account, e.g. "1"
        String ownerName,     // name of the person who owns the account
        BigDecimal balance,   // current balance of money in the account
        AccountType accountType // CHECKING or SAVINGS
) {
}
