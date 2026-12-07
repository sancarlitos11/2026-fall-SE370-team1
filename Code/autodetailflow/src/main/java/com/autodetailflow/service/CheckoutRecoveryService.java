package com.autodetailflow.service;

import com.autodetailflow.model.Appointment;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import java.time.ZoneOffset;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CheckoutRecoveryService {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    CheckoutRecoveryService.class);

    private final AppointmentService appointmentService;
    private final CheckoutService checkoutService;
    private final StripePaymentService stripePaymentService;

      public CheckoutRecoveryService(
            AppointmentService appointmentService,
            CheckoutService checkoutService,
            StripePaymentService stripePaymentService) {

        this.appointmentService = appointmentService;
        this.checkoutService = checkoutService;
        this.stripePaymentService = stripePaymentService;
    }

    // Check expired reservations every 60 seconds
    @Scheduled(
            fixedDelay = 60000,
            initialDelay = 60000
    )
    public void recoverExpiredCheckouts() {

        // Do not contact Stripe when payments are disabled
        if (!checkoutService.isPaymentEnabled()) {
            return;
        }

        List<Appointment> expiredReservations;

        try {

            expiredReservations =
                    appointmentService
                            .getExpiredCheckoutReservations();

        } catch (RuntimeException exception) {

            logger.warn(
                    "Unable to retrieve expired reservations: {}",
                    exception.getClass().getSimpleName()
            );

            return;
        }

        for (Appointment appointment : expiredReservations) {

            try {

                String sessionId =
                        appointment.getStripeSessionId();

                // Recover a missing Stripe session using the unique reference
if (sessionId == null || sessionId.isBlank()) {

    Session recoveredSession =
            stripePaymentService.findCheckoutSessionForAppointment(
                    appointment.getAppointmentId(),

                    appointment.getCheckoutReference(),

                    appointment.getCheckoutExpiresAt()
                            .minusMinutes(40)
                            .toInstant(ZoneOffset.UTC)
            );

    // Preserve the reservation if no session is found
    if (recoveredSession == null) {

        logger.warn(
                "No Stripe session found for reservation {}",
                appointment.getAppointmentId()
        );

        continue;
    }

    // Restore the missing Stripe session ID
    appointmentService.attachCheckoutSession(
            appointment.getAppointmentId(),
            recoveredSession.getId()
    );

    sessionId = recoveredSession.getId();
}
                // Verify Stripe before releasing the reservation
                Appointment recoveredAppointment =
                        checkoutService.expireCheckout(sessionId);

                logger.info(
                        "Checkout reservation {} recovered. Status: {}",
                        recoveredAppointment.getAppointmentId(),
                        recoveredAppointment.getStatus()
                );

            } catch (StripeException | RuntimeException exception) {

                // Keep the reservation and retry during the next check
                logger.warn(
                        "Unable to recover checkout reservation {}: {}",
                        appointment.getAppointmentId(),
                        exception.getClass().getSimpleName()
                );
            }
        }
    }
}