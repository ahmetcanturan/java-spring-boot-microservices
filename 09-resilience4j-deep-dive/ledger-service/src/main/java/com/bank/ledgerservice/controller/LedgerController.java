package com.bank.ledgerservice.controller;

import com.bank.ledgerservice.dto.LedgerEntryRequest;
import com.bank.ledgerservice.dto.LedgerEntryResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The main "business" endpoint of ledger-service.
 *
 * transfer-service calls POST /api/ledger/entries to record the money
 * movement in the bank's permanent ledger, as the final step of a
 * transfer.
 *
 * ON PURPOSE, this endpoint ALWAYS sleeps for 2 seconds before
 * answering - it NEVER fails and it is NEVER fast. This represents a
 * genuinely heavy backend operation (durable double-entry bookkeeping
 * writes), not a broken dependency. There is nothing to "retry" here
 * and no reason to "open a circuit" - the call always eventually
 * succeeds. The real risk is CONCURRENCY: if too many callers hit this
 * slow endpoint at the same time, they can each tie up one of
 * transfer-service's threads for 2 whole seconds, and enough of that
 * at once could exhaust transfer-service's capacity to do ANYTHING
 * else. That is exactly the problem a Bulkhead (configured in
 * transfer-service) is designed to solve.
 */
@RestController
public class LedgerController {

    private static final Logger log = LoggerFactory.getLogger(LedgerController.class);

    // Just used to log how many ledger postings are happening "at once"
    // from this service's point of view, so you can see load build up
    // in the console while you run the bulkhead demo.
    private final AtomicInteger inFlight = new AtomicInteger(0);

    @PostMapping("/api/ledger/entries")
    public LedgerEntryResponse postEntry(@RequestBody LedgerEntryRequest request) {
        int nowInFlight = inFlight.incrementAndGet();
        try {
            log.info("Posting ledger entry for account {} amount {} ({} ledger calls in flight right now)",
                    request.accountId(), request.amount(), nowInFlight);

            // Always slow - this is the point of this service. Real
            // ledger/accounting writes are heavy (durable disk writes,
            // consistency checks); 2 seconds is an exaggerated but
            // realistic stand-in so you can clearly see the effect.
            Thread.sleep(2000);

            String entryId = "LEDGER-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            log.info("Finished posting ledger entry {} for account {}", entryId, request.accountId());
            return new LedgerEntryResponse(entryId, request.accountId(), request.amount(), "POSTED");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Ledger posting was interrupted", e);
        } finally {
            inFlight.decrementAndGet();
        }
    }
}
