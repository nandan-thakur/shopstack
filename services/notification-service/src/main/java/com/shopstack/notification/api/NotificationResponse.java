package com.shopstack.notification.api;

import com.shopstack.notification.domain.Notification;

import java.time.Instant;

public record NotificationResponse(
        String id, Long userId, Long orderId, String channel, String message, Instant sentAt) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getUserId(), n.getOrderId(),
                n.getChannel(), n.getMessage(), n.getSentAt());
    }
}
