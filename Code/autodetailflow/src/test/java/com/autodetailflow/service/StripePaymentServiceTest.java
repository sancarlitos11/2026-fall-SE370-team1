package com.autodetailflow.service;

import com.stripe.model.checkout.Session;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class StripePaymentServiceTest {

    private StripePaymentService paymentService;

    private static final String CHECKOUT_REFERENCE =
            "550e8400-e29b-41d4-a716-446655440000";

    @BeforeEach
    void setUp() {
        paymentService = new StripePaymentService(
                true,
                "sk_test_example",
                "http://localhost:8080"
        );
    }

    @Test
    void paymentEnabledReturnsTrue() {
        assertTrue(paymentService.isPaymentEnabled());
    }

    @Test
    void paymentDisabledReturnsFalse() {

        StripePaymentService disabledService =
                new StripePaymentService(
                        false,
                        "",
                        "http://localhost:8080"
                );

        assertFalse(disabledService.isPaymentEnabled());
    }

    @Test
    void convertsWholeDollarAmountToCents() {
        assertEquals(19900L,
                paymentService.convertToCents(199.00));
    }

    @Test
    void convertsDecimalAmountToCents() {
        assertEquals(19999L,
                paymentService.convertToCents(199.99));
    }

    @Test
    void convertsSmallPaymentAmountToCents() {
        assertEquals(1L,
                paymentService.convertToCents(0.01));
    }

    @Test
    void rejectsZeroPaymentAmount() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.convertToCents(0)
        );
    }

    @Test
    void rejectsNegativePaymentAmount() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.convertToCents(-100)
        );
    }

    @Test
    void rejectsNaNPaymentAmount() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.convertToCents(Double.NaN)
        );
    }

    @Test
    void rejectsInfinitePaymentAmount() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.convertToCents(
                        Double.POSITIVE_INFINITY)
        );
    }

    @Test
    void rejectsMoreThanTwoDecimalPlaces() {
        assertThrows(
                ArithmeticException.class,
                () -> paymentService.convertToCents(199.999)
        );
    }

    @Test
    void completedAndPaidSessionReturnsTrue() {

        Session session = new Session();

        session.setStatus("complete");
        session.setPaymentStatus("paid");

        assertTrue(paymentService.isCheckoutPaid(session));
    }

    @Test
    void completedButUnpaidSessionReturnsFalse() {

        Session session = new Session();

        session.setStatus("complete");
        session.setPaymentStatus("unpaid");

        assertFalse(paymentService.isCheckoutPaid(session));
    }

    @Test
    void openSessionReturnsFalse() {

        Session session = new Session();

        session.setStatus("open");
        session.setPaymentStatus("unpaid");

        assertFalse(paymentService.isCheckoutPaid(session));
    }

    @Test
    void expiredSessionReturnsFalse() {

        Session session = new Session();

        session.setStatus("expired");
        session.setPaymentStatus("unpaid");

        assertFalse(paymentService.isCheckoutPaid(session));
    }

    @Test
    void openButPaidSessionReturnsFalse() {

        Session session = new Session();

        session.setStatus("open");
        session.setPaymentStatus("paid");

        assertFalse(paymentService.isCheckoutPaid(session));
    }

    @Test
    void nullSessionReturnsFalse() {
        assertFalse(paymentService.isCheckoutPaid(null));
    }

    @Test
    void missingSessionStatusesReturnFalse() {

        Session session = new Session();

        assertFalse(paymentService.isCheckoutPaid(session));
    }

    @Test
    void disabledPaymentsRejectStripeRequests() {

        StripePaymentService disabledService =
                new StripePaymentService(
                        false,
                        "",
                        "http://localhost:8080"
                );

        assertThrows(
                IllegalStateException.class,
                () -> disabledService.retrieveCheckoutSession(
                        "cs_test_example")
        );
    }

    @Test
    void missingSecretKeyRejectsStripeRequests() {

        StripePaymentService invalidService =
                new StripePaymentService(
                        true,
                        "",
                        "http://localhost:8080"
                );

        assertThrows(
                IllegalStateException.class,
                () -> invalidService.retrieveCheckoutSession(
                        "cs_test_example")
        );
    }

    @Test
    void liveSecretKeyIsRejected() {

        StripePaymentService liveService =
                new StripePaymentService(
                        true,
                        "sk_live_example",
                        "http://localhost:8080"
                );

        assertThrows(
                IllegalStateException.class,
                () -> liveService.retrieveCheckoutSession(
                        "cs_test_example")
        );
    }

    @Test
    void rejectsEmptyCheckoutSessionId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.retrieveCheckoutSession("")
        );
    }

    @Test
    void rejectsNullCheckoutSessionId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.retrieveCheckoutSession(null)
        );
    }

    @Test
    void rejectsEmptyPaymentIntentId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.refundPayment("")
        );
    }

    @Test
    void rejectsNullPaymentIntentId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.refundPayment(null)
        );
    }

    @Test
    void rejectsInvalidAppointmentId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.createCheckoutSession(
                        0,
                        CHECKOUT_REFERENCE,
                        "Elite Package",
                        "customer@example.com",
                        279.00,
                        Instant.now().plusSeconds(3600)
                )
        );
    }

    @Test
    void rejectsMissingPackageName() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.createCheckoutSession(
                        1,
                        CHECKOUT_REFERENCE,
                        "",
                        "customer@example.com",
                        279.00,
                        Instant.now().plusSeconds(3600)
                )
        );
    }

    @Test
    void rejectsMissingCustomerEmail() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.createCheckoutSession(
                        1,
                        CHECKOUT_REFERENCE,
                        "Elite Package",
                        "",
                        279.00,
                        Instant.now().plusSeconds(3600)
                )
        );
    }

    @Test
    void rejectsMissingCheckoutExpiration() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.createCheckoutSession(
                        1,
                        CHECKOUT_REFERENCE,
                        "Elite Package",
                        "customer@example.com",
                        279.00,
                        null
                )
        );
    }

    // Unique checkout reference tests

    @Test
    void rejectsNullCheckoutReference() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.createCheckoutSession(
                        1,
                        null,
                        "Elite Package",
                        "customer@example.com",
                        279.00,
                        Instant.now().plusSeconds(3600)
                )
        );
    }

    @Test
    void rejectsEmptyCheckoutReference() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.createCheckoutSession(
                        1,
                        "",
                        "Elite Package",
                        "customer@example.com",
                        279.00,
                        Instant.now().plusSeconds(3600)
                )
        );
    }

    @Test
    void rejectsInvalidCheckoutReference() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.createCheckoutSession(
                        1,
                        "invalid-reference",
                        "Elite Package",
                        "customer@example.com",
                        279.00,
                        Instant.now().plusSeconds(3600)
                )
        );
    }

    @Test
    void rejectsNonCanonicalCheckoutReference() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.createCheckoutSession(
                        1,
                        "1-1-1-1-1",
                        "Elite Package",
                        "customer@example.com",
                        279.00,
                        Instant.now().plusSeconds(3600)
                )
        );
    }

    // Checkout recovery validation tests

    @Test
    void recoveryRejectsInvalidAppointmentId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.findCheckoutSessionForAppointment(
                        0,
                        CHECKOUT_REFERENCE,
                        Instant.now().minusSeconds(3600)
                )
        );
    }

    @Test
    void recoveryRejectsNullCheckoutReference() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.findCheckoutSessionForAppointment(
                        1,
                        null,
                        Instant.now().minusSeconds(3600)
                )
        );
    }

    @Test
    void recoveryRejectsInvalidCheckoutReference() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.findCheckoutSessionForAppointment(
                        1,
                        "invalid-reference",
                        Instant.now().minusSeconds(3600)
                )
        );
    }

    @Test
    void recoveryRejectsMissingCreationTime() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.findCheckoutSessionForAppointment(
                        1,
                        CHECKOUT_REFERENCE,
                        null
                )
        );
    }
}