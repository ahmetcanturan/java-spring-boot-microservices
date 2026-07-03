package com.bank.customerservice.service;

import com.bank.customerservice.client.LoanServiceClient;
import com.bank.customerservice.model.Customer;
import com.bank.customerservice.model.CustomerLoanSummaryResponse;
import com.bank.customerservice.model.LoanResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * LoanSummaryService combines customer-service's own local data
 * (Customer) with data fetched from loan-service (LoanResponse) through
 * our Feign client - the same "composition" pattern as module 2.
 *
 * The interesting part in THIS module is not the Java code here (it
 * barely changed from module 2) - it is WHERE the loanServiceClient
 * call actually goes. Every call to loanServiceClient.getLoansForCustomer(...)
 * is silently resolved by Eureka + Spring Cloud LoadBalancer to either
 * the 8090 or the 8091 instance of loan-service. This class does not
 * know or care which one - and that not-knowing/not-caring is exactly
 * the benefit service discovery gives us.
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
     * Builds the combined customer + loans response for one customer.
     * Throws NoSuchElementException if the customer id is unknown -
     * good enough for a learning module; a production service would
     * likely map this to a proper 404 response.
     */
    public CustomerLoanSummaryResponse buildSummary(Long customerId) {
        Customer customer = customerService.findById(customerId)
                .orElseThrow(() -> new NoSuchElementException("No customer found with id " + customerId));

        List<LoanResponse> loans = loanServiceClient.getLoansForCustomer(customerId);

        return new CustomerLoanSummaryResponse(customer, loans);
    }

    /**
     * Calls loan-service "times" times in a row and collects the
     * servedByPort value seen on each call.
     *
     * This exists purely as a teaching shortcut: instead of a learner
     * having to manually curl the loan-summary endpoint six separate
     * times to notice the port number alternating, this method does
     * all six calls in a tight loop and hands back the raw list of
     * ports it saw - for example [8090, 8091, 8090, 8091, 8090, 8091].
     * Seeing both port numbers appear is direct, visible proof that
     * Spring Cloud LoadBalancer is spreading requests across both
     * registered loan-service instances.
     */
    public List<Integer> repeatCallAndCollectPorts(Long customerId, int times) {
        List<Integer> portsSeen = new ArrayList<>();
        for (int i = 0; i < times; i++) {
            List<LoanResponse> loans = loanServiceClient.getLoansForCustomer(customerId);
            // A customer might have zero loans; guard against that so
            // this demo loop never throws just because of empty data.
            if (!loans.isEmpty()) {
                portsSeen.add(loans.get(0).servedByPort());
            }
        }
        return portsSeen;
    }
}
