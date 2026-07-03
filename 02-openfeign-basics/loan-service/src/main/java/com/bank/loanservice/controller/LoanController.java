package com.bank.loanservice.controller;

import com.bank.loanservice.model.Loan;
import com.bank.loanservice.model.LoanResponse;
import com.bank.loanservice.service.LoanService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * LoanController is a plain, ordinary Spring MVC REST controller.
 *
 * There is nothing Feign-related in this file at all! loan-service does
 * not know or care that it is being called by a Feign client. From its
 * point of view, it is just answering a normal HTTP GET request, the
 * exact same way it would if you opened this URL in a browser or hit it
 * with curl or Postman.
 *
 * This is an important lesson: Feign only changes how the CALLER
 * (customer-service) talks to a service. The service being called
 * (loan-service) looks completely normal.
 */
@RestController
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    /**
     * GET /api/loans/customer/{customerId}
     * Returns the list of loans for one customer.
     *
     * This is the exact endpoint that customer-service's Feign client
     * (LoanServiceClient) will call.
     */
    @GetMapping("/api/loans/customer/{customerId}")
    public List<LoanResponse> getLoansForCustomer(@PathVariable("customerId") Long customerId) {
        return loanService.findLoansForCustomer(customerId).stream()
                .map(loan -> new LoanResponse(
                        loan.loanId(),
                        loan.customerId(),
                        loan.loanType(),
                        loan.principalAmount(),
                        loan.interestRate(),
                        loan.remainingBalance()))
                .toList();
    }
}
