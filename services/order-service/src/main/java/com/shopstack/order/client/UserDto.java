package com.shopstack.order.client;

import java.time.Instant;

/** Mirrors user-service's UserResponse. */
public record UserDto(Long id, String name, String email, Instant createdAt) {
}
