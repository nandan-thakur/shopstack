package com.shopstack.order.saga;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Mock payment step. Declined when the product name contains "decline" (demo switch). */
@Component
public class PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(PaymentGateway.class);

    public String authorize(Long orderId, BigDecimal amount, String productName) {
        if (productName.toLowerCase().contains("decline")) {
            log.warn("saga order {}: payment DECLINED for {}", orderId, amount);
            throw new SagaStepException("payment declined for order " + orderId);
        }
        log.info("saga order {}: payment authorized {}", orderId, amount);
        return "pay-" + orderId;
    }

    /** Compensation: refund a previously authorized payment. */
    public void refund(String paymentId) {
        log.info("saga compensation: refunded {}", paymentId);
    }
}
