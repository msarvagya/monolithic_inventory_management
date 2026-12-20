package com.msarvagya.ordermanagement.service.impl;

import com.msarvagya.ordermanagement.dto.PaymentIntentDto;
import com.msarvagya.ordermanagement.dto.request.OrderCancellationRequestDto;
import com.msarvagya.ordermanagement.dto.request.OrderFulfillmentRequestDto;
import com.msarvagya.ordermanagement.dto.request.OrderPaymentRequestDto;
import com.msarvagya.ordermanagement.dto.response.OrderPaymentResponseDto;
import com.msarvagya.ordermanagement.dto.response.OrderResponseDto;
import com.msarvagya.ordermanagement.dto.request.OrderCreationRequestDto;
import com.msarvagya.ordermanagement.entity.*;
import com.msarvagya.ordermanagement.enums.OrderStatus;
import com.msarvagya.ordermanagement.exception.InvalidRequestException;
import com.msarvagya.ordermanagement.exception.OrderNotFoundException;
import com.msarvagya.ordermanagement.exception.UnauthorisedUserException;
import com.msarvagya.ordermanagement.repository.CheckoutItemRepository;
import com.msarvagya.ordermanagement.repository.OrderRepository;
import com.msarvagya.ordermanagement.service.OrderService;
import com.msarvagya.ordermanagement.service.PaymentOrchestrationService;
import com.msarvagya.ordermanagement.service.ProductService;
import com.msarvagya.ordermanagement.service.UserAuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalUnit;
import java.util.*;
import java.util.stream.Collectors;

public class OrderServiceImpl implements OrderService {

    private OrderRepository orderRepository;
    private CheckoutItemRepository checkoutItemRepository;

    PaymentOrchestrationService paymentService;
    private ProductService productService;
    private UserAuthService userAuthService;
    private InventoryServiceImpl inventoryService;

    @Value("${app.reservation.ttl:15}")
    private long expirationMinutes;

    @Value("${app.reservation.payment-grace-period:5m}")
    private Duration paymentGracePeriod;

