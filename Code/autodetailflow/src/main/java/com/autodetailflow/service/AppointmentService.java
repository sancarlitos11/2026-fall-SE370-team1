
package com.autodetailflow.service;

import com.autodetailflow.model.Appointment;
import java.time.LocalDateTime;
import com.autodetailflow.dao.AppointmentDAOInterface;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AppointmentService {

    private final AppointmentDAOInterface appointmentDAO;

    private final AvailabilityService availabilityService;

    public AppointmentService(
            AppointmentDAOInterface appointmentDAO,
            AvailabilityService availabilityService) {

        this.appointmentDAO = appointmentDAO;

        this.availabilityService = availabilityService;
    }

    // Returns all appointments
    public synchronized List<Appointment> getAllAppointments() {
        return appointmentDAO.getAllAppointments();
    }

    // Adds a new appointment if the time is available
    public synchronized void addAppointment(
            Appointment appointment) {

        if (appointment == null ||
                appointment.getAppointmentDateTime() == null ||
                appointment.getDetailingPackage() == null) {

            throw new IllegalArgumentException(
                    "Appointment information is incomplete"
            );
        }

        if (appointment.getStatus() == null || appointmentDAO.getAppointment(appointment.getAppointmentId()) != null) {
            throw new IllegalArgumentException("Invalid status or duplicate appointment ID");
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

        checkAvailable(appointment);
        appointmentDAO.saveAppointment(appointment);
    }

    // Finds an appointment using its ID
    public synchronized Appointment getAppointmentById(
            int appointmentId) {

        Appointment appointment = appointmentDAO.getAppointment(appointmentId);
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment not found");
        }
        return appointment;
    }

    // Confirms a pending appointment request
    public synchronized Appointment confirmAppointment(
            int appointmentId) {

        Appointment appointment =
                getAppointmentById(appointmentId);

        // Only pending appointments can be confirmed
        if (!appointment.getStatus().equalsIgnoreCase("Pending")) {

            throw new IllegalArgumentException(
                    "Only pending appointments can be confirmed"
            );
        }

        checkAvailable(appointment);
        appointment.setStatus("Confirmed");
        appointmentDAO.saveAppointment(appointment);

        return appointment;
    }

    // Declines a pending appointment request
    public synchronized Appointment declineAppointment(
            int appointmentId) {

        Appointment appointment =
                getAppointmentById(appointmentId);

        // Only pending appointments can be declined
        if (!appointment.getStatus().equalsIgnoreCase("Pending")) {

            throw new IllegalArgumentException(
                    "Only pending appointments can be declined"
            );
        }

        appointment.setStatus("Declined");
        appointmentDAO.saveAppointment(appointment);

        return appointment;
    }
    // Check employee blocks and overlapping appointments, excluding the appointment being updated.
    private void checkAvailable(Appointment appointment) {
        LocalDateTime requestedStart = appointment.getAppointmentDateTime();
        int requestedDuration = appointment.getDetailingPackage().getPackageDuration();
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
            for (Appointment existing : appointmentDAO.getAllAppointments()) {
                if (existing.getAppointmentId() == appointment.getAppointmentId()) continue;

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

    }

    public synchronized Appointment cancelAppointment(int appointmentId) {
        Appointment appointment = getAppointmentById(appointmentId);
        if (!availabilityService.blocksAvailability(appointment.getStatus())) {
            throw new IllegalArgumentException("Only active appointments can be cancelled");
        }
        appointment.setStatus("Cancelled");
        appointmentDAO.saveAppointment(appointment);
        return appointment;
    }

    public synchronized Appointment completeAppointment(int appointmentId) {
        Appointment appointment = getAppointmentById(appointmentId);
        if (!"Confirmed".equalsIgnoreCase(appointment.getStatus()) &&
                !"Scheduled".equalsIgnoreCase(appointment.getStatus())) {
            throw new IllegalArgumentException("Only confirmed appointments can be completed");
        }
        appointment.setStatus("Completed");
        appointmentDAO.saveAppointment(appointment);
        return appointment;
    }

    public synchronized Appointment rescheduleAppointment(int appointmentId, LocalDateTime newTime, String address) {
        Appointment existing = getAppointmentById(appointmentId);
        if (!availabilityService.blocksAvailability(existing.getStatus()) || newTime == null || newTime.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Invalid appointment time or status");
        }
        int duration = existing.getDetailingPackage().getPackageDuration();
        if (newTime.isBefore(newTime.toLocalDate().atTime(9, 0)) ||
                newTime.plusMinutes(duration).isAfter(newTime.toLocalDate().atTime(17, 0))) {
            throw new IllegalArgumentException("Appointment must be within business hours");
        }
        String newAddress = address == null ? existing.getServiceAddress() : address.trim();
        if (newAddress == null || newAddress.isBlank()) {
            throw new IllegalArgumentException("Service address is required");
        }
        Appointment updated = new Appointment(appointmentId, existing.getUser(), existing.getVehicle(),
                existing.getDetailingPackage(), newTime, newAddress);
        updated.setStatus(existing.getStatus());
        checkAvailable(updated);
        appointmentDAO.saveAppointment(updated);
        return updated;
    }

    public synchronized void deleteAppointment(int appointmentId) {
        getAppointmentById(appointmentId);
        appointmentDAO.deleteAppointment(appointmentId);
    }
}
