package com.shopstack.order.client;

import com.shopstack.common.error.ResourceNotFoundException;
import com.shopstack.common.error.ServiceUnavailableException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.micrometer.tracing.Tracer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.ResourceAccessException;

/**
 * Synchronous call to user-service, wrapped in a Resilience4j circuit breaker.
 * Closed: calls go through. Open (user-service failing): the fallback answers 503
 * immediately instead of piling timeouts onto a dead dependency. The current trace
 * is propagated with a W3C traceparent header so the downstream span joins this trace.
 */
@Component
public class UserClient {

    private final RestClient restClient;
    private final CircuitBreaker circuitBreaker;
    private final Tracer tracer;

    public UserClient(@Value("${user-service.base-url}") String baseUrl,
                      CircuitBreakerRegistry registry,
                      Tracer tracer) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.circuitBreaker = registry.circuitBreaker("user-service");
        this.tracer = tracer;
    }

    public UserDto getUser(long userId) {
        try {
            return circuitBreaker.executeSupplier(() -> callUserService(userId));
        } catch (CallNotPermittedException e) {
            throw new ServiceUnavailableException(
                    "user-service is unavailable (circuit OPEN): order cannot be verified right now");
        }
    }

    private UserDto callUserService(long userId) {
        RestClient.RequestHeadersSpec<?> request = restClient.get().uri("/users/{id}", userId);
        if (tracer.currentSpan() != null) {
            var context = tracer.currentSpan().context();
            request = request.header("traceparent",
                    "00-" + context.traceId() + "-" + context.spanId() + "-01");
        }
        try {
            return doRetrieve(request, userId);
        } catch (ResourceAccessException e) {
            // Connection refused / timeout: user-service is down or unreachable.
            throw new ServiceUnavailableException("user-service is unreachable: " + e.getMessage());
        }
    }

    private UserDto doRetrieve(RestClient.RequestHeadersSpec<?> request, long userId) {
        try {
            return request.retrieve()
                    .onStatus(status -> status.value() == 404, (req, res) -> {
                        throw new ResourceNotFoundException("user " + userId + " does not exist");
                    })
                    .body(UserDto.class);
        } catch (ResourceNotFoundException e) {
            throw e; // a real 404 answer is not a failure of user-service
        }
    }

    public String circuitBreakerState() {
        return circuitBreaker.getState().name();
    }
}
