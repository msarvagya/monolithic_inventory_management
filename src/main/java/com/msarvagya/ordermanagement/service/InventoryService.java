package com.msarvagya.ordermanagement.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.msarvagya.ordermanagement.dto.request.OrderCreationRequestDto;
import com.msarvagya.ordermanagement.entity.CheckoutItem;
import com.msarvagya.ordermanagement.exception.InsufficientStockException;

public interface InventoryService {

    /**
     * Performs a dirty read to check if the requested quantity is available.
     * Aims to fail-fast before initiating heavy transaction logic.
     * Does NOT acquire database locks.
     *
     * @param productId The UUID of the product.
     * @param quantity  The number of units requested.
     * @return true if availableQuantity >= quantity, false otherwise.
     */
    Boolean verifyAvailability(UUID productId, Integer quantity);

    /**
     * Deducts from 'availableQuantity' and adds to 'reservedQuantity'.
     * Aims to secure stock during the checkout process before payment is confirmed.
     * MUST be transactional and MUST implement retry logic for optimistic lock collisions.
     *
     * @param idQtyMap consist of product id and quantity.
     * @param orderId which is order id to map the checkout items to order
     * @throws InsufficientStockException if requested quantity exceeds available stock.
     */
    List<CheckoutItem> batchReserveStock(Map<UUID, Integer> idQtyMap, UUID orderId);

    /**
     * Permanently deducts the quantity from 'reservedQuantity'.
     * Aims to finalize the inventory state upon successful payment capture.
     * 'availableQuantity' is left untouched.
     *
     *
     */
    void commitStock(Map<UUID, Integer> idQtyMap);

    /**
     * Deducts from 'reservedQuantity' and adds back to 'availableQuantity'.
     * Aims to reverse a reservation when a payment fails, an order times out, 
     * or a user explicitly cancels their checkout.
     *
     * @param idQtyMap Mapping of product UUID and quantity
     */
    void releaseStock(Map<UUID, Integer> idQtyMap);

    /**
     * Restore quantity back to 'availableQuantity' after cancellation.
     * Aims to restore stock after the cancellation of order,
     *
     * @param idQtyMap  contains mapping of product id and it quantity
     */
    void restoreStock(Map<UUID, Integer> idQtyMap);
}