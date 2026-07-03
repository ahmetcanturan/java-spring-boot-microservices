package com.bank.customerservice.client;

import com.bank.customerservice.model.LoanResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

/**
 * LoanServiceClient - this interface IS the whole point of this module.
 *
 * WHAT IS OPENFEIGN?
 * OpenFeign is a "declarative" HTTP client. That means: instead of
 * writing code that builds an HTTP request step by step (like module 01
 * did with RestClient: restClient.get().uri(...).retrieve().body(...)),
 * you just write a plain Java interface and annotate its method the
 * exact same way you would annotate a Spring MVC @RestController method.
 * Spring Cloud OpenFeign reads those annotations at startup and
 * generates a real, working class behind the scenes that implements
 * this interface by making actual HTTP calls. You never write that
 * implementation yourself - Spring does it for you.
 *
 * COMPARE THIS TO MODULE 01 (RestClient):
 * In module 01, calling card-service looked something like:
 *
 *   cardServiceRestClient.get()
 *       .uri("/api/cards/customer/{id}", customerId)
 *       .retrieve()
 *       .body(new ParameterizedTypeReference<List<CardResponse>>() {});
 *
 * With Feign, you never write that chain at all. You only declare
 * WHAT the call looks like (an interface + annotations), and later,
 * calling it from a @Service class looks exactly like calling a normal
 * local Java method - see LoanSummaryService, where we just write
 * "loanServiceClient.getLoansForCustomer(customerId)" as if
 * LoanServiceClient were an ordinary class we wrote ourselves.
 *
 * WHY DOES @FeignClient HAVE A "url" HERE?
 * Normally, in a full microservices setup, Feign finds other services
 * by their logical NAME (like "loan-service") using a service registry
 * such as Eureka - so you would write:
 *     @FeignClient(name = "loan-service")
 * and Feign would automatically look up loan-service's actual host and
 * port. But this course has not introduced Eureka yet (that comes in
 * module 06 - Eureka Discovery). Until then, we have no way to "look
 * up" loan-service, so we give Feign a hardcoded/static url instead,
 * read from application.yml (see loan-service.url). Once Eureka is
 * added in a later module, this "url" attribute can simply be removed,
 * and the "name" attribute alone will be enough for Feign to find
 * loan-service automatically.
 *
 * WHAT HAPPENS IF loan-service IS DOWN?
 * If loan-service is not running (or is unreachable), calling any
 * method on this interface will throw an exception (for example, a
 * feign.RetryableException wrapping a connection refused error). Right
 * now, we do NOT handle that here on purpose - this module is only
 * about learning what Feign is and how to declare a client. Proper
 * handling of failures - retries, timeouts, and circuit breakers (so a
 * slow/broken loan-service does not also break customer-service) - is
 * the whole topic of module 03.
 */
@FeignClient(name = "loan-service", url = "${loan-service.url}")
public interface LoanServiceClient {

    /**
     * Calls GET /api/loans/customer/{customerId} on loan-service.
     *
     * Notice this method is annotated exactly like a Spring MVC
     * controller method (@GetMapping, @PathVariable). That is the
     * "declarative" part of OpenFeign: you describe the HTTP call using
     * familiar Spring MVC annotations, and Feign turns that description
     * into a real outgoing HTTP request whenever this method is called.
     */
    @GetMapping("/api/loans/customer/{customerId}")
    List<LoanResponse> getLoansForCustomer(@PathVariable("customerId") Long customerId);
}
