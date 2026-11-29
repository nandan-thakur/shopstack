package com.shopstack.order.saga;

import com.shopstack.order.api.CreateOrderRequest;
import com.shopstack.order.api.OrderResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Saga demo: POST /saga/orders with a normal order body.
 * Product names containing "decline" fail the payment step; "oos" fails inventory.
 */
@RestController
@RequestMapping("/saga")
public class SagaController {

    private final OrderSaga saga;

    public SagaController(OrderSaga saga) {
        this.saga = saga;
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@Valid @RequestBody CreateOrderRequest request) {
        return OrderResponse.from(saga.execute(request.userId(), request.productName(),
                request.quantity(), request.unitPrice()));
    }
}
