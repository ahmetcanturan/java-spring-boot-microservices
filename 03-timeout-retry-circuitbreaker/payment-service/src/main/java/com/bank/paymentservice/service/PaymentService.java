package com.bank.paymentservice.service;

import com.bank.paymentservice.dto.FraudCheckResponse;
import com.bank.paymentservice.dto.PaymentRequest;
import com.bank.paymentservice.dto.PaymentResponse;
import com.bank.paymentservice.dto.PaymentStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Orchestrates a payment: calls fraud-check-service (through
 * FraudCheckGateway) and then decides APPROVED / REJECTED /
 * MANUAL_REVIEW_REQUIRED based on the result.
 *
 * This class deliberately has NO Resilience4j annotations of its own -
 * all the timeout/retry/circuit breaker logic lives in FraudCheckGateway,
 * a separate Spring bean. See FraudCheckGateway's class comment for why
 * that separation matters (Spring AOP proxies only kick in on calls that
 * come from OUTSIDE the annotated bean).
 */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final FraudCheckGateway fraudCheckGateway;

    public PaymentService(FraudCheckGateway fraudCheckGateway) {
        this.fraudCheckGateway = fraudCheckGateway;
    }

    public PaymentResponse processPayment(PaymentRequest request) {
        String paymentId = "PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        // .join() blocks this thread until the async result (or fallback)
        // is ready. That is fine here since our controller is a normal,
        // blocking Spring MVC controller (like modules 01 and 02).
        FraudCheckResponse fraudCheckResponse = fraudCheckGateway.checkForFraudAsync(request).join();

        // riskScore == FALLBACK_RISK_SCORE is our marker that this result
        // came from FraudCheckGateway.fraudCheckFallback(...), NOT from a
        // real answer given by fraud-check-service. In that case we must
        // NOT treat the payment as safely "APPROVED" - we honestly don't
        // know! Instead we flag it for a human to check manually.
        if (fraudCheckResponse.riskScore() == FraudCheckGateway.FALLBACK_RISK_SCORE) {
            log.warn("Payment {} -> MANUAL_REVIEW_REQUIRED - {}", paymentId, fraudCheckResponse.reason());
            return new PaymentResponse(paymentId, PaymentStatus.MANUAL_REVIEW_REQUIRED, fraudCheckResponse.reason());
        }

        if (fraudCheckResponse.suspicious()) {
            log.info("Payment {} REJECTED - fraud check flagged it: {}", paymentId, fraudCheckResponse.reason());
            return new PaymentResponse(paymentId, PaymentStatus.REJECTED, fraudCheckResponse.reason());
        }

        log.info("Payment {} APPROVED - fraud check passed: {}", paymentId, fraudCheckResponse.reason());
        return new PaymentResponse(paymentId, PaymentStatus.APPROVED, fraudCheckResponse.reason());
    }
}
