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

class AppointmentCancellationTest {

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

        appointmentTime =
                LocalDateTime.now()
                        .plusDays(7)
                        .toLocalDate()
                        .atTime(11, 0);
    }

    // Creates an appointment for testing
    private Appointment createAppointment(
            int id,
            String status) {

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

        DetailingPackage detailingPackage =
                new DetailingPackage(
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

    // Test 1: Cancel a confirmed appointment
    @Test
    void testCancelConfirmedAppointment() {

        createAppointment(1, "Confirmed");

        Appointment canceled =
                appointmentService.cancelAppointment(1);

        assertEquals("Canceled", canceled.getStatus());
    }

    // Test 2: Cancel a scheduled appointment
    @Test
    void testCancelScheduledAppointment() {

        createAppointment(1, "Scheduled");

        Appointment canceled =
                appointmentService.cancelAppointment(1);

        assertEquals("Canceled", canceled.getStatus());
    }

    // Test 3: Pending appointments cannot be canceled
    @Test
    void testCannotCancelPendingAppointment() {

        Appointment appointment =
                createAppointment(1, "Pending");

        assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.cancelAppointment(1)
        );

        assertEquals("Pending", appointment.getStatus());
    }

    // Test 4: Declined appointments cannot be canceled
    @Test
    void testCannotCancelDeclinedAppointment() {

        Appointment appointment =
                createAppointment(1, "Declined");

        assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.cancelAppointment(1)
        );

        assertEquals("Declined", appointment.getStatus());
    }

    // Test 5: Completed appointments cannot be canceled
    @Test
    void testCannotCancelCompletedAppointment() {

        Appointment appointment =
                createAppointment(1, "Completed");

        assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.cancelAppointment(1)
        );

        assertEquals("Completed", appointment.getStatus());
    }

    // Test 6: An appointment cannot be canceled twice
    @Test
    void testCannotCancelAppointmentTwice() {

        createAppointment(1, "Confirmed");

        appointmentService.cancelAppointment(1);

        assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.cancelAppointment(1)
        );
    }

    // Test 7: Reject nonexistent appointment IDs
    @Test
    void testCannotCancelNonexistentAppointment() {

        IllegalArgumentException error =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.cancelAppointment(999)
                );

        assertEquals(
                "Appointment not found",
                error.getMessage()
        );
    }

    // Test 8: Preserve the original appointment ID
    @Test
    void testCancellationPreservesAppointmentId() {

        createAppointment(1, "Confirmed");

        Appointment canceled =
                appointmentService.cancelAppointment(1);

        assertEquals(1, canceled.getAppointmentId());
    }

    // Test 9: Preserve the original customer information
    @Test
    void testCancellationPreservesCustomerInformation() {

        createAppointment(1, "Confirmed");

        Appointment canceled =
                appointmentService.cancelAppointment(1);

        assertEquals(
                "Test Customer",
                canceled.getUser().getName()
        );

        assertEquals(
                "test@example.com",
                canceled.getUser().getEmail()
        );
    }

    // Test 10: Preserve the original vehicle information
    @Test
    void testCancellationPreservesVehicleInformation() {

        createAppointment(1, "Confirmed");

        Appointment canceled =
                appointmentService.cancelAppointment(1);

        assertEquals(
                "Toyota",
                canceled.getVehicle().getMake()
        );

        assertEquals(
                "Camry",
                canceled.getVehicle().getModel()
        );
    }

    // Test 11: Preserve the original price
    @Test
    void testCancellationPreservesBookedPrice() {

        createAppointment(1, "Confirmed");

        Appointment canceled =
                appointmentService.cancelAppointment(1);

        assertEquals(
                179.00,
                canceled.getBookedPrice(),
                0.001
        );
    }

    // Test 12: Preserve the original date and service address
    @Test
    void testCancellationPreservesAppointmentDetails() {

        createAppointment(1, "Confirmed");

        Appointment canceled =
                appointmentService.cancelAppointment(1);

        assertEquals(
                appointmentTime,
                canceled.getAppointmentDateTime()
        );

        assertEquals(
                "123 Test Street",
                canceled.getServiceAddress()
        );

        assertEquals(
                2,
                canceled.getDetailingPackage().getPackageId()
        );
    }

    // Test 13: Canceled appointments remain in history
    @Test
    void testCanceledAppointmentRemainsInHistory() {

        createAppointment(1, "Confirmed");

        appointmentService.cancelAppointment(1);

        assertEquals(
                1,
                appointmentService.getAllAppointments().size()
        );

        assertEquals(
                "Canceled",
                appointmentService
                        .getAppointmentById(1)
                        .getStatus()
        );
    }

    // Test 14: Canceled appointments do not block availability
    @Test
    void testCanceledAppointmentDoesNotBlockAvailability() {

        createAppointment(1, "Confirmed");

        Appointment canceled =
                appointmentService.cancelAppointment(1);

        assertFalse(
                availabilityService.blocksAvailability(
                        canceled.getStatus()
                )
        );
    }

    // Test 15: Another customer can book the released time
    @Test
    void testCanceledTimeCanBeBookedAgain() {

        createAppointment(1, "Confirmed");

        // The time is unavailable before cancellation
        assertThrows(
                IllegalArgumentException.class,
                () -> createAppointment(2, "Pending")
        );

        appointmentService.cancelAppointment(1);

        // The same time becomes available after cancellation
        assertDoesNotThrow(
                () -> createAppointment(2, "Pending")
        );

        assertEquals(
                2,
                appointmentService.getAllAppointments().size()
        );

        assertEquals(
                "Pending",
                appointmentService
                        .getAppointmentById(2)
                        .getStatus()
        );
    }

    // Test 16: Controller returns success for cancellation
    @Test
    void testCancelAppointmentApiSuccess() {

        createAppointment(1, "Confirmed");

        ResponseEntity<Map<String, Object>> response =
                appointmentController.cancelAppointment(1);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                "Canceled",
                response.getBody().get("status")
        );

        assertEquals(
                1,
                response.getBody().get("appointmentId")
        );

        assertEquals(
                "Appointment canceled successfully",
                response.getBody().get("message")
        );
    }

    // Test 17: Controller rejects invalid cancellation
    @Test
    void testCancelAppointmentApiBadRequest() {

        createAppointment(1, "Pending");

        ResponseEntity<Map<String, Object>> response =
                appointmentController.cancelAppointment(1);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode()
        );
    }

    // Test 18: Controller returns 404 for nonexistent appointment
    @Test
    void testCancelAppointmentApiNotFound() {

        ResponseEntity<Map<String, Object>> response =
                appointmentController.cancelAppointment(999);

        assertEquals(
                HttpStatus.NOT_FOUND,
                response.getStatusCode()
        );
    }
}