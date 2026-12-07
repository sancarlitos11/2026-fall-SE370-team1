package com.autodetailflow.service;

import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.model.Refund;
import com.stripe.net.RequestOptions;
import com.stripe.param.checkout.SessionCreateParams;
import com.stripe.param.checkout.SessionListParams;
import com.stripe.param.RefundCreateParams;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Service
public class StripePaymentService {

    private final boolean paymentEnabled;
    private final String secretKey;
    private final String baseUrl;

    public StripePaymentService(
            @Value("${app.payment.enabled:false}")
            boolean paymentEnabled,

            @Value("${stripe.secret-key:}")
            String secretKey,

            @Value("${app.base-url:http://localhost:8080}")
            String baseUrl) {

        this.paymentEnabled = paymentEnabled;
        this.secretKey = secretKey;
        this.baseUrl = baseUrl;
    }

    // Check whether Stripe payments are enabled
    public boolean isPaymentEnabled() {
        return paymentEnabled;
    }

    // Validate Stripe configuration
    private void validateConfiguration() {

        if (!paymentEnabled) {
            throw new IllegalStateException(
                    "Stripe payments are disabled.");
        }

        if (secretKey == null || secretKey.isBlank()) {
            throw new IllegalStateException(
                    "Stripe API key is missing.");
        }

        // Only allow Stripe sandbox payments
        if (!secretKey.startsWith("sk_test_")) {
            throw new IllegalStateException(
                    "Only Stripe test keys are allowed.");
        }
    }

    // Validate the unique checkout reference
    private void validateCheckoutReference(
            String checkoutReference) {

        if (checkoutReference == null
                || checkoutReference.isBlank()) {

            throw new IllegalArgumentException(
                    "Checkout reference is required.");
        }

        try {

            UUID reference =
                    UUID.fromString(checkoutReference);

            if (!reference.toString().equals(
                    checkoutReference)) {

                throw new IllegalArgumentException(
                        "Invalid checkout reference.");
            }

        } catch (IllegalArgumentException exception) {

            throw new IllegalArgumentException(
                    "Invalid checkout reference.");
        }
    }

    // Configure authentication for Stripe requests
    private RequestOptions getRequestOptions() {

        validateConfiguration();

        return RequestOptions.builder()
                .setApiKey(secretKey)
                .build();
    }

    // Convert dollar amounts into cents
    public long convertToCents(double amount) {

        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException(
                    "Payment amount must be positive.");
        }

