package com.shopstack.order.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Polls the outbox and publishes pending events to Kafka, then marks them published.
 * A crash between publish and mark only causes a re-send: consumers must be idempotent
 * (notification-service is, via its unique (order_id, channel) constraint).
 */
@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxEventRepository outbox;
    private final KafkaTemplate<String, String> kafka;
    private final String topic;

    public OutboxRelay(OutboxEventRepository outbox,
                       KafkaTemplate<String, String> kafka,
                       @Value("${shopstack.topics.order-events:order.events}") String topic) {
        this.outbox = outbox;
        this.kafka = kafka;
        this.topic = topic;
    }

    @Scheduled(fixedDelayString = "${shopstack.outbox.poll-ms:2000}")
    @Transactional
    public void publishPending() {
        List<OutboxEvent> pending = outbox.findTop50ByPublishedAtIsNullOrderById();
        for (OutboxEvent event : pending) {
            try {
                kafka.send(topic, event.getPayload()).get();
                event.markPublished();
            } catch (Exception e) {
                log.warn("outbox relay failed for event {}: {}", event.getId(), e.getMessage());
                return; // retry next tick, keep order
            }
        }
        if (!pending.isEmpty()) {
            log.info("relayed {} outbox event(s) to {}", pending.size(), topic);
        }
    }
}
