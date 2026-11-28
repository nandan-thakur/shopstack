package com.shopstack.order.client;

import com.shopstack.common.error.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Synchronous call to user-service. Phase 3 wraps this with a circuit breaker.
 */
@Component
public class UserClient {

    private final RestClient restClient;

    public UserClient(@Value("${user-service.base-url}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    public UserDto getUser(long userId) {
        return restClient.get()
                .uri("/users/{id}", userId)
                .retrieve()
                .onStatus(status -> status.value() == 404, (request, response) -> {
                    throw new ResourceNotFoundException("user " + userId + " does not exist");
                })
                .body(UserDto.class);
    }
}
