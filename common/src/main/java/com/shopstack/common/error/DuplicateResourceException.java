package com.shopstack.common.error;

/** Thrown when creating a resource that conflicts with an existing one. Mapped to HTTP 409. */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