    @Override
    @Transactional
    public OrderResponseDto initiateCheckout(OrderCreationRequestDto orderRequestDto) {

        UUID customerId = orderRequestDto.customerId();
        Map<UUID, Integer> checkoutItems = orderRequestDto.items();

        userAuthService.authenticateUser(orderRequestDto.customerId());

        Order order = new Order(customerId);
        order.setExpiresAt(order.getCreatedAt().plusSeconds(expirationMinutes * 60));
        List<CheckoutItem> checkoutItemList = inventoryService.batchReserveStock(checkoutItems, order.getId());
        Long totalAmountCents = 0L;
        for(CheckoutItem checkoutItem: checkoutItemList) {
            totalAmountCents += checkoutItem.getLineTotal();
        }

        order.setTotalAmount(totalAmountCents);

        return new OrderResponseDto(
                order.getId(),
                order.getCustomerId(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCurrency(),
                order.getCreatedAt(),
                order.getExpiresAt()
        );
    }


    @Override
    @Transactional
    @Retryable(maxRetries = 3)
    public OrderPaymentResponseDto proceedForPayment(OrderPaymentRequestDto paymentRequestDto) {
        UUID orderId = paymentRequestDto.orderId();
        UUID customerId = paymentRequestDto.customerId();
        userAuthService.authenticateUser(customerId);
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        if(order.getCustomerId() != customerId)
            throw new UnauthorisedUserException(customerId, " paying for the order with Id: " + orderId);

        PaymentIntentDto paymentIntentDto = paymentService.createPaymentSession(
                order.getId(),
                order.getTotalAmount()
        );
        order.setExpiresAt(order.getExpiresAt().plus(paymentGracePeriod));

        return new OrderPaymentResponseDto(
                orderId,
                customerId,
                order.getStatus(),
                order.getTotalAmount(),
                paymentIntentDto.clientSecret(),
                paymentIntentDto.currency()
        );
    }

    @Override
    @Transactional
    public void cancelCheckout(OrderCancellationRequestDto cancelOrderRequestDto) {
        UUID customerId = cancelOrderRequestDto.customerId();
        UUID orderId = cancelOrderRequestDto.orderId();
        userAuthService.authenticateUser(customerId);

        Order order = orderRepository.getReferenceById(orderId);

        if(order.getStatus() != OrderStatus.PENDING)
            throw new IllegalStateException("Cancellation is not applicable to this checkout.");

        if(customerId != order.getCustomerId())
            throw new UnauthorisedUserException(customerId, "cancel checkout with Id: " + orderId);

        List<CheckoutItem> checkoutItems = checkoutItemRepository.findAllByOrderId(orderId);
        Map<UUID, Integer>  idQtyMap = checkoutItems
                .stream()
                .collect(Collectors.toUnmodifiableMap(
                        CheckoutItem::getProductId,
                        CheckoutItem::getQuantity
                ));

        inventoryService.releaseStock(idQtyMap);
        order.setStatus(OrderStatus.CANCELLED_CHECKOUT);
        //As checkout is canceled no need for refund;
    }

    @Override
    @Transactional
    public void confirmOrder(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        List<CheckoutItem> checkoutItems = checkoutItemRepository.findAllByOrderId(order.getId());
        //I believe that up to this point there is no way I am storing an empty order

        Map<UUID, Integer> idQtyMap = checkoutItems
                .stream().collect(Collectors.toMap(CheckoutItem::getProductId, CheckoutItem::getQuantity));

        inventoryService.commitStock(idQtyMap);

        order.setStatus(OrderStatus.CONFIRMED);
    }


    @Override
    @Transactional
    public void cancelOrder(OrderCancellationRequestDto cancellationRequestDto) {
        UUID orderId = cancellationRequestDto.orderId();
        UUID customerId = cancellationRequestDto.customerId();
        String reason = cancellationRequestDto.cancellationReason();
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));

        if(order.getStatus() != OrderStatus.CONFIRMED) {
            throw new InvalidRequestException("Order with order Id: " + orderId
                    + " is not eligible for cancellation as order status is :" + order.getStatus());
        }

        userAuthService.authenticateUser(customerId);

        if(customerId != order.getCustomerId())
            throw new UnauthorisedUserException(customerId, "cancel order with Id: " + orderId);


        List<CheckoutItem> checkoutItems = checkoutItemRepository.findAllByOrderId(order.getId());
        //I believe that up to this point there is no way I am storing an empty order into my db

        Map<UUID, Integer> idQtyMap = checkoutItems
                .stream().collect(Collectors.toMap(CheckoutItem::getProductId, CheckoutItem::getQuantity));

        inventoryService.restoreStock(idQtyMap);

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancellationReason(reason);
        order.setCancellationDate(Instant.now());

        //initiate refund

    }

    @Override
    @Transactional
    public void fulfillOrder(OrderFulfillmentRequestDto fulfillmentRequestDto) {
        UUID orderId = fulfillmentRequestDto.orderId();
        UUID customerId = fulfillmentRequestDto.customerId();
        Order order = orderRepository.findById(orderId).
                orElseThrow(() -> new OrderNotFoundException(orderId));

        if(customerId != order.getCustomerId())
            throw new UnauthorisedUserException(customerId, "cancel order with Id: " + orderId);

        if(order.getStatus() != OrderStatus.CONFIRMED) {
            throw new IllegalArgumentException("Order cannot be fulfilled");
        }

        order.setStatus(OrderStatus.FULFILLED);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponseDto fetchOrderState(UUID orderId) {
        Order order = orderRepository.findById(orderId).
                orElseThrow(() -> new OrderNotFoundException(orderId));

        return new OrderResponseDto(
                order.getId(),
                order.getCustomerId(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCurrency(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }

    public void markForRefund(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));

        order.setStatus(OrderStatus.REFUNDABLE);
    }
}
