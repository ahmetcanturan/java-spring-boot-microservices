package com.bank.customerservice.model;

import java.util.List;

/**
 * CustomerLoanSummaryResponse is the combined response returned by
 * GET /api/customers/{id}/loan-summary.
 *
 * It bundles together:
 *   - customer: the customer's own details (owned by customer-service)
 *   - loans: that same customer's loans (fetched from loan-service
 *            through our Feign client, LoanServiceClient - resolved via
 *            Eureka + load balancing, not a hardcoded address)
 *
 * This is a common microservices pattern: one service "composes" a
 * richer response by combining its own data with data it fetches from
 * another service.
 */
public record CustomerLoanSummaryResponse(
        Customer customer,
        List<LoanResponse> loans
) {
}
