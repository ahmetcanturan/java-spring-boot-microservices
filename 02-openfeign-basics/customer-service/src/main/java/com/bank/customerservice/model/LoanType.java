package com.bank.customerservice.model;

/**
 * The different kinds of loans this bank offers.
 *
 * This is a copy of the same enum that lives in loan-service. Each
 * service keeps its own copy because they are separate, independently
 * deployable projects (see the comment on LoanResponse for more on why
 * services duplicate small DTOs/enums like this instead of sharing one
 * Java class).
 */
public enum LoanType {
    PERSONAL,
    AUTO,
    MORTGAGE
}
