package com.msarvagya.ordermanagement.dto;

import com.msarvagya.ordermanagement.entity.Product;
import jakarta.persistence.Column;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;


public class ProductDto {
    UUID id;
    String name;
    String description;
    BigDecimal currentPrice;
    Boolean isActive;

    public ProductDto(Product product) {
        id = product.getId();
        name = product.getName();
        description = product.getDescription();
        currentPrice = product.getCurrentPrice();
        isActive = product.getIsActive();
    }

}
