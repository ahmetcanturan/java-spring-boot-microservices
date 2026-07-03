package com.bank.customerservice.service;

import com.bank.customerservice.client.LoanServiceClient;
import com.bank.customerservice.model.Customer;
import com.bank.customerservice.model.CustomerLoanSummaryResponse;
import com.bank.customerservice.model.LoanResponse;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * LoanSummaryService builds the combined "customer + their loans"
 * response for GET /api/customers/{id}/loan-summary.
 *
 * THIS IS THE MAIN LESSON OF THE MODULE:
 * Look at the line "loanServiceClient.getLoansForCustomer(customerId)"
 * below. It looks exactly like calling a plain local Java method on a
 * class we wrote ourselves - no ".retrieve()", no ".body(...)", no
 * building a URI by hand, no manually choosing an HTTP client. Under
 * the hood, LoanServiceClient is a Feign-generated proxy that turns
 * this one method call into a real outgoing HTTP GET request to
 * loan-service, waits for the response, and turns the returned JSON
 * back into a List<LoanResponse> automatically.
 *
 * Compare this to how module 01's account-service had to manually call
 * card-service using RestClient's .get().uri(...).retrieve().body(...)
 * chain. Feign hides all of that plumbing behind a normal-looking
 * method call.
 *
 * A NOTE ON ERROR HANDLING:
 * If loan-service is down or unreachable, the call below will throw an
 * exception (Feign wraps connection failures in its own exception
 * types). We are not catching anything here on purpose - this module
 * only teaches "what is Feign and how do I declare a client". Handling
 * failures gracefully (timeouts, retries, circuit breakers, fallback
 * responses) is the entire subject of module 03.
 */
@Service
public class LoanSummaryService {

    private final CustomerService customerService;
    private final LoanServiceClient loanServiceClient;

    public LoanSummaryService(CustomerService customerService, LoanServiceClient loanServiceClient) {
        this.customerService = customerService;
        this.loanServiceClient = loanServiceClient;
    }

    /**
     * Builds a CustomerLoanSummaryResponse for the given customer id,
     * or an empty Optional if no such customer exists.
     */
    public Optional<CustomerLoanSummaryResponse> buildLoanSummary(Long customerId) {
        return customerService.findById(customerId)
                .map(customer -> new CustomerLoanSummaryResponse(customer, fetchLoansFor(customer)));
    }

    private List<LoanResponse> fetchLoansFor(Customer customer) {
        // This single line is a real HTTP call to loan-service, even
        // though it reads just like calling a local method. That is
        // the whole point of a declarative HTTP client like Feign.
        return loanServiceClient.getLoansForCustomer(customer.customerId());
    }
}
