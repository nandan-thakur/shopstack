package com.shopstack.order.api;

import com.shopstack.order.domain.OrderEntity;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderResponse(
        Long id,
        Long userId,
        String productName,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal totalAmount,
        String status,
        Instant createdAt) {

    public static OrderResponse from(OrderEntity order) {
        return new OrderResponse(order.getId(), order.getUserId(), order.getProductName(),
                order.getQuantity(), order.getUnitPrice(), order.getTotalAmount(),
                order.getStatus(), order.getCreatedAt());
    }
}
