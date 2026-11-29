package com.shopstack.order.messaging;

import java.math.BigDecimal;
import java.time.Instant;

/** Published to topic order.events when an order is confirmed. Consumers own their own copy of this contract. */
public record OrderCreatedEvent(
        Long orderId,
        Long userId,
        String productName,
        Integer quantity,
        BigDecimal totalAmount,
        Instant occurredAt) {
}
