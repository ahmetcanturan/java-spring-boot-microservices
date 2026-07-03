package com.bank.loanservice.service;

import com.bank.loanservice.model.Loan;
import com.bank.loanservice.model.LoanType;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * LoanService holds our "database" - except it is not a real database,
 * just a plain Java Map living in memory. This keeps the module focused
 * on learning OpenFeign, instead of learning Spring Data / JPA / SQL.
 *
 * Every time the app restarts, this data resets to the same three loans.
 */
@Service
public class LoanService {

    private final Map<Long, Loan> loansById;

    public LoanService() {
        // A few hardcoded loans, spread across three different customers.
        // customerId 1 has two loans, so we can see a list with more
        // than one item when we call the "loans for a customer" endpoint.
        this.loansById = List.of(
                new Loan(101L, 1L, LoanType.PERSONAL,
                        new BigDecimal("5000.00"), new BigDecimal("12.5"), new BigDecimal("3200.00")),
                new Loan(102L, 1L, LoanType.AUTO,
                        new BigDecimal("18000.00"), new BigDecimal("7.9"), new BigDecimal("11450.00")),
                new Loan(103L, 2L, LoanType.MORTGAGE,
                        new BigDecimal("250000.00"), new BigDecimal("4.2"), new BigDecimal("231000.00"))
        ).stream().collect(Collectors.toMap(Loan::loanId, loan -> loan));
    }

    /**
     * Returns every loan that belongs to the given customer.
     * If the customer has no loans, this returns an empty list
     * (not null, and not an error) - that keeps the caller's code simple.
     */
    public List<Loan> findLoansForCustomer(Long customerId) {
        return loansById.values().stream()
                .filter(loan -> loan.customerId().equals(customerId))
                .collect(Collectors.toList());
    }
}
