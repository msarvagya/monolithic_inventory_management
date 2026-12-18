package com.msarvagya.ordermanagement.service.impl;

import com.msarvagya.ordermanagement.dto.PaymentIntentDto;
import com.msarvagya.ordermanagement.dto.WebhookEventDto;
import com.msarvagya.ordermanagement.service.PaymentOrchestrationService;

import java.math.BigDecimal;
import java.util.UUID;

public class PaymentOrchestrationServiceImpl implements PaymentOrchestrationService {

    @Override
    public PaymentIntentDto createPaymentSession(UUID orderId, Long amountInCents) {
        return null;
    }

    @Override
    public void handleWebhook(String rawPayload, String signatureHeader) {

    }

    @Override
    public String processRefund(UUID orderId, Long refundAmountInCents, String clientRequestKey) {
        return "";
    }
}
