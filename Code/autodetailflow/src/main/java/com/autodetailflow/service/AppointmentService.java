package com.autodetailflow.service;

import com.autodetailflow.model.Appointment;
import com.autodetailflow.model.DetailingPackage;
import com.autodetailflow.model.User;
import com.autodetailflow.model.Vehicle;

import com.autodetailflow.repository.AppointmentRepository;
import com.autodetailflow.repository.UserRepository;
import com.autodetailflow.repository.VehicleRepository;
import com.autodetailflow.repository.DetailingPackageRepository;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {

    private final List<Appointment> appointments =
            new ArrayList<>();

    private final AvailabilityService availabilityService;

    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final DetailingPackageRepository packageRepository;

    // Constructor used by existing unit tests
    public AppointmentService(
            AvailabilityService availabilityService) {

        this.availabilityService = availabilityService;

        this.appointmentRepository = null;
        this.userRepository = null;
        this.vehicleRepository = null;
        this.packageRepository = null;
    }

    // Constructor used by Spring Boot
    @Autowired
    public AppointmentService(
            AvailabilityService availabilityService,
            AppointmentRepository appointmentRepository,
            UserRepository userRepository,
            VehicleRepository vehicleRepository,
            DetailingPackageRepository packageRepository) {

        this.availabilityService = availabilityService;

        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
        this.vehicleRepository = vehicleRepository;
        this.packageRepository = packageRepository;
    }

    // Tells the controller whether SQLite is enabled
    public boolean isDatabaseEnabled() {

        return appointmentRepository != null;
    }

    // Returns all appointments
    @Transactional(readOnly = true)
    public synchronized List<Appointment> getAllAppointments() {

        if (isDatabaseEnabled()) {

            return appointmentRepository.findAll();
        }

        return new ArrayList<>(appointments);
    }

    // Adds an appointment if the requested time is available
    @Transactional
    public synchronized void addAppointment(
            Appointment appointment) {

        if (appointment == null ||
                appointment.getAppointmentDateTime() == null ||
                appointment.getDetailingPackage() == null) {

            throw new IllegalArgumentException(
                    "Appointment information is incomplete"
            );
        }

        LocalDateTime requestedStart =
                appointment.getAppointmentDateTime();

        int requestedDuration =
                appointment.getDetailingPackage()
                        .getPackageDuration();

        if (requestedDuration <= 0) {

            throw new IllegalArgumentException(
                    "Appointment duration must be positive"
            );
        }

        // Only active appointments reserve time
        if (availabilityService.blocksAvailability(
                appointment.getStatus())) {

            // Reject times blocked by an employee
            if (availabilityService.isBlocked(
                    requestedStart,
                    requestedDuration)) {

                throw new IllegalArgumentException(
                        "This appointment time is blocked by an employee"
                );
            }

            // Reject overlapping appointments
            for (Appointment existing : getAllAppointments()) {

                if (availabilityService.blocksAvailability(
                        existing.getStatus())) {

                    LocalDateTime existingStart =
                            existing.getAppointmentDateTime();

                    int existingDuration =
                            existing.getDetailingPackage()
                                    .getPackageDuration();

                    boolean available =
                            availabilityService.isTimeAvailable(
                                    requestedStart,
                                    requestedDuration,
                                    existingStart,
                                    existingDuration
                            );

                    if (!available) {

                        throw new IllegalArgumentException(
                                "This appointment time is already booked"
                        );
                    }
                }
            }
        }

        if (isDatabaseEnabled()) {

            // Save customer and generate a unique customer ID
            userRepository.save(
                    appointment.getUser()
            );

            // Save vehicle and generate a unique vehicle ID
            vehicleRepository.save(
                    appointment.getVehicle()
            );

            // Each package has a fixed ID and base price.
            // Do not overwrite it with vehicle-specific pricing.
            DetailingPackage selectedPackage =
                    appointment.getDetailingPackage();

            if (!packageRepository.existsById(
                    selectedPackage.getPackageId())) {

                packageRepository.save(selectedPackage);
            }

            // Save the appointment with its generated ID
            appointmentRepository.save(appointment);

        } else {

            // Preserve in-memory behavior for existing tests
            appointments.add(appointment);
        }
    }

    // Finds an appointment by ID
    @Transactional(readOnly = true)
    public synchronized Appointment getAppointmentById(
            int appointmentId) {

        if (isDatabaseEnabled()) {

            return appointmentRepository.findById(appointmentId)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Appointment not found"
                            )
                    );
        }

        for (Appointment appointment : appointments) {

            if (appointment.getAppointmentId() == appointmentId) {

                return appointment;
            }
        }

        throw new IllegalArgumentException(
                "Appointment not found"
        );
    }

    // Confirms a pending appointment
    @Transactional
    public synchronized Appointment confirmAppointment(
            int appointmentId) {

        Appointment appointment =
                getAppointmentById(appointmentId);

        if (!appointment.getStatus().equalsIgnoreCase("Pending")) {

            throw new IllegalArgumentException(
                    "Only pending appointments can be confirmed"
            );
        }

        appointment.setStatus("Confirmed");

        if (isDatabaseEnabled()) {

            appointmentRepository.save(appointment);
        }

        return appointment;
    }

    // Declines a pending appointment
    @Transactional
    public synchronized Appointment declineAppointment(
            int appointmentId) {

        Appointment appointment =
                getAppointmentById(appointmentId);

        if (!appointment.getStatus().equalsIgnoreCase("Pending")) {

            throw new IllegalArgumentException(
                    "Only pending appointments can be declined"
            );
        }

        appointment.setStatus("Declined");

        if (isDatabaseEnabled()) {

            appointmentRepository.save(appointment);
        }

        return appointment;
    }

    // Cancels a confirmed or scheduled appointment
    @Transactional
    public synchronized Appointment cancelAppointment(
            int appointmentId) {

        Appointment appointment =
                getAppointmentById(appointmentId);

        String status = appointment.getStatus();

        // Only confirmed or scheduled appointments can be canceled
        if (!"Confirmed".equalsIgnoreCase(status) &&
                !"Scheduled".equalsIgnoreCase(status)) {

            throw new IllegalArgumentException(
                    "Only confirmed or scheduled appointments can be canceled"
            );
        }

        // Update the status without deleting the appointment
        appointment.setStatus("Canceled");

        // Canceled appointments no longer reserve time.
        // The existing availability logic handles this automatically.

        // Preserve the canceled appointment in the database
        if (isDatabaseEnabled()) {

            return appointmentRepository.save(appointment);
        }

        return appointment;
    }

    // Marks a confirmed or scheduled appointment as completed
    @Transactional
    public synchronized Appointment completeAppointment(
            int appointmentId) {

        Appointment appointment =
                getAppointmentById(appointmentId);

        String status = appointment.getStatus();

        // Only confirmed or scheduled appointments can be completed
        if (!"Confirmed".equalsIgnoreCase(status) &&
                !"Scheduled".equalsIgnoreCase(status)) {

            throw new IllegalArgumentException(
                    "Only confirmed or scheduled appointments can be completed"
            );
        }

        // Update the status without deleting appointment information
        appointment.setStatus("Completed");

        // Preserve the completed appointment in the database
        if (isDatabaseEnabled()) {

            return appointmentRepository.save(appointment);
        }

        return appointment;
    }

    // Updates an existing appointment
    @Transactional
    public synchronized Appointment updateAppointment(
            int appointmentId,
            User updatedCustomer,
            Vehicle updatedVehicle,
            DetailingPackage updatedPackage,
            LocalDateTime updatedDateTime,
            String updatedServiceAddress) {

        Appointment appointment =
                getAppointmentById(appointmentId);

        // Only active appointments can be edited
        String status = appointment.getStatus();

        if (!availabilityService.blocksAvailability(status)) {

            throw new IllegalArgumentException(
                    "Only active appointments can be edited"
            );
        }

        // Validate required appointment information
        if (updatedCustomer == null ||
                updatedVehicle == null ||
                updatedPackage == null ||
                updatedDateTime == null ||
                updatedServiceAddress == null ||
                updatedServiceAddress.isBlank()) {

            throw new IllegalArgumentException(
                    "Appointment information is incomplete"
            );
        }

        int updatedDuration =
                updatedPackage.getPackageDuration();

        if (updatedDuration <= 0) {

            throw new IllegalArgumentException(
                    "Appointment duration must be positive"
            );
        }

        // Determine whether the appointment schedule changed
        boolean dateTimeChanged =
                !updatedDateTime.equals(
                        appointment.getAppointmentDateTime()
                );

        boolean durationChanged =
                updatedDuration !=
                        appointment.getDetailingPackage()
                                .getPackageDuration();

        boolean scheduleChanged =
                dateTimeChanged || durationChanged;

        // Validate the new schedule only when it changes
        if (scheduleChanged) {

            validateUpdatedSchedule(
                    appointmentId,
                    updatedDateTime,
                    updatedDuration
            );
        }

        // Determine whether the appointment price should change
        boolean packageChanged =
                updatedPackage.getPackageId() !=
                        appointment.getDetailingPackage()
                                .getPackageId();

        boolean vehicleTypeChanged =
                !updatedVehicle.getType().equalsIgnoreCase(
                        appointment.getVehicle().getType()
                );

        // Validate the selected package and vehicle combination
        double calculatedPrice =
                updatedPackage.calculatePrice(
                        updatedVehicle.getType()
                );

        // Preserve the original price unless pricing details change
        Double updatedPrice =
                appointment.getBookedPrice();

        if (packageChanged ||
                vehicleTypeChanged ||
                updatedPrice == null) {

            updatedPrice = calculatedPrice;
        }

        // Save related information before updating the appointment
        if (isDatabaseEnabled()) {

            updatedCustomer =
                    userRepository.save(updatedCustomer);

            updatedVehicle =
                    vehicleRepository.save(updatedVehicle);

            if (!packageRepository.existsById(
                    updatedPackage.getPackageId())) {

                updatedPackage =
                        packageRepository.save(updatedPackage);

            } else {

                updatedPackage =
                        packageRepository.findById(
                                updatedPackage.getPackageId()
                        ).orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Detailing package not found"
                                )
                        );
            }
        }

        // Update appointment information
        appointment.setUser(updatedCustomer);

        appointment.setVehicle(updatedVehicle);

        appointment.setDetailingPackage(updatedPackage);

        appointment.setAppointmentDateTime(updatedDateTime);

        appointment.setServiceAddress(
                updatedServiceAddress.trim()
        );

        appointment.setBookedPrice(updatedPrice);

        // The original appointment ID and status are preserved

        if (isDatabaseEnabled()) {

            return appointmentRepository.save(appointment);
        }

        return appointment;
    }

    // Validates an edited appointment's new schedule
    private void validateUpdatedSchedule(
            int appointmentId,
            LocalDateTime requestedStart,
            int requestedDuration) {

        if (requestedStart.isBefore(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "Appointment cannot be scheduled in the past"
            );
        }

        LocalDateTime requestedEnd =
                requestedStart.plusMinutes(requestedDuration);

        LocalTime openingTime =
                LocalTime.of(9, 0);

        LocalTime closingTime =
                LocalTime.of(17, 0);

        // Verify that the appointment fits within business hours
        if (requestedStart.toLocalTime().isBefore(openingTime) ||
                requestedEnd.toLocalTime().isAfter(closingTime) ||
                !requestedStart.toLocalDate().equals(
                        requestedEnd.toLocalDate()
                )) {

            throw new IllegalArgumentException(
                    "Appointment must fit within business hours (9 AM - 5 PM)"
            );
        }

        // Reject times blocked by an employee
        if (availabilityService.isBlocked(
                requestedStart,
                requestedDuration)) {

            throw new IllegalArgumentException(
                    "This appointment time is blocked by an employee"
            );
        }

        // Check for overlapping appointments
        for (Appointment existing : getAllAppointments()) {

            // Skip the appointment currently being edited
            if (existing.getAppointmentId() == appointmentId) {

                continue;
            }

            // Ignore inactive appointments
            if (!availabilityService.blocksAvailability(
                    existing.getStatus())) {

                continue;
            }

            LocalDateTime existingStart =
                    existing.getAppointmentDateTime();

            int existingDuration =
                    existing.getDetailingPackage()
                            .getPackageDuration();

            boolean available =
                    availabilityService.isTimeAvailable(
                            requestedStart,
                            requestedDuration,
                            existingStart,
                            existingDuration
                    );

            if (!available) {

                throw new IllegalArgumentException(
                        "This appointment time is already booked"
                );
            }
        }
    }
}