        return BigDecimal.valueOf(amount)
                .setScale(2, RoundingMode.UNNECESSARY)
                .movePointRight(2)
                .longValueExact();
    }

    // Create a Stripe Checkout session
    public Session createCheckoutSession(
            int appointmentId,
            String checkoutReference,
            String packageName,
            String customerEmail,
            double bookedPrice,
            Instant expiresAt) throws StripeException {

        validateConfiguration();

        if (appointmentId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid appointment ID.");
        }

        validateCheckoutReference(checkoutReference);

        if (packageName == null || packageName.isBlank()) {
            throw new IllegalArgumentException(
                    "Package name is required.");
        }

        if (customerEmail == null || customerEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "Customer email is required.");
        }

        if (expiresAt == null) {
            throw new IllegalArgumentException(
                    "Checkout expiration is required.");
        }

        long amountCents = convertToCents(bookedPrice);

        SessionCreateParams params =
                SessionCreateParams.builder()

                        .setMode(
                                SessionCreateParams.Mode.PAYMENT)

                        .addPaymentMethodType(
                                SessionCreateParams
                                        .PaymentMethodType.CARD)

                        .setCustomerEmail(customerEmail)

                        .setClientReferenceId(
                                String.valueOf(appointmentId))

                        .putMetadata(
                                "appointmentId",
                                String.valueOf(appointmentId))

                        .putMetadata(
                                "checkoutReference",
                                checkoutReference)

                        .setExpiresAt(
                                expiresAt.getEpochSecond())

                        .setSuccessUrl(
                                baseUrl
                                + "/availability.html"
                                + "?payment=success"
                                + "&session_id={CHECKOUT_SESSION_ID}")

                        .setCancelUrl(
                                baseUrl
                                + "/availability.html"
                                + "?payment=canceled")

                        .addLineItem(
                                SessionCreateParams.LineItem.builder()

                                        .setQuantity(1L)

                                        .setPriceData(
                                                SessionCreateParams
                                                        .LineItem
                                                        .PriceData.builder()

                                                        .setCurrency("usd")

                                                        .setUnitAmount(
                                                                amountCents)

                                                        .setProductData(
                                                                SessionCreateParams
                                                                        .LineItem
                                                                        .PriceData
                                                                        .ProductData
                                                                        .builder()

                                                                        .setName(
                                                                                packageName)

                                                                        .build())

                                                        .build())

                                        .build())

                        .build();

        RequestOptions options =
                RequestOptions.builder()

                        .setApiKey(secretKey)

                        .setIdempotencyKey(
                                "checkout-appointment-"
                                + checkoutReference)

                        .build();

        return Session.create(params, options);
    }

    // Retrieve a Checkout session directly from Stripe
    public Session retrieveCheckoutSession(
            String sessionId) throws StripeException {

        validateConfiguration();

        if (sessionId == null || sessionId.isBlank()) {
            throw new IllegalArgumentException(
                    "Checkout session ID is required.");
        }

        return Session.retrieve(
                sessionId,
                getRequestOptions());
    }

    // Find an existing Checkout session for an appointment
    public Session findCheckoutSessionForAppointment(
            int appointmentId,
            String checkoutReference,
            Instant createdAfter) throws StripeException {

        validateConfiguration();

        if (appointmentId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid appointment ID.");
        }

        validateCheckoutReference(checkoutReference);

        if (createdAfter == null) {
            throw new IllegalArgumentException(
                    "Creation time is required.");
        }

        SessionListParams params =
                SessionListParams.builder()

                        .setLimit(100L)

                        .setCreated(
                                SessionListParams.Created.builder()
                                        .setGte(
                                                createdAfter.getEpochSecond())
                                        .build())

                        .build();

        String referenceId =
                String.valueOf(appointmentId);

        Session matchingSession = null;

        for (Session session :
                Session.list(params, getRequestOptions())
                        .autoPagingIterable()) {

            if (!Boolean.FALSE.equals(session.getLivemode())) {
                continue;
            }

            if (session.getMetadata() == null) {
                continue;
            }

            if (referenceId.equals(
                    session.getClientReferenceId())

                    && referenceId.equals(
                            session.getMetadata()
                                    .get("appointmentId"))

                    && checkoutReference.equals(
                            session.getMetadata()
                                    .get("checkoutReference"))) {

                if (matchingSession != null
                        && !Objects.equals(
                                matchingSession.getId(),
                                session.getId())) {

                    throw new IllegalStateException(
                            "Multiple checkout sessions found.");
                }

                matchingSession = session;
            }
        }

        return matchingSession;
    }

    // Check whether Stripe reports a completed payment
    public boolean isCheckoutPaid(Session session) {

        return session != null
                && "complete".equals(session.getStatus())
                && "paid".equals(session.getPaymentStatus());
    }

    // Expire an abandoned Checkout session
    public Session expireCheckoutSession(
            String sessionId) throws StripeException {

        Session session =
                retrieveCheckoutSession(sessionId);

        if ("open".equals(session.getStatus())) {
            return session.expire(getRequestOptions());
        }

        return session;
    }

    // Request a full refund for an appointment payment
    public Refund refundPayment(
            String paymentIntentId) throws StripeException {

        validateConfiguration();

        if (paymentIntentId == null
                || paymentIntentId.isBlank()) {

            throw new IllegalArgumentException(
                    "Payment Intent ID is required.");
        }

        RefundCreateParams params =
                RefundCreateParams.builder()

                        .setPaymentIntent(paymentIntentId)

                        .build();

        RequestOptions options =
                RequestOptions.builder()

                        .setApiKey(secretKey)

                        .setIdempotencyKey(
                                "refund-" + paymentIntentId)

                        .build();

        return Refund.create(params, options);
    }
}