package com.msarvagya.ordermanagement.service.impl;

import com.msarvagya.ordermanagement.entity.CheckoutItem;
import com.msarvagya.ordermanagement.entity.Order;
import com.msarvagya.ordermanagement.enums.OrderStatus;
import com.msarvagya.ordermanagement.repository.CheckoutItemRepository;
import com.msarvagya.ordermanagement.repository.OrderRepository;
import com.msarvagya.ordermanagement.service.InventoryService;
import com.msarvagya.ordermanagement.service.StaleReservationScheduler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Component
@RequiredArgsConstructor
@Slf4j
public class StaleReservationSchedularImpl implements StaleReservationScheduler {
    private final OrderRepository orderRepository;
    private final CheckoutItemRepository checkoutItemRepository;
    private final InventoryService inventoryService;
    @Value("${app.reservation.cleanup.batch-size:1000}")
    private int cleanupBatchSize;
    @Override
    @Scheduled(fixedDelayString = "${app.reservation.cleanup-interval-ms:60000}")
    @Transactional
    public void reclaimAbandonedInventory() {
        Instant now = Instant.now();
        List<Order> expiredOrders = orderRepository.findAndLockExpiredOrders(
                OrderStatus.PENDING,
                now,
                Limit.of(cleanupBatchSize)
        );

        if (expiredOrders.isEmpty()) {
            return;
        }

        for (Order order : expiredOrders) {
            order.setStatus(OrderStatus.EXPIRED); // Dirty-checked; @Version & @PreUpdate fire automatically
        }

        List<UUID> orderIds = expiredOrders.stream().map(Order::getId).toList();
//        inventoryService.releaseStockForOrders(orderIds);

        List<CheckoutItem> checkoutItems = checkoutItemRepository.findAllByOrderIds(orderIds);
        Map<UUID, Integer> idQtyMap = new HashMap<>();
        for(CheckoutItem checkoutItem: checkoutItems) {
            idQtyMap.merge(checkoutItem.getProductId(), checkoutItem.getQuantity(), Integer::sum);
        }

        inventoryService.releaseStock(idQtyMap);

//        return expiredOrders.size();
    }
}
