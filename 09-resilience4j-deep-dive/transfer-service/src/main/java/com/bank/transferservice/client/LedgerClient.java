package com.bank.transferservice.client;

import com.bank.transferservice.dto.LedgerEntryRequest;
import com.bank.transferservice.dto.LedgerEntryResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * A declarative HTTP client for ledger-service, using Spring Cloud
 * OpenFeign.
 *
 * name = "ledger-service" is just a logical label used by
 * Resilience4j/metrics/logging to refer to this client.
 *
 * url = "${ledger-service.url}" tells Feign exactly which host and port
 * to call (see application.yml).
 *
 * NOTE: this interface itself has NO Resilience4j annotations. The
 * Bulkhead annotation is applied one layer up, on the service method
 * that CALLS this client (see TransferOrchestrationService.postLedgerEntry).
 */
@FeignClient(name = "ledger-service", url = "${ledger-service.url}")
public interface LedgerClient {

    @PostMapping("/api/ledger/entries")
    LedgerEntryResponse postEntry(@RequestBody LedgerEntryRequest request);
}
