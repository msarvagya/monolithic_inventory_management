package com.msarvagya.ordermanagement.entity;

import com.msarvagya.ordermanagement.enums.payment.PaymentEventType;
import com.msarvagya.ordermanagement.enums.payment.PaymentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Getter
@Entity
@Immutable
@Table(name = "payments")
public class Payment {

    private static final String DEFAULT_PROVIDER = "STRIPE";
    private static final int MAX_FAILURE_REASON_LENGTH = 512;

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "order_id", nullable = false, updatable = false)
    private UUID orderId;

    @Column(name = "provider", nullable = false, updatable = false, length = 32)
    private String provider;

    @Column(name = "provider_payment_id", nullable = false, updatable = false, length = 255)
    private String providerPaymentId;

    @Column(name = "provider_refund_id", updatable = false, length = 255)
    private String providerRefundId;

    @Column(name = "stripe_event_id", updatable = false, length = 255)
    private String stripeEventId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, updatable = false, length = 32)
    private PaymentEventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, updatable = false, length = 32)
    private PaymentStatus status;

    @Column(name = "amount_cents", nullable = false, updatable = false)
    private Long amountCents;

    @Column(name = "currency", nullable = false, updatable = false, length = 3)
    private String currency;

    @Column(name = "failure_reason", updatable = false, length = 512)
    private String failureReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Payment() {
        // Required by JPA specification
    }

    private Payment(
            UUID orderId,
            String provider,
            String providerPaymentId,
            String providerRefundId,
            String stripeEventId,
            PaymentEventType eventType,
            PaymentStatus status,
            Long amountCents,
            String currency,
            String failureReason) {
        this.orderId = Objects.requireNonNull(orderId, "orderId must not be null");
        this.provider = requireNonBlank(provider, "provider").toUpperCase(Locale.ROOT);
        this.providerPaymentId = requireNonBlank(providerPaymentId, "providerPaymentId");
        this.providerRefundId = normalizeOptional(providerRefundId);
        this.stripeEventId = normalizeOptional(stripeEventId);
        this.eventType = Objects.requireNonNull(eventType, "eventType must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");

        if (amountCents == null || amountCents <= 0) {
            throw new IllegalArgumentException("amountCents must be strictly positive");
        }
        this.amountCents = amountCents;

        String normalizedCurrency = requireNonBlank(currency, "currency").toUpperCase(Locale.ROOT);
        if (normalizedCurrency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code");
        }
        this.currency = normalizedCurrency;

        this.failureReason = truncateFailureReason(failureReason);
        this.createdAt = Instant.now();
    }

    public static Payment intentCreated(
            UUID orderId,
            String providerPaymentId,
            Long amountCents,
            String currency) {
        return new Payment(
                orderId,
                DEFAULT_PROVIDER,
                providerPaymentId,
                null,
                null,
                PaymentEventType.INTENT_CREATED,
                PaymentStatus.PENDING,
                amountCents,
                currency,
                null
        );
    }

    public static Payment succeeded(
            UUID orderId,
            String providerPaymentId,
            String stripeEventId,
            Long amountCents,
            String currency) {
        return new Payment(
                orderId,
                DEFAULT_PROVIDER,
                providerPaymentId,
                null,
                requireNonBlank(stripeEventId, "stripeEventId"),
                PaymentEventType.PAYMENT_SUCCEEDED,
                PaymentStatus.SUCCEEDED,
                amountCents,
                currency,
                null
        );
    }

    public static Payment failed(
            UUID orderId,
            String providerPaymentId,
            String stripeEventId,
            Long amountCents,
            String currency,
            String failureReason) {
        return new Payment(
                orderId,
                DEFAULT_PROVIDER,
                providerPaymentId,
                null,
                requireNonBlank(stripeEventId, "stripeEventId"),
                PaymentEventType.PAYMENT_FAILED,
                PaymentStatus.FAILED,
                amountCents,
                currency,
                failureReason
        );
    }

    public static Payment canceled(
            UUID orderId,
            String providerPaymentId,
            String stripeEventId,
            Long amountCents,
            String currency) {
        return new Payment(
                orderId,
                DEFAULT_PROVIDER,
                providerPaymentId,
                null,
                stripeEventId, // Nullable when canceled synchronously via API
                PaymentEventType.PAYMENT_CANCELED,
                PaymentStatus.CANCELED,
                amountCents,
                currency,
                null
        );
    }

    public static Payment refundInitiated(
            UUID orderId,
            String providerPaymentId,
            String providerRefundId,
            Long amountCents,
            String currency) {
        return new Payment(
                orderId,
                DEFAULT_PROVIDER,
                providerPaymentId,
                requireNonBlank(providerRefundId, "providerRefundId"),
                null,
                PaymentEventType.REFUND_INITIATED,
                PaymentStatus.PENDING,
                amountCents,
                currency,
                null
        );
    }

    public static Payment refunded(
            UUID orderId,
            String providerPaymentId,
            String providerRefundId,
            String stripeEventId,
            Long amountCents,
            String currency) {
        return new Payment(
                orderId,
                DEFAULT_PROVIDER,
                providerPaymentId,
                requireNonBlank(providerRefundId, "providerRefundId"),
                stripeEventId, // Nullable if recorded synchronously on immediate Stripe success
                PaymentEventType.REFUND_SUCCEEDED,
                PaymentStatus.REFUNDED,
                amountCents,
                currency,
                null
        );
    }

    public static Payment refundFailed(
            UUID orderId,
            String providerPaymentId,
            String providerRefundId,
            String stripeEventId,
            Long amountCents,
            String currency,
            String failureReason) {
        return new Payment(
                orderId,
                DEFAULT_PROVIDER,
                providerPaymentId,
                requireNonBlank(providerRefundId, "providerRefundId"),
                stripeEventId,
                PaymentEventType.REFUND_FAILED,
                PaymentStatus.FAILED,
                amountCents,
                currency,
                failureReason
        );
    }

    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }

    private static String normalizeOptional(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private static String truncateFailureReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }
        String trimmed = reason.trim();
        return trimmed.length() <= MAX_FAILURE_REASON_LENGTH
                ? trimmed
                : trimmed.substring(0, MAX_FAILURE_REASON_LENGTH);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Payment other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}