package com.shopstack.order.saga;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Mock inventory step. Fails when the product name contains "oos" (out of stock, demo switch). */
@Component
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    public String reserve(Long orderId, String productName, int quantity) {
        if (productName.toLowerCase().contains("oos")) {
            log.warn("saga order {}: NO STOCK for {}", orderId, productName);
            throw new SagaStepException("out of stock: " + productName);
        }
        log.info("saga order {}: reserved {} x {}", orderId, quantity, productName);
        return "rsv-" + orderId;
    }

    /** Compensation: release a reservation. */
    public void release(String reservationId) {
        log.info("saga compensation: released {}", reservationId);
    }
}
