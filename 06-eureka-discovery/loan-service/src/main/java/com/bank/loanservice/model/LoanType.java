package com.bank.loanservice.model;

/**
 * The different kinds of loans this bank offers.
 *
 * Using an enum here (instead of a plain String) means the compiler
 * stops us from typing something invalid like "PERSONNEL" by mistake.
 */
public enum LoanType {
    PERSONAL,
    AUTO,
    MORTGAGE
}
