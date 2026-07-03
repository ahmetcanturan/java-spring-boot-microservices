package com.bank.loanservice.model;

import java.math.BigDecimal;

/**
 * LoanResponse is the JSON shape that loan-service sends back over HTTP.
 *
 * It looks just like the LoanResponse from module 2, with ONE new field
 * added: servedByPort.
 *
 * WHY servedByPort?
 * We are running TWO instances of loan-service (port 8090 and port
 * 8091), both registered under the same Eureka name "loan-service".
 * When customer-service calls "loan-service" through Feign + the
 * LoadBalancer, it has no idea (and does not need to care) which actual
 * instance answers - Eureka + LoadBalancer pick one for it, spreading
 * requests across both instances over time.
 *
 * By stamping the ACTUAL port this running instance is listening on
 * into every response, a learner calling the endpoint repeatedly can
 * SEE the port number alternate between 8090 and 8091. That alternation
 * is the visible proof that client-side load balancing is really
 * happening, instead of just something we are told is true.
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
