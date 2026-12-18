package com.msarvagya.ordermanagement.service.impl;

import com.msarvagya.ordermanagement.config.StripeProperties;
import com.msarvagya.ordermanagement.dto.PaymentIntentDto;
import com.msarvagya.ordermanagement.dto.PaymentStatusSnapshot;
import com.msarvagya.ordermanagement.dto.VerifiedWebhookEvent;
import com.msarvagya.ordermanagement.exception.PaymentGatewayException;
import com.msarvagya.ordermanagement.exception.WebhookSignatureException;
import com.msarvagya.ordermanagement.service.PaymentGateway;
import com.stripe.StripeClient;
import com.stripe.exception.ApiConnectionException;
import com.stripe.exception.RateLimitException;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import com.stripe.model.StripeObject;
import com.stripe.net.RequestOptions;
import com.stripe.net.Webhook;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.RefundCreateParams;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Component
public class StripePaymentGateway implements PaymentGateway {

    private static final String CURRENCY = "usd";
    private static final String METADATA_ORDER_ID = "order_id";

    private final StripeClient stripeClient;
    private final StripeProperties properties;

    public StripePaymentGateway(StripeClient stripeClient, StripeProperties properties) {
        this.stripeClient = stripeClient;
        this.properties = properties;
    }

    @Override
    public PaymentIntentDto createPaymentIntent(UUID orderId,
                                                Long amountInCents,
                                                String idempotencyKey) {
        PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                .setAmount(amountInCents)
                .setCurrency(CURRENCY)
                .putMetadata(METADATA_ORDER_ID, orderId.toString())
                .setAutomaticPaymentMethods(
                        PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                                .setEnabled(true)
                                .build()
                )
                .build();

        RequestOptions options = RequestOptions.builder()
                .setIdempotencyKey(idempotencyKey)
                .build();

        try {
            PaymentIntent intent = stripeClient.v1().paymentIntents().create(params, options);
            return new PaymentIntentDto(
                    intent.getId(),
                    intent.getClientSecret(),
                    intent.getAmount(),
                    normalizeUpperCurrency(intent.getCurrency())
            );
        } catch (StripeException ex) {
            throw translateException("Failed to create Stripe PaymentIntent for order " + orderId, ex);
        }
    }

    @Override
    public String processRefund(String paymentIntentId,
                                Long refundAmountInCents,
                                String idempotencyKey) {
        RefundCreateParams.Builder paramsBuilder = RefundCreateParams.builder()
                .setPaymentIntent(paymentIntentId);

        if (refundAmountInCents != null) {
            paramsBuilder.setAmount(refundAmountInCents);
        }

        RequestOptions options = RequestOptions.builder()
                .setIdempotencyKey(idempotencyKey)
                .build();

        try {
            Refund refund = stripeClient.v1().refunds().create(paramsBuilder.build(), options);
            return refund.getId();
        } catch (StripeException ex) {
            throw translateException("Failed to process Stripe refund for " + paymentIntentId, ex);
        }
    }

    @Override
    public PaymentStatusSnapshot fetchPaymentStatus(String paymentIntentId) {
        try {
            PaymentIntent intent = stripeClient.v1().paymentIntents().retrieve(paymentIntentId);
            return new PaymentStatusSnapshot(
                    intent.getId(),
                    intent.getStatus(),
                    intent.getAmount(),
                    normalizeUpperCurrency(intent.getCurrency())
            );
        } catch (StripeException ex) {
            throw translateException("Failed to fetch Stripe PaymentIntent " + paymentIntentId, ex);
        }
    }

    @Override
    public VerifiedWebhookEvent verifyAndParseWebhook(String rawPayload, String signatureHeader) {
        if (rawPayload == null || rawPayload.isBlank()) {
            throw new WebhookSignatureException("Missing Stripe webhook payload", null);
        }
        if (signatureHeader == null || signatureHeader.isBlank()) {
            throw new WebhookSignatureException("Missing Stripe-Signature header", null);
        }

        Event event;
        try {
            event = Webhook.constructEvent(rawPayload, signatureHeader, properties.webhookSecret());
        } catch (SignatureVerificationException ex) {
            throw new WebhookSignatureException("Invalid Stripe webhook signature", ex);
        } catch (Exception ex) {
            throw new WebhookSignatureException("Malformed Stripe webhook payload", ex);
        }

        EventDataObjectDeserializer deserializer = event.getDataObjectDeserializer();
        StripeObject stripeObject = deserializer.getObject().orElseThrow(() ->
                new IllegalStateException(
                        "Stripe event deserialization failed for " + event.getId()
                                + " — webhook API version likely mismatches stripe-java 34.2.0"));

        if (stripeObject instanceof PaymentIntent intent) {
            String failureReason = intent.getLastPaymentError() != null
                    ? intent.getLastPaymentError().getMessage()
                    : null;

            return new VerifiedWebhookEvent(
                    event.getId(),
                    event.getType(),
                    intent.getId(),
                    extractOrderId(intent.getMetadata()),
                    intent.getAmount(),
                    normalizeUpperCurrency(intent.getCurrency()),
                    failureReason
            );
        }

        if (stripeObject instanceof Refund refund) {
            return new VerifiedWebhookEvent(
                    event.getId(),
                    event.getType(),
                    refund.getPaymentIntent(),
                    extractOrderId(refund.getMetadata()),
                    refund.getAmount(),
                    normalizeUpperCurrency(refund.getCurrency()),
                    refund.getFailureReason()
            );
        }

        return new VerifiedWebhookEvent(event.getId(), event.getType(), null, null, null, null, null);
    }

    private UUID extractOrderId(Map<String, String> metadata) {
        if (metadata == null) {
            return null;
        }
        String raw = metadata.get(METADATA_ORDER_ID);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(raw.trim());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private String normalizeUpperCurrency(String currency) {
        return currency != null ? currency.toUpperCase(Locale.ROOT) : null;
    }

    private PaymentGatewayException translateException(String message, StripeException ex) {
        boolean retryable = ex instanceof RateLimitException
                || ex instanceof ApiConnectionException
                || (ex.getStatusCode() != null && ex.getStatusCode() >= 500);
        return new PaymentGatewayException(message + ": " + ex.getMessage(), retryable, ex);
    }
}