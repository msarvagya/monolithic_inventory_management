package com.msarvagya.ordermanagement.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcType;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Getter
@Setter
@Table(name = "products")
public class Product {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "stock_keeping_unit")
    private String sku;

    @Column(name = "name", nullable = false)
    private String name;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "description", nullable = false)
    private String description;

    @Column(name = "current_price", nullable = false)
    private Long priceInCents;

    @Column(name = "active", nullable = false)
    private Boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    @PrePersist
    protected  void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }


    public void set(Product newProduct) {
        this.name = newProduct.getName();
        this.description = newProduct.getDescription();
        this.priceInCents = newProduct.getPriceInCents();
        this.active = newProduct.getActive();
    }
}
