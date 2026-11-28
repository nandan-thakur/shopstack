package com.shopstack.common.error;

/** 401: credentials missing or invalid. */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
