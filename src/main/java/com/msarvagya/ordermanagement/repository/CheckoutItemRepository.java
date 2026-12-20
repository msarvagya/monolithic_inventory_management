package com.msarvagya.ordermanagement.repository;

import com.msarvagya.ordermanagement.entity.CheckoutItem;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface CheckoutItemRepository extends JpaRepository<CheckoutItem, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({
            @QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2") // SKIP LOCKED
    })
    @Query("SELECT c FROM CheckoutItem c WHERE c.orderId =: order_id")
    List<CheckoutItem> findAllByOrderId(@Param("order_id") UUID orderId);


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({
            @QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2") // SKIP LOCKED
    })
    @Query("SELECT c FROM CheckoutItem c WHERE c.orderId IN order_ids")
    List<CheckoutItem> findAllByOrderIds(@Param("order_ids") Collection<UUID> orderIds);
}
