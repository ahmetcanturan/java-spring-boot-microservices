package com.bank.loanservice.model;

import java.math.BigDecimal;

/**
 * Loan is our simple in-memory data model. There is no database in this
 * module - we keep a small hardcoded list of loans in LoanService, just
 * so we have something real to return from the REST endpoint.
 *
 * This is a Java "record": a compact way to write a class that only
 * holds data. Java automatically generates the constructor, getters
 * (like loanId() instead of getLoanId()), equals(), hashCode() and
 * toString() for us.
 */
public record Loan(
        Long loanId,
        Long customerId,
        LoanType loanType,
        BigDecimal principalAmount,
        BigDecimal interestRate,
        BigDecimal remainingBalance
) {
}
