package com.msarvagya.ordermanagement.service;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.msarvagya.ordermanagement.entity.Product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.msarvagya.ordermanagement.dto.ProductDto;

public interface ProductService {

    /**
     * Retrieves a paginated list of all active products.
     * Aims to populate the storefront UI. Should be heavily optimized or cached.
     *
     * @param pageable Pagination and sorting configuration.
     * @return A Page of Product objects containing standard catalog metadata.
     */
    Page<ProductDto> fetchActiveCatalog(Pageable pageable);

    /**
     * Mutates the active selling price of a product.
     * Aims to allow business administrators to updateStatus catalog pricing.
     * MUST NOT alter the locked prices of historical OrderItems.
     *
     * @param productId The UUID of the product to updateStatus.
     * @param newPrice  The updated Long price.
     */
    void updateProductPrice(UUID productId, Long newPrice);

    List<Product> getAllProductById(Set<UUID> productIds);
}
