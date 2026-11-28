package com.shopstack.order.saga;

import com.shopstack.order.domain.OrderEntity;
import com.shopstack.order.repo.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;

/**
 * Orchestrated saga demo: reserve payment, reserve inventory, confirm the order.
 * Any step failure runs the compensations of the steps that already succeeded,
 * in reverse order, and cancels the order.
 */
@Component
public class OrderSaga {

    private static final Logger log = LoggerFactory.getLogger(OrderSaga.class);

    private final OrderRepository orders;
    private final PaymentGateway payment;
    private final InventoryService inventory;
    private final TransactionTemplate tx;

    public OrderSaga(OrderRepository orders, PaymentGateway payment,
                     InventoryService inventory, TransactionTemplate tx) {
        this.orders = orders;
        this.payment = payment;
        this.inventory = inventory;
        this.tx = tx;
    }

    public OrderEntity execute(Long userId, String productName, Integer quantity, BigDecimal unitPrice) {
        OrderEntity order = tx.execute(status -> {
            OrderEntity o = new OrderEntity(userId, productName, quantity, unitPrice);
            o.setStatus("PENDING");
            return orders.save(o);
        });

        String paymentId = null;
        try {
            paymentId = payment.authorize(order.getId(), order.getTotalAmount(), productName);
            String reservationId = inventory.reserve(order.getId(), productName, quantity);
            Long orderId = order.getId();
            tx.executeWithoutResult(status -> {
                OrderEntity o = orders.findById(orderId).orElseThrow();
                o.setStatus("CONFIRMED");
                orders.save(o);
            });
            log.info("saga order {}: CONFIRMED (payment {}, reservation {})", order.getId(), paymentId, reservationId);
        } catch (SagaStepException e) {
            // Compensate in reverse: refund the payment if it happened, then cancel.
            if (paymentId != null) {
                payment.refund(paymentId);
            }
            Long orderId = order.getId();
            tx.executeWithoutResult(status -> {
                OrderEntity o = orders.findById(orderId).orElseThrow();
                o.setStatus("CANCELLED");
                orders.save(o);
            });
            log.info("saga order {}: CANCELLED after compensation ({})", order.getId(), e.getMessage());
        }
        return orders.findById(order.getId()).orElseThrow();
    }
}
