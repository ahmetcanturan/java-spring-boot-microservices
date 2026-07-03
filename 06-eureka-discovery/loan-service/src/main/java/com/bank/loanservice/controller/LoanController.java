package com.bank.loanservice.controller;

import com.bank.loanservice.model.Loan;
import com.bank.loanservice.model.LoanResponse;
import com.bank.loanservice.service.LoanService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * LoanController is a plain, ordinary Spring MVC REST controller.
 *
 * Just like in module 2, there is nothing Feign-related or Eureka-
 * related in this file. loan-service does not know or care that it is
 * being called through service discovery and load balancing - from its
 * point of view, it is just answering a normal HTTP GET request, the
 * same way it would if you opened this URL in a browser or hit it with
 * curl or Postman.
 *
 * This is an important lesson: Eureka + Feign + LoadBalancer only
 * change how the CALLER (customer-service) finds and talks to this
 * service. The service being called (loan-service) looks completely
 * normal - the only thing it does differently is register itself with
 * Eureka on startup (handled automatically, see LoanServiceApplication).
 */
@RestController
public class LoanController {

    private final LoanService loanService;

    // Spring injects the actual server.port value this running instance
    // was started with (8090 for the first instance, 8091 for the
    // second). We stamp it into every response as "servedByPort", so a
    // learner calling this endpoint repeatedly can see the port number
    // alternate - visible proof that requests are being spread across
    // both instances by the load balancer.
    @Value("${server.port}")
    private int serverPort;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    /**
     * GET /api/loans/customer/{customerId}
     * Returns the list of loans for one customer.
     *
     * This is the exact endpoint that customer-service's Feign client
     * (LoanServiceClient) will call - except now it calls it by the
     * logical name "loan-service" through Eureka, instead of a
     * hardcoded "http://localhost:8084" like in module 2.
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
                        loan.remainingBalance(),
                        serverPort))
                .toList();
    }
}
