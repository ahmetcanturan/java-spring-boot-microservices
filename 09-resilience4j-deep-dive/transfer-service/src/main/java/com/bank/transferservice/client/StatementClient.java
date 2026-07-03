package com.bank.transferservice.client;

import com.bank.transferservice.dto.StatementResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * A declarative HTTP client for statement-service, using Spring Cloud
 * OpenFeign.
 *
 * name = "statement-service" is just a logical label used by
 * Resilience4j/metrics/logging to refer to this client.
 *
 * url = "${statement-service.url}" tells Feign exactly which host and
 * port to call (see application.yml).
 *
 * NOTE: this interface itself has NO Resilience4j annotations. The Rate
 * Limiter annotation is applied one layer up, on the service method
 * that CALLS this client (see TransferOrchestrationService.getStatement).
 */
@FeignClient(name = "statement-service", url = "${statement-service.url}")
public interface StatementClient {

    @GetMapping("/api/statements/{accountId}")
    StatementResponse getStatement(@PathVariable("accountId") String accountId);
}
