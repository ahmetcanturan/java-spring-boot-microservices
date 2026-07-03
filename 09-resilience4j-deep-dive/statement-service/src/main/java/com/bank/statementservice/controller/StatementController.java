package com.bank.statementservice.controller;

import com.bank.statementservice.dto.StatementResponse;
import com.bank.statementservice.dto.TransactionEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * The main "business" endpoint of statement-service.
 *
 * transfer-service (or any other caller) hits GET /api/statements/{accountId}
 * to fetch a customer's recent transaction history, e.g. to show it in a
 * mobile banking app or to include it in a transfer confirmation.
 *
 * This endpoint is deliberately FAST and RELIABLE - it never sleeps and
 * never throws an error. Imagine, though, that behind the scenes this
 * data really comes from a big, shared, slow-to-scale reporting
 * database/data warehouse used across the whole bank. Even though each
 * individual call here is cheap, that reporting store can only handle a
 * limited number of QUERIES PER SECOND before it falls over or you
 * blow through a paid usage quota. That's a rate limit problem, not a
 * "some calls are slow" or "some calls fail" problem - which is exactly
 * why Rate Limiter (not Retry, Circuit Breaker or Bulkhead) is the right
 * tool, and it is configured over in transfer-service.
 */
@RestController
public class StatementController {

    private static final Logger log = LoggerFactory.getLogger(StatementController.class);

    @GetMapping("/api/statements/{accountId}")
    public StatementResponse getStatement(@PathVariable String accountId) {
        log.info("Fetching statement for account {}", accountId);

        // Fixed, fake transaction history - good enough for this demo,
        // no need for a real database.
        List<TransactionEntry> transactions = List.of(
                new TransactionEntry("TXN-1001", "Grocery store", -54.20),
                new TransactionEntry("TXN-1002", "Salary deposit", 2500.00),
                new TransactionEntry("TXN-1003", "Electric bill", -88.13),
                new TransactionEntry("TXN-1004", "Coffee shop", -4.75),
                new TransactionEntry("TXN-1005", "Online transfer received", 150.00)
        );

        return new StatementResponse(accountId, transactions);
    }
}
