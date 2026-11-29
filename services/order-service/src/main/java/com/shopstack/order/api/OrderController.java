package com.shopstack.order.api;

import com.shopstack.common.error.ResourceNotFoundException;
import com.shopstack.common.web.PageResponse;
import com.shopstack.order.client.UserClient;
import com.shopstack.order.domain.OrderEntity;
import com.shopstack.order.repo.OrderRepository;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderRepository orders;
    private final UserClient userClient;

    public OrderController(OrderRepository orders, UserClient userClient) {
        this.orders = orders;
        this.userClient = userClient;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create(@Valid @RequestBody CreateOrderRequest request) {
        // Verify the user exists before accepting the order (sync call to user-service).
        userClient.getUser(request.userId());
        OrderEntity order = new OrderEntity(request.userId(), request.productName(),
                request.quantity(), request.unitPrice());
        return OrderResponse.from(orders.save(order));
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable long id) {
        return orders.findById(id)
                .map(OrderResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("order " + id + " not found"));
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
