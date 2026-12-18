package com.msarvagya.ordermanagement.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

@Entity
@Immutable
@Getter
@Setter
@NoArgsConstructor

@Table(name = "checkout_items")
public class CheckoutItem {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "order_id", nullable = false, updatable = false)
    private UUID orderId;

    @Column(name = "product_id", nullable = false, updatable = false)
    private UUID productId;

    @Column(name = "quantity", nullable = false, updatable = false)
    private Integer quantity;

    @Column(name = "locked_price", nullable = false, updatable = false)
    private Long lockedPrice;

    @Column(name = "line_total", nullable = false, updatable = false)
    private Long lineTotal;

    public CheckoutItem(UUID orderId, UUID productId, Integer quantity, Long lockedPrice) {
        this.orderId = orderId;
        this.productId = productId;
        this.quantity = quantity;
        this.lockedPrice = lockedPrice;
        this.lineTotal = lockedPrice * quantity;
    }

}
