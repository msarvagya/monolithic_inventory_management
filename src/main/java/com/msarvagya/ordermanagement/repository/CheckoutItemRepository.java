package com.msarvagya.ordermanagement.repository;

import com.msarvagya.ordermanagement.entity.CheckoutItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface CheckoutItemRepository extends JpaRepository<CheckoutItem, UUID> {
    @Query("SELECT c FROM CheckoutItem c WHERE c.orderId =: order_id")
    List<CheckoutItem> findAllByOrderId(@Param("order_id") UUID orderId);
}
