package com.bank.accountservice.service;

import com.bank.accountservice.model.Account;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// This class holds our "fake database" of accounts.
// We keep this simple on purpose: no database, no JPA. Just a Java Map
// filled with hardcoded seed data. This module is about learning the
// API Gateway pattern, not persistence.
@Service
public class AccountService {

    // Key = accountId, Value = the Account itself.
    // We use LinkedHashMap so accounts come back in the order we added them.
    private final Map<String, Account> accountsById = new LinkedHashMap<>();

    public AccountService() {
        seedData();
    }

    private void seedData() {
        addAccount(new Account("1", "Alice Johnson", new BigDecimal("2500.00")));
        addAccount(new Account("2", "Bob Smith", new BigDecimal("10450.75")));
        addAccount(new Account("3", "Carla Diaz", new BigDecimal("780.20")));
    }

    private void addAccount(Account account) {
        accountsById.put(account.accountId(), account);
    }

    // Returns every account we know about.
    public List<Account> getAllAccounts() {
        return List.copyOf(accountsById.values());
    }

    // Returns one account by id, wrapped in an Optional.
    // Optional.empty() means "no account found with this id" -
    // the controller decides how to turn that into an HTTP response (404).
    public Optional<Account> getAccountById(String accountId) {
        return Optional.ofNullable(accountsById.get(accountId));
    }
}
