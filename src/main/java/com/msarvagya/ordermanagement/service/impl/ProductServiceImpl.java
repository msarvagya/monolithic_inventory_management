package com.msarvagya.ordermanagement.service.impl;

import com.msarvagya.ordermanagement.dto.ProductDto;
import com.msarvagya.ordermanagement.entity.Product;
import com.msarvagya.ordermanagement.repository.ProductRepository;
import com.msarvagya.ordermanagement.service.ProductService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ProductServiceImpl implements ProductService {

    ProductRepository productRepository;

    @Override
    public Page<ProductDto> fetchActiveCatalog(Pageable pageable) {
        return productRepository.findAll(pageable).map(ProductDto::new);
    }

    @Override
    public void updateProductPrice(UUID productId, Long newPrice) {
        if(newPrice == null || newPrice <= 0) {
            throw new IllegalArgumentException("Invalid price details");
        }
        Product product = productRepository.getReferenceById(productId);
        product.setPriceInCents(newPrice);
    }

    @Override
    public List<Product> getAllProductById(Set<UUID> productIds) {
        return productRepository.findAllActiveProductsById(productIds);
    }
}
