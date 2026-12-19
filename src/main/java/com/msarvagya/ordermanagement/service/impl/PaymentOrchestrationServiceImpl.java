package com.msarvagya.ordermanagement.service.impl;

import com.msarvagya.ordermanagement.dto.PaymentIntentDto;
import com.msarvagya.ordermanagement.dto.VerifiedWebhookEvent;
import com.msarvagya.ordermanagement.dto.response.OrderResponseDto;
import com.msarvagya.ordermanagement.entity.Order;
import com.msarvagya.ordermanagement.entity.Payment;
import com.msarvagya.ordermanagement.enums.OrderStatus;
import com.msarvagya.ordermanagement.enums.payment.PaymentEventType;
import com.msarvagya.ordermanagement.enums.payment.PaymentStatus;
import com.msarvagya.ordermanagement.exception.OrderExpiredException;
import com.msarvagya.ordermanagement.repository.PaymentRepository;
import com.msarvagya.ordermanagement.repository.WebhookEventRepository;
import com.msarvagya.ordermanagement.service.OrderService;
import com.msarvagya.ordermanagement.service.PaymentGateway;
import com.msarvagya.ordermanagement.service.PaymentOrchestrationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Objects;
import java.util.UUID;

@Service
public class PaymentOrchestrationServiceImpl implements PaymentOrchestrationService {

    private static final Logger log = LoggerFactory.getLogger(PaymentOrchestrationServiceImpl.class);

    private static final String EVENT_PAYMENT_SUCCEEDED = "payment_intent.succeeded";
    private static final String EVENT_PAYMENT_FAILED = "payment_intent.payment_failed";
    private static final String EVENT_PAYMENT_CANCELED = "payment_intent.canceled";

    private final PaymentGateway paymentGateway;
    private final PaymentRepository paymentRepository;
    private final WebhookEventRepository webhookEventRepository;
    private final TransactionTemplate transactionTemplate;
    private final OrderService orderService;

    public PaymentOrchestrationServiceImpl(PaymentGateway paymentGateway,
                                           PaymentRepository paymentRepository,
                                           WebhookEventRepository webhookEventRepository,
                                           TransactionTemplate transactionTemplate,
                                           OrderService orderService) {
        this.paymentGateway = paymentGateway;
        this.paymentRepository = paymentRepository;
        this.webhookEventRepository = webhookEventRepository;
        this.transactionTemplate = transactionTemplate;
        this.orderService = orderService;
    }

    @Override
    public PaymentIntentDto createPaymentSession(UUID orderId, Long amountInCents) {
        Objects.requireNonNull(orderId, "orderId must not be null");
        if (amountInCents == null || amountInCents <= 0) {
            throw new IllegalArgumentException("amountInCents must be strictly positive");
        }

        // External gateway call runs strictly outside any DB transaction
        String idempotencyKey = "pi_create_" + orderId;
        PaymentIntentDto intent = paymentGateway.createPaymentIntent(orderId, amountInCents, idempotencyKey);

        transactionTemplate.executeWithoutResult(status -> {
            if (!paymentRepository.existsByOrderIdAndEventType(orderId, PaymentEventType.INTENT_CREATED)) {
                paymentRepository.save(Payment.intentCreated(
                        orderId,
                        intent.paymentIntentId(),
                        amountInCents,
                        intent.currency()
                ));
            }
        });

        return intent;
    }

