package com.bank.loanservice.model;

import java.math.BigDecimal;

/**
 * LoanResponse is the JSON shape that loan-service sends back over HTTP.
 *
 * Note: customer-service has its OWN copy of a class shaped exactly like
 * this one (see LoanResponse in customer-service's model package). That
 * is normal in a microservices world - each service is a separate,
 * independently deployable project, so it keeps its own copy of any DTO
 * (data transfer object) it needs, rather than sharing one Java class
 * across two different Maven modules/services. As long as the JSON
 * field names line up, Jackson (the JSON library Spring uses) can turn
 * the JSON from loan-service into this exact same-looking Java object
 * inside customer-service.
 */
public record LoanResponse(
        Long loanId,
        Long customerId,
        LoanType loanType,
        BigDecimal principalAmount,
        BigDecimal interestRate,
        BigDecimal remainingBalance
) {
}
