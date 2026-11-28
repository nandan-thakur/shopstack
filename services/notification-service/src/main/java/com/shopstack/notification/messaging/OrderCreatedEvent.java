package com.shopstack.notification.messaging;

import java.math.BigDecimal;
import java.time.Instant;

/** Mirror of order-service's event. Events are contracts, not shared classes: each side owns its copy. */
public record OrderCreatedEvent(
        Long orderId,
        Long userId,
        String productName,
        Integer quantity,
        BigDecimal totalAmount,
        Instant occurredAt) {
}
