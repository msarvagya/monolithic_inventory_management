package com.msarvagya.ordermanagement.repository;

import com.msarvagya.ordermanagement.entity.Order;
import com.msarvagya.ordermanagement.enums.OrderStatus;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({
            @QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2") // SKIP LOCKED
    })
    @Query("""
    SELECT o
    FROM Order o
    WHERE o.status = :status
      AND o.expiresAt < :now
    ORDER BY o.expiresAt ASC, o.id ASC
""")
    List<Order> findAndLockExpiredOrders(
            @Param("status") OrderStatus status,
            @Param("now") Instant now,
            Limit limit
    );
}
