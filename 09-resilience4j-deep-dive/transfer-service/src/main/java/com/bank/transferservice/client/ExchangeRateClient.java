package com.bank.transferservice.client;

import com.bank.transferservice.dto.ExchangeRateResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * A declarative HTTP client for exchange-rate-service, using Spring
 * Cloud OpenFeign - the same technique from module 02 and module 03.
 *
 * name = "exchange-rate-service" is just a logical label used by
 * Resilience4j/metrics/logging to refer to this client.
 *
 * url = "${exchange-rate-service.url}" tells Feign exactly which host and
 * port to call (see application.yml). No Eureka/service discovery in
 * this module - we keep it focused purely on resilience.
 *
 * NOTE: this interface itself has NO Resilience4j annotations. Feign
 * clients are kept "thin" - the Retry / Circuit Breaker annotations are
 * applied one layer up, on the service method that CALLS this client
 * (see TransferOrchestrationService.getExchangeRate).
 */
@FeignClient(name = "exchange-rate-service", url = "${exchange-rate-service.url}")
public interface ExchangeRateClient {

    @GetMapping("/api/exchange-rate")
    ExchangeRateResponse getExchangeRate(@RequestParam("from") String from, @RequestParam("to") String to);
}
