package com.autodetailflow.repository;

import com.autodetailflow.model.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository
        extends JpaRepository<Appointment, Integer> {

    // Find an appointment using its Stripe Checkout session ID
    Optional<Appointment> findByStripeSessionId(
            String stripeSessionId);

    // Find an appointment using its Stripe Payment Intent ID
    Optional<Appointment> findByStripePaymentIntentId(
            String stripePaymentIntentId);

    // Find checkout reservations that have reached their expiration time
    List<Appointment> findByStatusAndCheckoutExpiresAtLessThanEqual(
            String status,
            LocalDateTime checkoutExpiresAt);
}