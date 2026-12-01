package com.autodetailflow.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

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

    // Pending, Confirmed, Declined, Scheduled, Completed, Cancelled
    private String status;

    // Price quoted when the customer booked
    private Double bookedPrice;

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
}