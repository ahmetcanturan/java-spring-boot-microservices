package com.bank.customerservice.client;

import com.bank.customerservice.model.LoanResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

/**
 * LoanServiceClient is a Feign client interface - we write only the
 * method signature and annotations, and Spring Cloud OpenFeign
 * generates a real, working HTTP client implementation for us at
 * startup. This is exactly like module 2 (02-openfeign-basics),
 * EXCEPT for one crucial difference: look at the @FeignClient
 * annotation below.
 *
 * MODULE 2 vs MODULE 6 - THE KEY DIFFERENCE
 *
 *   Module 2:
 *       @FeignClient(name = "loan-service", url = "http://localhost:8084")
 *
 *   Module 6 (here):
 *       @FeignClient(name = "loan-service")
 *
 * We removed the "url" attribute entirely! In module 2, Feign HAD to be
 * told the exact address of loan-service, because there was no registry
 * to ask. If loan-service moved to a different port or machine, we
 * would have had to edit this code and redeploy customer-service just
 * to keep working - clearly not scalable.
 *
 * Here, "name" is no longer just a label - it is a lookup key. At
 * startup (and periodically afterward), the Eureka client library asks
 * the Eureka server: "who is currently registered as loan-service?".
 * Eureka answers with the full list of currently healthy instances -
 * in our case, TWO of them: localhost:8090 and localhost:8091.
 *
 * WHAT IS SPRING CLOUD LOADBALANCER'S JOB HERE?
 * Simply knowing "there are 2 instances" is not enough - something has
 * to actually CHOOSE which one gets each individual request. That is
 * Spring Cloud LoadBalancer's job. It sits between Feign and the actual
 * HTTP call, and for every request it picks one instance out of the
 * list Eureka gave it (by default, it round-robins - taking turns
 * between them). This is called CLIENT-SIDE load balancing, because
 * the decision of "which instance handles this call" is made inside
 * customer-service itself (the CLIENT), using data from Eureka - there
 * is no separate load balancer server/process in between like an NGINX
 * box would be.
 *
 * Neither Eureka client nor Spring Cloud LoadBalancer needed any extra
 * code from us here - they activate automatically because both
 * dependencies are on the classpath (see pom.xml) and this
 * @FeignClient has a "name" but no "url".
 */
@FeignClient(name = "loan-service")
public interface LoanServiceClient {

    /**
     * Calls GET /api/loans/customer/{customerId} on whichever
     * loan-service instance the load balancer picks for this
     * particular call (port 8090 or port 8091).
     *
     * Look at LoanResponse.servedByPort in the returned data to see
     * exactly which instance answered.
     */
    @GetMapping("/api/loans/customer/{customerId}")
    List<LoanResponse> getLoansForCustomer(@PathVariable("customerId") Long customerId);
}
