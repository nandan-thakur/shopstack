package com.shopstack.common.error;

/** Thrown when a downstream dependency is unavailable (e.g. open circuit breaker). Mapped to HTTP 503. */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message) {
        super(message);
    }
}
