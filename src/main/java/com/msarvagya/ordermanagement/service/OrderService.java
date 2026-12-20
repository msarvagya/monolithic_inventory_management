package com.msarvagya.ordermanagement.service;

import java.util.UUID;


import com.msarvagya.ordermanagement.dto.request.OrderCancellationRequestDto;
import com.msarvagya.ordermanagement.dto.request.OrderFulfillmentRequestDto;
import com.msarvagya.ordermanagement.dto.request.OrderPaymentRequestDto;
import com.msarvagya.ordermanagement.dto.response.OrderPaymentResponseDto;
import com.msarvagya.ordermanagement.dto.response.OrderResponseDto;
import com.msarvagya.ordermanagement.dto.request.OrderCreationRequestDto;

public interface OrderService {

    /**
     * Orchestrates the creation of a new order.
     * Aims to iterate through requested items, call InventoryService to reserve stock,
     * snapshot the current catalog prices, and save the Order as PENDING_PAYMENT.
     * MUST be wrapped in a strict transaction boundary to ensure atomicity.
     *
     * @param orderRequestDto which contains customer id and List of CheckoutItemDto
     * @return OrderResponseDto containing the generated Order ID and calculated total.
     */
    OrderResponseDto initiateCheckout(OrderCreationRequestDto orderRequestDto);


    /**
     * Handles the payment initiation
     * Aims to call the payment service to create the payment intent
     * @param paymentRequestDto contains order id and customer id
     */

     OrderPaymentResponseDto proceedForPayment(OrderPaymentRequestDto paymentRequestDto);

    /**
     * Handles the cancellation of checkout.
     * Aims to iterate through all the items in order and call Inventory Service to release stock,
     * @param orderCancellationRequestDto having field of order id and customer id
     */
    public void cancelCheckout(OrderCancellationRequestDto orderCancellationRequestDto);

    /**
     * Transitions an order from PENDING_PAYMENT to COMPLETED.
     * Aims to respond to asynchronous payment gateway webhooks. It must call
     * InventoryService.commitStock() for every item in the order.
     * MUST enforce idempotency to safely ignore duplicate webhook deliveries.
     *
     * @param orderId              The UUID of the order.
     *
     */
    void confirmOrder(UUID orderId);

    /**
     * Transitions an order from PENDING to CANCELLED.
     * Aims to abort the checkout flow. It must call InventoryService.releaseStock()
     * for every item in the order.
     *
     * @param cancellationRequestDto which contains the order id, customer's id and reason for cancellation
     *
     */
    void cancelOrder(OrderCancellationRequestDto cancellationRequestDto);


    /**
     * Transitions an order from CONFIRMED to FULFILLED.
     * Aims to update the fulfillment status by inventory manager side. It must call InventoryService.commitStock()
     * for every item in the order.
     *
     * @param fulfillmentRequestDto The UUID of the order and customer to fulfill order.

     */
    void fulfillOrder(OrderFulfillmentRequestDto fulfillmentRequestDto);

    /**
     * Retrieves the current state and line items of an order.
     * Aims to provide the frontend with polling data to updateStatus the UI post-checkout.
     * MUST utilize JOIN FETCH or EntityGraphs to prevent N+1 queries.
     *
     * @param orderId The UUID of the order.
     * @return OrderResponseDto detailing status, total, and items.
     */
    OrderResponseDto fetchOrderState(UUID orderId);


    void markForRefund(UUID orderId);


}
