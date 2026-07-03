package com.bank.customerservice.model;

import java.math.BigDecimal;

/**
 * LoanResponse describes the JSON shape that loan-service sends back
 * over HTTP for one loan.
 *
 * This class lives in customer-service purely so our Feign client
 * (LoanServiceClient) has a Java type to deserialize the JSON response
 * into. Notice its fields match loan-service's own LoanResponse record
 * field-for-field - including servedByPort, the extra field loan-
 * service adds so we can see WHICH instance (port 8090 or 8091)
 * actually answered a given request. That is what lets Jackson (the
 * JSON library) turn the JSON coming from loan-service into this exact
 * object here, with zero manual parsing code.
 */
public record LoanResponse(
        Long loanId,
        Long customerId,
        LoanType loanType,
        BigDecimal principalAmount,
        BigDecimal interestRate,
        BigDecimal remainingBalance,
        int servedByPort
) {
}
