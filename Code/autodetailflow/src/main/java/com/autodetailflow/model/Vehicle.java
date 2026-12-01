
package com.autodetailflow.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Column;
import jakarta.persistence.Table;

@Entity
@Table(name = "vehicles")
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int vehicleId;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    private String make;
    private String model;

    // Avoid using the reserved SQL keyword YEAR
    @Column(name = "vehicle_year")
    private int year;

    private String type;

    // Required by JPA
    protected Vehicle() {
    }

    // Original constructor
    public Vehicle(
            int vehicleId,
            User user,
            String make,
            String model,
            int year,
            String type) {

        this.vehicleId = vehicleId;
        this.user = user;
        this.make = make;
        this.model = model;
        this.year = year;
        this.type = type;
    }

    public int getVehicleId() {
        return vehicleId;
    }

    public User getUser() {
        return user;
    }

    public String getMake() {
        return make;
    }

    public String getModel() {
        return model;
    }

    public int getYear() {
        return year;
    }

    public String getType() {
        return type;
    }
}
