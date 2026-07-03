package com.bank.paymentservice.client;

import com.bank.paymentservice.dto.FraudCheckRequest;
import com.bank.paymentservice.dto.FraudCheckResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * A declarative HTTP client for fraud-check-service, using Spring Cloud
 * OpenFeign - exactly the same technique you learned in module 02. We
 * just declare an interface describing the remote endpoint, and Spring
 * generates a working implementation for us at startup; no manual HTTP
 * call code needed.
 *
 * name = "fraud-check-service" is just a logical label used by
 * Resilience4j/metrics/logging to refer to this client.
 *
 * url = "${fraud-check-service.url}" tells Feign exactly which host and
 * port to call (see application.yml). In later modules (service
 * discovery with Eureka) you will remove this and let Spring Cloud find
 * the address automatically - but for this intro module, a fixed URL
 * keeps things simple and focused on timeout/retry/circuit breaker.
 *
 * NOTE: This interface itself has NO Resilience4j annotations on it.
 * Feign clients are usually kept as a "thin" description of the remote
 * API. The timeout/retry/circuit breaker annotations are applied one
 * layer up, on the service method that CALLS this client (see
 * PaymentService.checkForFraud) - that is a common and recommended
 * pattern, because it keeps resilience concerns separate from "what
 * HTTP call am I making".
 */
@FeignClient(name = "fraud-check-service", url = "${fraud-check-service.url}")
public interface FraudCheckClient {

    @PostMapping("/api/fraud-check")
    FraudCheckResponse checkForFraud(@RequestBody FraudCheckRequest request);
}
