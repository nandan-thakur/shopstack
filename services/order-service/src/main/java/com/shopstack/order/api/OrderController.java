package com.shopstack.order.api;

import com.shopstack.common.web.PageResponse;
import com.shopstack.order.domain.OrderEntity;
import com.shopstack.order.domain.OrderService;
import com.shopstack.order.repo.OrderRepository;
import com.shopstack.order.resilience.RateLimiterService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderRepository orders;
    private final OrderService orderService;
    private final RateLimiterService rateLimiter;

    public OrderController(OrderRepository orders, OrderService orderService, RateLimiterService rateLimiter) {
        this.orders = orders;
        this.orderService = orderService;
        this.rateLimiter = rateLimiter;
    }

    /**
     * Idempotent order creation: resend the same Idempotency-Key and you get the
     * original order back with Idempotency-Replayed: true, never a duplicate.
     */
    @PostMapping
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request,
                                                @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        rateLimiter.checkOrderCreation(request.userId());
        boolean replayed = idempotencyKey != null && !idempotencyKey.isBlank()
                && orders.findByUserIdAndIdempotencyKey(request.userId(), idempotencyKey).isPresent();
        OrderEntity order = orderService.placeOrder(request.userId(), request.productName(),
                request.quantity(), request.unitPrice(), idempotencyKey);
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(replayed ? HttpStatus.OK : HttpStatus.CREATED);
        if (replayed) {
            builder.header("Idempotency-Replayed", "true");
        }
        return builder.body(OrderResponse.from(order));
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable long id) {
        return OrderResponse.from(orderService.get(id));
    }

    @GetMapping
    public PageResponse<OrderResponse> listForUser(@RequestParam long userId,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size) {
        size = Math.clamp(size, 1, 100);
        return PageResponse.from(
                orders.findByUserId(userId, PageRequest.of(Math.max(page, 0), size, Sort.by("id"))),
                OrderResponse::from);
    }
}
