package com.shopstack.order.saga;

public class SagaStepException extends RuntimeException {

    public SagaStepException(String message) {
        super(message);
    }
}
