package com.autodetailflow.service;

import com.autodetailflow.controller.AppointmentController;
import com.autodetailflow.model.Appointment;
import com.autodetailflow.model.User;
import com.autodetailflow.model.Vehicle;
import com.autodetailflow.model.DetailingPackage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AppointmentCompletionTest {

    private AvailabilityService availabilityService;
    private AppointmentService appointmentService;
    private AppointmentController appointmentController;
    private LocalDateTime appointmentTime;

    @BeforeEach
    void setUp() {

        availabilityService = new AvailabilityService();

        appointmentService =
                new AppointmentService(availabilityService);

        appointmentController =
                new AppointmentController(appointmentService);

        appointmentTime = LocalDateTime.now()
                .minusDays(1)
                .toLocalDate()
                .atTime(11, 0);
    }

    // Creates an appointment for testing
    private Appointment createAppointment(int id, String status) {

        User customer = new User(
                id,
                "Test Customer",
                "test@example.com",
                "6195550100",
                "Customer"
        );

        Vehicle vehicle = new Vehicle(
                id,
                customer,
                "Toyota",
                "Camry",
                2024,
                "Sedan"
        );

        DetailingPackage detailingPackage = new DetailingPackage(
                2,
                "Full Interior",
                "Complete interior detailing",
                179.00,
                120
        );

        Appointment appointment = new Appointment(
                id,
                customer,
                vehicle,
                detailingPackage,
                appointmentTime,
                "123 Test Street"
        );

        appointment.setStatus(status);
        appointment.setBookedPrice(179.00);

        appointmentService.addAppointment(appointment);

        return appointment;
    }

    @Test
    void confirmedAppointmentCanBeCompleted() {

        createAppointment(1, "Confirmed");

        Appointment completed =
                appointmentService.completeAppointment(1);

        assertEquals("Completed", completed.getStatus());
    }

    @Test
    void scheduledAppointmentCanBeCompleted() {

        createAppointment(1, "Scheduled");

        Appointment completed =
                appointmentService.completeAppointment(1);

        assertEquals("Completed", completed.getStatus());
    }

    @Test
    void pendingAppointmentCannotBeCompleted() {

        Appointment appointment =
                createAppointment(1, "Pending");

        assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.completeAppointment(1)
        );

        assertEquals("Pending", appointment.getStatus());
    }

    @Test
    void canceledAppointmentCannotBeCompleted() {

        Appointment appointment =
                createAppointment(1, "Canceled");

        assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.completeAppointment(1)
        );

        assertEquals("Canceled", appointment.getStatus());
    }

    @Test
    void declinedAppointmentCannotBeCompleted() {

        Appointment appointment =
                createAppointment(1, "Declined");

        assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.completeAppointment(1)
        );

        assertEquals("Declined", appointment.getStatus());
    }

    @Test
    void completedAppointmentCannotBeCompletedAgain() {

        createAppointment(1, "Confirmed");

        appointmentService.completeAppointment(1);

        assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.completeAppointment(1)
        );

        assertEquals(
                "Completed",
                appointmentService.getAppointmentById(1).getStatus()
        );
    }

    @Test
    void nonexistentAppointmentCannotBeCompleted() {

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.completeAppointment(999)
        );

        assertEquals("Appointment not found", error.getMessage());
    }

    @Test
    void completionPreservesAppointmentId() {

        createAppointment(1, "Confirmed");

        Appointment completed =
                appointmentService.completeAppointment(1);

        assertEquals(1, completed.getAppointmentId());
    }

    @Test
    void completionPreservesCustomerInformation() {

        Appointment original =
                createAppointment(1, "Confirmed");

        User customer = original.getUser();

        Appointment completed =
                appointmentService.completeAppointment(1);

        assertSame(customer, completed.getUser());
    }

    @Test
    void completionPreservesVehicleInformation() {

        Appointment original =
                createAppointment(1, "Confirmed");

        Vehicle vehicle = original.getVehicle();

        Appointment completed =
                appointmentService.completeAppointment(1);

        assertSame(vehicle, completed.getVehicle());
    }

    @Test
    void completionPreservesDetailingPackage() {

        Appointment original =
                createAppointment(1, "Confirmed");

        DetailingPackage detailingPackage =
                original.getDetailingPackage();

        Appointment completed =
                appointmentService.completeAppointment(1);

        assertSame(
                detailingPackage,
                completed.getDetailingPackage()
        );
    }

    @Test
    void completionPreservesBookedPrice() {

        createAppointment(1, "Confirmed");

        Appointment completed =
                appointmentService.completeAppointment(1);

        assertEquals(
                179.00,
                completed.getBookedPrice(),
                0.001
        );
    }

    @Test
    void completionPreservesAppointmentDateTime() {

        createAppointment(1, "Confirmed");

        Appointment completed =
                appointmentService.completeAppointment(1);

        assertEquals(
                appointmentTime,
                completed.getAppointmentDateTime()
        );
    }

    @Test
    void completionPreservesServiceAddress() {

        createAppointment(1, "Confirmed");

        Appointment completed =
                appointmentService.completeAppointment(1);

        assertEquals(
                "123 Test Street",
                completed.getServiceAddress()
        );
    }

    @Test
    void completedAppointmentRemainsInHistory() {

        createAppointment(1, "Confirmed");

        appointmentService.completeAppointment(1);

        assertEquals(
                1,
                appointmentService.getAllAppointments().size()
        );

        assertEquals(
                "Completed",
                appointmentService.getAllAppointments()
                        .get(0).getStatus()
        );
    }

    @Test
    void completedAppointmentDoesNotBlockAvailability() {

        createAppointment(1, "Confirmed");

        Appointment completed =
                appointmentService.completeAppointment(1);

        assertFalse(
                availabilityService.blocksAvailability(
                        completed.getStatus()
                )
        );
    }

    @Test
    void completedAppointmentCannotBeCanceled() {

        createAppointment(1, "Confirmed");

        appointmentService.completeAppointment(1);

        assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.cancelAppointment(1)
        );
    }

    @Test
    void completedAppointmentCannotBeConfirmedAgain() {

        createAppointment(1, "Confirmed");

        appointmentService.completeAppointment(1);

        assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.confirmAppointment(1)
        );
    }

    @Test
    void controllerReturnsSuccessWhenAppointmentIsCompleted() {

        createAppointment(1, "Confirmed");

        ResponseEntity<Map<String, Object>> response =
                appointmentController.completeAppointment(1);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                "Appointment completed successfully",
                response.getBody().get("message")
        );

        assertEquals(
                1,
                response.getBody().get("appointmentId")
        );

        assertEquals(
                "Completed",
                response.getBody().get("status")
        );
    }

    @Test
    void controllerRejectsPendingAppointmentCompletion() {

        createAppointment(1, "Pending");

        ResponseEntity<Map<String, Object>> response =
                appointmentController.completeAppointment(1);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                "Only confirmed or scheduled appointments can be completed",
                response.getBody().get("message")
        );
    }

    @Test
    void controllerReturnsNotFoundForMissingAppointment() {

        ResponseEntity<Map<String, Object>> response =
                appointmentController.completeAppointment(999);

        assertEquals(
                HttpStatus.NOT_FOUND,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                "Appointment not found",
                response.getBody().get("message")
        );
    }
}