package com.shopstack.notification.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("notifications")
@CompoundIndex(name = "uk_order_channel", def = "{'orderId': 1, 'channel': 1}", unique = true)
public class Notification {

    @Id
    private String id;

    private Long userId;

    private Long orderId;

    private String channel = "EMAIL";

    private String message;

    private Instant sentAt = Instant.now();

    protected Notification() {
    }

    public Notification(Long userId, Long orderId, String message) {
        this.userId = userId;
        this.orderId = orderId;
        this.message = message;
    }

    public String getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getChannel() {
        return channel;
    }

    public String getMessage() {
        return message;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}
