package com.shopstack.order.domain;

import com.shopstack.common.error.ResourceNotFoundException;
import com.shopstack.order.client.UserClient;
import com.shopstack.order.messaging.OrderCreatedEvent;
import com.shopstack.order.outbox.OutboxEvent;
import com.shopstack.order.outbox.OutboxEventRepository;
import com.shopstack.order.repo.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Optional;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final OutboxEventRepository outbox;
    private final UserClient userClient;
    private final ObjectMapper objectMapper;

    public OrderService(OrderRepository orders, OutboxEventRepository outbox,
                        UserClient userClient, ObjectMapper objectMapper) {
        this.orders = orders;
        this.outbox = outbox;
        this.userClient = userClient;
        this.objectMapper = objectMapper;
    }

    /**
     * Places an order. With an Idempotency-Key, a retry with the same key returns the
     * original order instead of creating a duplicate (unique index on
     * (user_id, idempotency_key) backs this under concurrency).
     *
     * The order row and its outbox event commit in the SAME transaction: the event
     * can never be lost or published for an order that does not exist.
     */
    @Transactional
    public OrderEntity placeOrder(Long userId, String productName, Integer quantity,
                                  java.math.BigDecimal unitPrice, String idempotencyKey) {
        userClient.getUser(userId); // 404 if the user does not exist

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Optional<OrderEntity> existing = orders.findByUserIdAndIdempotencyKey(userId, idempotencyKey);
            if (existing.isPresent()) {
                return existing.get();
            }
        }

        OrderEntity order = new OrderEntity(userId, productName, quantity, unitPrice);
        order.setIdempotencyKey(idempotencyKey);
        OrderEntity saved = orders.save(order);

        OrderCreatedEvent event = new OrderCreatedEvent(saved.getId(), userId, productName,
                quantity, saved.getTotalAmount(), Instant.now());
        outbox.save(new OutboxEvent("ORDER", saved.getId(), "OrderCreated",
                objectMapper.writeValueAsString(event)));
        return saved;
    }

    public OrderEntity get(long id) {
        return orders.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("order " + id + " not found"));
    }
}
