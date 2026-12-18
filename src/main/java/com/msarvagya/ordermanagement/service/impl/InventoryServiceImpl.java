package com.msarvagya.ordermanagement.service.impl;

import com.msarvagya.ordermanagement.entity.CheckoutItem;
import com.msarvagya.ordermanagement.entity.Inventory;
import com.msarvagya.ordermanagement.entity.Product;
import com.msarvagya.ordermanagement.exception.InsufficientStockException;
import com.msarvagya.ordermanagement.exception.ProductNotFoundException;
import com.msarvagya.ordermanagement.repository.InventoryRepository;
import com.msarvagya.ordermanagement.service.InventoryService;
import com.msarvagya.ordermanagement.service.ProductService;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class InventoryServiceImpl implements InventoryService {

    private final InventoryRepository inventoryRepository;
    private final ProductService productService;

    @Autowired
    public InventoryServiceImpl(InventoryRepository inventoryRepository, ProductService productService) {
        this.inventoryRepository = inventoryRepository;
        this.productService = productService;
    }

    @Override
    @Transactional(readOnly = true)
    public Boolean verifyAvailability(UUID productId, Integer quantity) {
        Inventory inventory = inventoryRepository
                .getReferenceById(productId);
        return inventory.getAvailableQuantity() - inventory.getReservedQuantity() >= quantity;
    }

    @Override
    @Transactional
    @Retryable(
            includes = ObjectOptimisticLockingFailureException.class,
            maxRetries = 10,
            delay = 150,
            multiplier = 2.0
    )
    public List<CheckoutItem> batchReserveStock(Map<UUID, Integer> checkoutItemsMap, UUID orderId) {
        Set<UUID> productIds = checkoutItemsMap.keySet();

        Map<UUID, Long> productPriceMap = productService.getAllProductById(productIds)
                .stream().collect(Collectors.toUnmodifiableMap(Product::getId, Product::getPriceInCents));

        if(productPriceMap.size() < productIds.size()) {
            throw new ProductNotFoundException("All specified products are not found");
        }

        List<CheckoutItem> list = new ArrayList<>(checkoutItemsMap.size());

        //Reservation process
        Map<UUID, Inventory> inventoriesMap = inventoryRepository.findAllById(productIds)
                .stream().collect(Collectors.toUnmodifiableMap(Inventory::getProductId, Function.identity()));

        for(Map.Entry<UUID, Integer> checkoutEntry: checkoutItemsMap.entrySet()) {
            UUID productId = checkoutEntry.getKey();
            Integer quantity = checkoutEntry.getValue();
            if(quantity == null || quantity < 1) {
                throw new IllegalArgumentException("One or more invalid product quantity");
            }
            Inventory inventory = inventoriesMap.get(productId);
            int availableStock = inventory.getAvailableQuantity();
            int reservedStock = inventory.getReservedQuantity();
            Long price = productPriceMap.get(productId);
            if(quantity > availableStock - reservedStock) {
                throw new InsufficientStockException("Insufficient stock for requested quantity");
            }
            inventory.setReservedQuantity(reservedStock + quantity);

            CheckoutItem checkoutItem = new CheckoutItem(orderId, productId, quantity, price);
            list.add(checkoutItem);
        }
        return list;
    }


    @Override
    @Transactional
    public void commitStock(Map<UUID, Integer> idQtyMap) {
        if(idQtyMap == null)
            throw new IllegalArgumentException("idQtyMap must not be null");

        if(idQtyMap.isEmpty()) return;

        for(Map.Entry<UUID, Integer> entry: idQtyMap.entrySet()) {
            if(entry.getKey() == null || entry.getValue() == null || entry.getValue() < 1)
                throw new IllegalArgumentException("Invalid commit entry " + entry);
        }

        Set<UUID> productIds = idQtyMap.keySet();

        List<Inventory> inventories = inventoryRepository.findAllById(productIds);
        if(inventories.size() != productIds.size()) {
            Set<UUID> foundIds = inventories.stream().map(Inventory::getProductId).collect(Collectors.toSet());
            Set<UUID> notFoundIds = productIds.stream().filter(a -> !foundIds.contains(a)).collect(Collectors.toSet());
            throw new IllegalArgumentException("Invalid commit entries " + notFoundIds);
        }

        //Commiting stock
        for(Inventory inventory : inventories) {
            int quantity = idQtyMap.get(inventory.getProductId());
            int reservedQuantity = inventory.getReservedQuantity();
            int availableQuantity = inventory.getAvailableQuantity();
            if(reservedQuantity < quantity || availableQuantity < quantity) {
                throw new IllegalArgumentException(
                        "Cannot commit " + quantity + " from reserved " + reservedQuantity
                                + "and  available " + availableQuantity
                                + " for inventory " + inventory.getProductId()
                );
            }
            inventory.setReservedQuantity(reservedQuantity - quantity);
            inventory.setAvailableQuantity(availableQuantity - quantity);
        }
    }

    @Override
    @Transactional
    public void releaseStock(Map<UUID, Integer> idQtyMap) {
        if (idQtyMap == null) {
            throw new IllegalArgumentException("idQtyMap must not be null");
        }
        if (idQtyMap.isEmpty()) {
            return;
        }

        for (Map.Entry<UUID, Integer> entry : idQtyMap.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null || entry.getValue() < 1) {
                throw new IllegalArgumentException("Invalid release entry: " + entry);
            }
        }

        Set<UUID> inventoryIds = idQtyMap.keySet();
        List<Inventory> inventories = inventoryRepository.findAllById(inventoryIds);

        if (inventories.size() != inventoryIds.size()) {
            Set<UUID> foundIds = inventories.stream()
                    .map(Inventory::getProductId)
                    .collect(Collectors.toSet());
            Set<UUID> missingIds = inventoryIds.stream()
                    .filter(id -> !foundIds.contains(id))
                    .collect(Collectors.toSet());
            throw new IllegalArgumentException("Inventory records not found: " + missingIds);
        }

        for (Inventory inventory : inventories) {
            int quantity = idQtyMap.get(inventory.getProductId());
            int reservedQuantity = inventory.getReservedQuantity();

            if (reservedQuantity < quantity) {
                throw new IllegalStateException(
                        "Cannot release " + quantity + " from reserved " + reservedQuantity
                                + " for inventory " + inventory.getProductId()
                );
            }

            inventory.setReservedQuantity(reservedQuantity - quantity);
        }
    }

    @Override
    @Transactional
    public void restoreStock(Map<UUID, Integer> idQtyMap) {
        List<Inventory> inventories = inventoryRepository.findAllById(idQtyMap.keySet());
        for(Inventory inventory: inventories) {
            int newQuantity = inventory.getAvailableQuantity() + idQtyMap.get(inventory.getProductId());
            inventory.setAvailableQuantity(newQuantity);
        }
    }
}