    @Override
    public void handleWebhook(String rawPayload, String signatureHeader) {
        // Cryptographic verification and parsing run outside any DB transaction
        VerifiedWebhookEvent event = paymentGateway.verifyAndParseWebhook(rawPayload, signatureHeader);

        if (!isHandledEvent(event.eventType())) {
            return;
        }

        if (event.orderId() == null) {
            log.warn("Ignoring Stripe event {} ({}) because order_id metadata is missing",
                    event.stripeEventId(), event.eventType());
            return;
        }

        transactionTemplate.executeWithoutResult(status -> {
            if (!webhookEventRepository.tryClaimEvent(event.stripeEventId(), event.eventType())) {
                log.debug("Duplicate Stripe event {} already processed; skipping", event.stripeEventId());
                return;
            }

            switch (event.eventType()) {
                case EVENT_PAYMENT_SUCCEEDED -> {
                    paymentRepository.save(Payment.succeeded(
                            event.orderId(),
                            event.paymentIntentId(),
                            event.stripeEventId(),
                            event.amountCents(),
                            event.currency()
                    ));
                    // TODO: Verify amount against Order and transition Order (PENDING -> CONFIRMED, or EXPIRED/CANCELLED -> REFUNDABLE)
                    OrderResponseDto order = orderService.fetchOrderState(event.orderId());
                    if(order.orderStatus() == OrderStatus.EXPIRED || order.orderStatus() == OrderStatus.CANCELLED) {
                        orderService.markForRefund(order.orderId());
                        paymentGateway.processRefund(event.paymentIntentId(), event.amountCents(), String.valueOf(event.orderId()) + event.amountCents());
                        throw new OrderExpiredException();
                    }
                    else if(order.orderStatus() == OrderStatus.PROCESSING) {
                        orderService.confirmOrder(event.orderId());
                    }

                }
                case EVENT_PAYMENT_FAILED -> paymentRepository.save(Payment.failed(
                        event.orderId(),
                        event.paymentIntentId(),
                        event.stripeEventId(),
                        event.amountCents(),
                        event.currency(),
                        event.failureReason()
                ));
                case EVENT_PAYMENT_CANCELED -> paymentRepository.save(Payment.canceled(
                        event.orderId(),
                        event.paymentIntentId(),
                        event.stripeEventId(),
                        event.amountCents(),
                        event.currency()
                ));
                default -> { /* unreachable due to isHandledEvent guard */ }
            }
        });
    }

    @Override
    public String processRefund(UUID orderId, Long refundAmountInCents, String clientRequestKey) {
        Objects.requireNonNull(orderId, "orderId must not be null");
        if (clientRequestKey == null || clientRequestKey.isBlank()) {
            throw new IllegalArgumentException("clientRequestKey must not be blank");
        }
        if (refundAmountInCents != null && refundAmountInCents <= 0) {
            throw new IllegalArgumentException("refundAmountInCents must be strictly positive when provided");
        }

        // Phase 1: Short read to resolve captured payment and validate bounds
        Payment capturedPayment = paymentRepository
                .findFirstByOrderIdAndStatusOrderByCreatedAtDesc(orderId, PaymentStatus.SUCCEEDED)
                .orElseThrow(() -> new IllegalStateException("No succeeded payment found for order " + orderId));

        long amountToRefund = (refundAmountInCents != null)
                ? refundAmountInCents
                : capturedPayment.getAmountCents();

        if (amountToRefund > capturedPayment.getAmountCents()) {
            throw new IllegalArgumentException("Refund amount exceeds captured payment amount");
        }

        // Phase 2: External gateway call strictly outside any DB transaction
        String idempotencyKey = "refund_" + orderId + "_" + clientRequestKey.trim();
        String refundId = paymentGateway.processRefund(
                capturedPayment.getProviderPaymentId(),
                refundAmountInCents,
                idempotencyKey
        );

        // Phase 3: Record refund ledger entry in a short transaction
        transactionTemplate.executeWithoutResult(status ->
                paymentRepository.save(Payment.refundInitiated(
                        orderId,
                        capturedPayment.getProviderPaymentId(),
                        refundId,
                        amountToRefund,
                        capturedPayment.getCurrency()
                ))
        );

        return refundId;
    }

    private boolean isHandledEvent(String eventType) {
        return EVENT_PAYMENT_SUCCEEDED.equals(eventType)
                || EVENT_PAYMENT_FAILED.equals(eventType)
                || EVENT_PAYMENT_CANCELED.equals(eventType);
    }
}