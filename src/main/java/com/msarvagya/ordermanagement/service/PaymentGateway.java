package com.msarvagya.ordermanagement.service;

import com.msarvagya.ordermanagement.dto.PaymentIntentDto;
import com.msarvagya.ordermanagement.dto.PaymentStatusSnapshot;
import com.msarvagya.ordermanagement.dto.VerifiedWebhookEvent;

import java.math.BigDecimal;
import java.util.UUID;

public interface PaymentGateway {

    PaymentIntentDto createPaymentIntent(UUID orderId, Long amount, String idempotencyKey);

    /**
     * Pass null for refundAmount to issue a full refund, or a positive amount for a partial refund.
     */
    String processRefund(String paymentIntentId, Long refundAmountInCents, String idempotencyKey);

    PaymentStatusSnapshot fetchPaymentStatus(String paymentIntentId);

    VerifiedWebhookEvent verifyAndParseWebhook(String rawPayload, String signatureHeader);
}