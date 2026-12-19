package com.msarvagya.ordermanagement.repository;

import com.msarvagya.ordermanagement.entity.Payment;
import com.msarvagya.ordermanagement.enums.payment.PaymentEventType;
import com.msarvagya.ordermanagement.enums.payment.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    List<Payment> findByOrderIdOrderByCreatedAtAsc(UUID orderId);
    Optional<Payment> findFirstByOrderIdAndStatusOrderByCreatedAtDesc(UUID orderId, PaymentStatus status);
    boolean existsByOrderIdAndEventType(UUID orderId, PaymentEventType eventType);
}