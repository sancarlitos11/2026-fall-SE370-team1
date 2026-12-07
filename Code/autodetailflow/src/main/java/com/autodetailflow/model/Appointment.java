package com.autodetailflow.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Column;

import java.time.LocalDateTime;

@Entity
@Table(name = "appointments")
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int appointmentId;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne
    @JoinColumn(name = "vehicle_id")
    private Vehicle vehicle;

    @ManyToOne
    @JoinColumn(name = "package_id")
    private DetailingPackage detailingPackage;

    private LocalDateTime appointmentDateTime;

    // Address where mobile detailing takes place
    private String serviceAddress;

    // Appointment status
    private String status;

    // Price quoted when the customer booked
    private Double bookedPrice;

    // Payment status
    private String paymentStatus;

    // Unique reference for checkout creation and recovery
    @Column(unique = true, length = 36)
    private String checkoutReference;

    // Stripe Checkout session identifier
    @Column(unique = true)
    private String stripeSessionId;

    // Stripe payment transaction identifier
    @Column(unique = true)
    private String stripePaymentIntentId;

    // Actual amount paid in cents
    private Long paidAmountCents;

    // Date and time when payment was completed
    private LocalDateTime paymentDateTime;

    // Expiration time for temporary checkout reservation
    private LocalDateTime checkoutExpiresAt;

    // Required by JPA
    protected Appointment() {
    }

    // Original constructor
    public Appointment(
            int appointmentId,
            User user,
            Vehicle vehicle,
            DetailingPackage detailingPackage,
            LocalDateTime appointmentDateTime) {

        this.appointmentId = appointmentId;
        this.user = user;
        this.vehicle = vehicle;
        this.detailingPackage = detailingPackage;
        this.appointmentDateTime = appointmentDateTime;
        this.serviceAddress = "";
        this.status = "Pending";
        this.bookedPrice = null;

        // Default payment information
        this.paymentStatus = "Unpaid";
        this.checkoutReference = null;
        this.stripeSessionId = null;
        this.stripePaymentIntentId = null;
        this.paidAmountCents = null;
        this.paymentDateTime = null;
        this.checkoutExpiresAt = null;
    }

    // Constructor including service address
    public Appointment(
            int appointmentId,
            User user,
            Vehicle vehicle,
            DetailingPackage detailingPackage,
            LocalDateTime appointmentDateTime,
            String serviceAddress) {

        this(
                appointmentId,
                user,
                vehicle,
                detailingPackage,
                appointmentDateTime
        );

        this.serviceAddress = serviceAddress;
    }

    public int getAppointmentId() {
        return appointmentId;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public void setVehicle(Vehicle vehicle) {
        this.vehicle = vehicle;
    }

    public DetailingPackage getDetailingPackage() {
        return detailingPackage;
    }

    public void setDetailingPackage(
            DetailingPackage detailingPackage) {

        this.detailingPackage = detailingPackage;
    }

    public LocalDateTime getAppointmentDateTime() {
        return appointmentDateTime;
    }

    public void setAppointmentDateTime(
            LocalDateTime appointmentDateTime) {

        this.appointmentDateTime = appointmentDateTime;
    }

    public String getServiceAddress() {
        return serviceAddress;
    }

    public void setServiceAddress(String serviceAddress) {
        this.serviceAddress = serviceAddress;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Double getBookedPrice() {
        return bookedPrice;
    }

    public void setBookedPrice(Double bookedPrice) {
        this.bookedPrice = bookedPrice;
    }

    // Payment getters and setters

    public String getPaymentStatus() {

        // Support appointments created before Stripe integration
        if (paymentStatus == null || paymentStatus.isBlank()) {
            return "Unpaid";
        }

        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getCheckoutReference() {
        return checkoutReference;
    }

    public void setCheckoutReference(String checkoutReference) {
        this.checkoutReference = checkoutReference;
    }

    public String getStripeSessionId() {
        return stripeSessionId;
    }

    public void setStripeSessionId(String stripeSessionId) {
        this.stripeSessionId = stripeSessionId;
    }

    public String getStripePaymentIntentId() {
        return stripePaymentIntentId;
    }

    public void setStripePaymentIntentId(
            String stripePaymentIntentId) {

        this.stripePaymentIntentId = stripePaymentIntentId;
    }

    public Long getPaidAmountCents() {
        return paidAmountCents;
    }

    public void setPaidAmountCents(Long paidAmountCents) {
        this.paidAmountCents = paidAmountCents;
    }

    public LocalDateTime getPaymentDateTime() {
        return paymentDateTime;
    }

    public void setPaymentDateTime(
            LocalDateTime paymentDateTime) {

        this.paymentDateTime = paymentDateTime;
    }

    public LocalDateTime getCheckoutExpiresAt() {
        return checkoutExpiresAt;
    }

    public void setCheckoutExpiresAt(
            LocalDateTime checkoutExpiresAt) {

        this.checkoutExpiresAt = checkoutExpiresAt;
    }
}