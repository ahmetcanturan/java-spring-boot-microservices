package com.bank.customerservice.controller;

import com.bank.customerservice.model.CustomerLoanSummaryResponse;
import com.bank.customerservice.service.LoanSummaryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CustomerController exposes the two REST endpoints a learner will call
 * directly (with curl/browser/Postman) to see Eureka + Feign + load
 * balancing working end to end.
 */
@RestController
public class CustomerController {

    private final LoanSummaryService loanSummaryService;

    public CustomerController(LoanSummaryService loanSummaryService) {
        this.loanSummaryService = loanSummaryService;
    }

    /**
     * GET /api/customers/{id}/loan-summary
     *
     * Returns the customer's own details plus their loans, fetched from
     * loan-service through Eureka + Feign + Spring Cloud LoadBalancer.
     * Look at the "servedByPort" field inside each loan in the response
     * - call this endpoint a few times and you should see it flip
     * between 8090 and 8091.
     */
    @GetMapping("/api/customers/{id}/loan-summary")
    public CustomerLoanSummaryResponse getLoanSummary(@PathVariable("id") Long id) {
        return loanSummaryService.buildSummary(id);
    }

    /**
     * GET /api/customers/{id}/loan-summary/repeat?times=6
     *
     * A convenience endpoint built just for this learning module: it
     * calls loan-service "times" times in a row (default 6) and
     * returns the list of servedByPort values it saw, e.g.:
     *
     *     [8090, 8091, 8090, 8091, 8090, 8091]
     *
     * This gives an immediate, obvious demonstration of client-side
     * load balancing without the learner needing to curl the
     * loan-summary endpoint manually, over and over, to notice the
     * pattern themselves.
     */
    @GetMapping("/api/customers/{id}/loan-summary/repeat")
    public List<Integer> repeatLoanSummaryCalls(@PathVariable("id") Long id,
                                                 @RequestParam(name = "times", defaultValue = "6") int times) {
        return loanSummaryService.repeatCallAndCollectPorts(id, times);
    }
}
