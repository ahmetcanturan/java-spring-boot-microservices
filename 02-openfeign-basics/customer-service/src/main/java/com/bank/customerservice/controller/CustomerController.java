package com.bank.customerservice.controller;

import com.bank.customerservice.model.Customer;
import com.bank.customerservice.model.CustomerLoanSummaryResponse;
import com.bank.customerservice.service.CustomerService;
import com.bank.customerservice.service.LoanSummaryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * CustomerController exposes customer-service's REST API.
 *
 * Notice that this controller itself has no idea that Feign is
 * involved at all - it just asks LoanSummaryService for a summary and
 * returns it. All the "call another service" logic is tucked away in
 * LoanSummaryService and LoanServiceClient, which keeps this controller
 * simple and focused on handling HTTP requests/responses.
 */
@RestController
public class CustomerController {

    private final CustomerService customerService;
    private final LoanSummaryService loanSummaryService;

    public CustomerController(CustomerService customerService, LoanSummaryService loanSummaryService) {
        this.customerService = customerService;
        this.loanSummaryService = loanSummaryService;
    }

    /**
     * GET /api/customers/{id}
     * Returns just the customer's own details - no call to loan-service
     * happens here.
     */
    @GetMapping("/api/customers/{id}")
    public ResponseEntity<Customer> getCustomer(@PathVariable("id") Long id) {
        return customerService.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * GET /api/customers/{id}/loan-summary
     * Returns the customer's own details PLUS their loans, fetched from
     * loan-service through our Feign client (LoanServiceClient). This is
     * the endpoint that demonstrates OpenFeign in action.
     */
    @GetMapping("/api/customers/{id}/loan-summary")
    public ResponseEntity<CustomerLoanSummaryResponse> getLoanSummary(@PathVariable("id") Long id) {
        return loanSummaryService.buildLoanSummary(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
