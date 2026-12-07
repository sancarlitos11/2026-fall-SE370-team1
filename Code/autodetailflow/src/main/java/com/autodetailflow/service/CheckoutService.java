package com.autodetailflow.service;

import com.autodetailflow.model.Appointment;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;

import org.springframework.stereotype.Service;

import java.time.ZoneOffset;

@Service
public class CheckoutService {

    private final AppointmentService appointmentService;
    private final StripePaymentService stripePaymentService;

    public CheckoutService(
            AppointmentService appointmentService,
            StripePaymentService stripePaymentService) {

        this.appointmentService = appointmentService;
        this.stripePaymentService = stripePaymentService;
    }

    // Checks whether online payments are enabled
    public boolean isPaymentEnabled() {
        return stripePaymentService.isPaymentEnabled();
    }

    // Creates an appointment reservation and Stripe Checkout session
    public synchronized Session startCheckout(
            Appointment appointment) throws StripeException {

        if (!isPaymentEnabled()) {

            throw new IllegalStateException(
                    "Online payments are disabled"
            );
        }

        // Reserve the appointment before accepting payment
        Appointment reservation =
                appointmentService.reserveAppointmentForCheckout(
                        appointment
                );

        // Create the Stripe Checkout session
        Session session =
                stripePaymentService.createCheckoutSession(
                        reservation.getAppointmentId(),
                        reservation.getCheckoutReference(),
                        reservation.getDetailingPackage()
                                .getPackageName(),

                        reservation.getUser().getEmail(),

                        reservation.getBookedPrice(),

                        reservation.getCheckoutExpiresAt()
                                .toInstant(ZoneOffset.UTC)
                );

        // Associate the Stripe session with the appointment
        appointmentService.attachCheckoutSession(
                reservation.getAppointmentId(),
                session.getId()
        );

        return session;
    }

    // Verifies a payment directly through Stripe
    public synchronized Appointment verifyPayment(
            String sessionId) throws StripeException {

        Session session =
                stripePaymentService.retrieveCheckoutSession(
                        sessionId
                );

        if (!stripePaymentService.isCheckoutPaid(session)) {

            throw new IllegalStateException(
                    "Payment has not been completed"
            );
        }

        return appointmentService.finalizeCheckoutPayment(
                session
        );
    }

    // Checks and safely expires an unpaid checkout reservation
    public synchronized Appointment expireCheckout(
            String sessionId) throws StripeException {

        Session session =
                stripePaymentService.retrieveCheckoutSession(
                        sessionId
                );

        // Preserve the appointment if payment was successful
        if (stripePaymentService.isCheckoutPaid(session)) {

            return appointmentService.finalizeCheckoutPayment(
                    session
            );
        }

        // Expire the session if it is still open
        if ("open".equals(session.getStatus())) {

            session =
                    stripePaymentService.expireCheckoutSession(
                            sessionId
                    );
        }

        // Check again in case payment completed during expiration
        if (stripePaymentService.isCheckoutPaid(session)) {

            return appointmentService.finalizeCheckoutPayment(
                    session
            );
        }

        // Release only confirmed expired and unpaid reservations
        return appointmentService.expireCheckoutReservation(
                session
        );
    }
}