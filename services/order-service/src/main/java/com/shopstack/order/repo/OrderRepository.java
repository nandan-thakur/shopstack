package com.shopstack.order.repo;

import com.shopstack.order.domain.OrderEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {

    Page<OrderEntity> findByUserId(Long userId, Pageable pageable);

    Optional<OrderEntity> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);

    @Query("SELECT DISTINCT o.userId FROM OrderEntity o")
    List<Long> findDistinctUserIds();

    interface OrderCountPerUser {
        Long getUserId();
        Long getOrderCount();
    }

    @Query("SELECT o.userId AS userId, COUNT(o) AS orderCount FROM OrderEntity o "
            + "WHERE o.userId IN :userIds GROUP BY o.userId")
    List<OrderCountPerUser> countOrdersPerUser(List<Long> userIds);
}
