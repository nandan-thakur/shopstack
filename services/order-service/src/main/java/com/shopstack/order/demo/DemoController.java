package com.shopstack.order.demo;

import com.shopstack.order.domain.OrderEntity;
import com.shopstack.order.client.UserClient;
import com.shopstack.order.repo.OrderRepository;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Interview demo endpoints: seed data, then compare N+1 vs single-query fetching
 * and lookup timing with and without an index on orders.user_id.
 */
@RestController
@RequestMapping("/demo")
public class DemoController {

    private static final List<String> PRODUCTS = List.of(
            "Mechanical keyboard", "USB-C hub", "27\" monitor", "Laptop stand",
            "Webcam", "Desk lamp", "Noise-cancelling headphones", "Mouse");

    private final OrderRepository orders;
    private final EntityManager em;
    private final UserClient userClient;

    public DemoController(OrderRepository orders, EntityManager em, UserClient userClient) {
        this.orders = orders;
        this.em = em;
        this.userClient = userClient;
    }

    /** Current state of the user-service circuit breaker: CLOSED / OPEN / HALF_OPEN. */
    @GetMapping("/circuit-breaker")
    public Map<String, Object> circuitBreaker() {
        return Map.of("name", "user-service", "state", userClient.circuitBreakerState());
    }

    @PostMapping("/seed")
    @Transactional
    public Map<String, Object> seed(@RequestParam(defaultValue = "50") int users,
                                    @RequestParam(defaultValue = "20") int ordersPerUser) {
        List<OrderEntity> batch = new ArrayList<>(users * ordersPerUser);
        for (long userId = 1; userId <= users; userId++) {
            for (int i = 0; i < ordersPerUser; i++) {
                batch.add(new OrderEntity(userId,
                        PRODUCTS.get(ThreadLocalRandom.current().nextInt(PRODUCTS.size())),
                        ThreadLocalRandom.current().nextInt(1, 5),
                        BigDecimal.valueOf(ThreadLocalRandom.current().nextDouble(5, 500))
                                .setScale(2, java.math.RoundingMode.HALF_UP)));
            }
        }
        orders.saveAll(batch);
        return Map.of("usersSeeded", users, "ordersPerUser", ordersPerUser,
                "totalOrders", users * ordersPerUser);
    }

    /**
     * The N+1 problem, live: fetch each user's order count with one query per user
     * vs one grouped query. Returns timings and query counts.
     */
    @GetMapping("/n-plus-one")
    public Map<String, Object> nPlusOne(@RequestParam(defaultValue = "25") int users) {
        List<Long> userIds = orders.findDistinctUserIds();
        userIds = userIds.subList(0, Math.min(users, userIds.size()));

        long start = System.nanoTime();
        Map<Long, Long> naiveResult = new LinkedHashMap<>();
        for (Long userId : userIds) {
            naiveResult.put(userId, (long) orders.findByUserId(userId, PageRequest.of(0, 1))
                    .getTotalElements());
        }
        long naiveMs = (System.nanoTime() - start) / 1_000_000;

        start = System.nanoTime();
        List<OrderRepository.OrderCountPerUser> optimized = orders.countOrdersPerUser(userIds);
        long optimizedMs = (System.nanoTime() - start) / 1_000_000;

        return Map.of(
                "users", userIds.size(),
                "naive", Map.of("queries", userIds.size(), "elapsedMs", naiveMs,
                        "sampleCounts", naiveResult.values().stream().limit(5).toList()),
                "optimized", Map.of("queries", 1, "elapsedMs", optimizedMs,
                        "sampleCounts", optimized.stream().limit(5)
                                .map(OrderRepository.OrderCountPerUser::getOrderCount).toList()));
    }

    /**
     * Index demo: drops the index on orders.user_id, times lookups, recreates it,
     * times again, and returns both timings plus the query plans.
     */
    @GetMapping("/index-comparison")
    @Transactional
    public Map<String, Object> indexComparison(@RequestParam(defaultValue = "1") long userId,
                                               @RequestParam(defaultValue = "50") int lookups) {
        em.createNativeQuery("DROP INDEX IF EXISTS idx_orders_user_id").executeUpdate();
        long withoutIndexMs = timeLookups(userId, lookups);
        List<String> planWithout = explainPlan(userId);

        em.createNativeQuery("CREATE INDEX IF NOT EXISTS idx_orders_user_id ON orders (user_id)")
                .executeUpdate();
        long withIndexMs = timeLookups(userId, lookups);
        List<String> planWith = explainPlan(userId);

        return Map.of(
                "userId", userId,
                "lookups", lookups,
                "withoutIndex", Map.of("elapsedMs", withoutIndexMs, "plan", planWithout),
                "withIndex", Map.of("elapsedMs", withIndexMs, "plan", planWith));
    }

    private long timeLookups(long userId, int lookups) {
        long start = System.nanoTime();
        for (int i = 0; i < lookups; i++) {
            orders.findByUserId(userId, PageRequest.of(0, 20));
        }
        return (System.nanoTime() - start) / 1_000_000;
    }

    @SuppressWarnings("unchecked")
    private List<String> explainPlan(long userId) {
        return em.createNativeQuery(
                        "EXPLAIN SELECT * FROM orders WHERE user_id = " + userId + " ORDER BY id LIMIT 20")
                .getResultList();
    }
}
