package com.shopstack.notification.messaging;

import com.shopstack.notification.domain.Notification;
import com.shopstack.notification.repo.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventsConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderEventsConsumer.class);

    private final NotificationRepository notifications;

    public OrderEventsConsumer(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @KafkaListener(topics = "${shopstack.topics.order-events:order.events}", groupId = "notification-service")
    public void onOrderCreated(OrderCreatedEvent event) {
        // Consumer-side idempotency: at-least-once delivery means duplicates will happen.
        if (notifications.existsByOrderIdAndChannel(event.orderId(), "EMAIL")) {
            log.info("duplicate OrderCreatedEvent for order {}, already notified", event.orderId());
            return;
        }
        try {
            Notification saved = notifications.save(new Notification(
                    event.userId(),
                    event.orderId(),
                    "Order #" + event.orderId() + " confirmed: " + event.quantity() + " x "
                            + event.productName() + " (total " + event.totalAmount() + ")"));
            log.info("sent EMAIL notification {} to user {} for order {}", saved.getId(), event.userId(), event.orderId());
        } catch (DuplicateKeyException e) {
            // lost the exists-then-save race against a duplicate delivery; the unique index kept us correct
            log.info("duplicate OrderCreatedEvent for order {} caught by unique index", event.orderId());
        }
    }
}
