package com.autodetailflow;

import com.autodetailflow.controller.AppointmentController;
import com.autodetailflow.controller.AppointmentController.BookingRequest;
import com.autodetailflow.model.Appointment;
import com.autodetailflow.service.AppointmentService;
import com.autodetailflow.service.AvailabilityService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

public class AppointmentEditingTest {

    private AppointmentController controller;
    private AppointmentService appointmentService;
    private AvailabilityService availabilityService;

    @BeforeEach
    public void setUp() {

        availabilityService = new AvailabilityService();

        appointmentService =
                new AppointmentService(availabilityService);

        controller =
                new AppointmentController(appointmentService);
    }

    // Returns a future appointment date
    private LocalDateTime futureDate(int hour) {

        return LocalDate.now()
                .plusDays(1)
                .atTime(hour, 0);
    }

    // Creates a valid booking request
    private BookingRequest createBookingRequest(
            LocalDateTime dateTime) {

        BookingRequest request = new BookingRequest();

        request.setName("Carlos Garcia");
        request.setEmail("carlos@example.com");
        request.setPhoneNumber("6195551234");

        request.setMake("Nissan");
        request.setModel("Altima");
        request.setYear(2017);
        request.setType("Sedan");

        request.setServiceAddress(
                "123 Main Street, San Diego, CA 92101"
        );

        request.setPackageId(2);
        request.setAppointmentDateTime(dateTime);

        return request;
    }

    // Creates an appointment and returns its ID
    private int createAppointment(int hour) {

        ResponseEntity<Map<String, Object>> response =
                controller.createAppointment(
                        createBookingRequest(futureDate(hour))
                );

        assertEquals(
                HttpStatus.CREATED,
                response.getStatusCode()
        );

        return (Integer) response.getBody()
                .get("appointmentId");
    }

    // Test 1: Employee can edit customer information
    @Test
    public void testEditCustomerInformation() {

        int id = createAppointment(11);

        BookingRequest request =
                createBookingRequest(futureDate(11));

        request.setName("Jane Smith");
        request.setEmail("jane@example.com");
        request.setPhoneNumber("6195559876");

        assertEquals(
                HttpStatus.OK,
                controller.updateAppointment(id, request)
                        .getStatusCode()
        );

        Appointment appointment =
                appointmentService.getAppointmentById(id);

        assertEquals(
                "Jane Smith",
                appointment.getUser().getName()
        );

        assertEquals(
                "jane@example.com",
                appointment.getUser().getEmail()
        );

        assertEquals(
                "6195559876",
                appointment.getUser().getPhoneNumber()
        );

        assertEquals(id, appointment.getAppointmentId());
        assertEquals("Pending", appointment.getStatus());

        assertEquals(
                1,
                appointmentService.getAllAppointments().size()
        );
    }

    // Test 2: Employee can edit the service address
    @Test
    public void testEditServiceAddress() {

        int id = createAppointment(11);

        BookingRequest request =
                createBookingRequest(futureDate(11));

        request.setServiceAddress(
                "456 Oak Street, Chula Vista, CA 91910"
        );

        assertEquals(
                HttpStatus.OK,
                controller.updateAppointment(id, request)
                        .getStatusCode()
        );

        assertEquals(
                "456 Oak Street, Chula Vista, CA 91910",
                appointmentService.getAppointmentById(id)
                        .getServiceAddress()
        );
    }

    // Test 3: Appointment does not conflict with itself
    @Test
    public void testKeepOriginalAppointmentTime() {

        int id = createAppointment(11);

        BookingRequest request =
                createBookingRequest(futureDate(11));

        assertEquals(
                HttpStatus.OK,
                controller.updateAppointment(id, request)
                        .getStatusCode()
        );

        assertEquals(
                futureDate(11),
                appointmentService.getAppointmentById(id)
                        .getAppointmentDateTime()
        );
    }

    // Test 4: Employee can reschedule to an available time
    @Test
    public void testRescheduleToAvailableTime() {

        int id = createAppointment(11);

        BookingRequest request =
                createBookingRequest(futureDate(13));

        assertEquals(
                HttpStatus.OK,
                controller.updateAppointment(id, request)
                        .getStatusCode()
        );

        assertEquals(
                futureDate(13),
                appointmentService.getAppointmentById(id)
                        .getAppointmentDateTime()
        );

        // Original time should become available again
        assertEquals(
                HttpStatus.CREATED,
                controller.createAppointment(
                        createBookingRequest(futureDate(11))
                ).getStatusCode()
        );
    }

    // Test 5: Reject rescheduling to an occupied time
    @Test
    public void testRescheduleToOccupiedTimeRejected() {

        int firstId = createAppointment(9);
        createAppointment(13);

        BookingRequest request =
                createBookingRequest(futureDate(13));

        request.setName("Changed Customer");

        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.updateAppointment(firstId, request)
                        .getStatusCode()
        );

        // Failed edits must preserve the original information
        Appointment appointment =
                appointmentService.getAppointmentById(firstId);

        assertEquals(
                futureDate(9),
                appointment.getAppointmentDateTime()
        );

        assertEquals(
                "Carlos Garcia",
                appointment.getUser().getName()
        );

        assertEquals(
                2,
                appointmentService.getAllAppointments().size()
        );
    }

    // Test 6: Reject rescheduling to a blocked time
    @Test
    public void testRescheduleToBlockedTimeRejected() {

        int id = createAppointment(9);

        availabilityService.blockTime(
                futureDate(13),
                futureDate(15)
        );

        BookingRequest request =
                createBookingRequest(futureDate(13));

        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.updateAppointment(id, request)
                        .getStatusCode()
        );

        assertEquals(
                futureDate(9),
                appointmentService.getAppointmentById(id)
                        .getAppointmentDateTime()
        );
    }

    // Test 7: Reject rescheduling outside business hours
    @Test
    public void testRescheduleOutsideBusinessHoursRejected() {

        int id = createAppointment(11);

        BookingRequest beforeOpening =
                createBookingRequest(futureDate(7));

        BookingRequest afterClosing =
                createBookingRequest(futureDate(16));

        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.updateAppointment(id, beforeOpening)
                        .getStatusCode()
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.updateAppointment(id, afterClosing)
                        .getStatusCode()
        );

        assertEquals(
                futureDate(11),
                appointmentService.getAppointmentById(id)
                        .getAppointmentDateTime()
        );
    }

    // Test 8: Reject rescheduling to a past date
    @Test
    public void testRescheduleToPastDateRejected() {

        int id = createAppointment(11);

        BookingRequest request =
                createBookingRequest(
                        LocalDate.now()
                                .minusDays(1)
                                .atTime(11, 0)
                );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.updateAppointment(id, request)
                        .getStatusCode()
        );

        assertEquals(
                futureDate(11),
                appointmentService.getAppointmentById(id)
                        .getAppointmentDateTime()
        );
    }

    // Test 9: Changing the package recalculates the price
    @Test
    public void testChangingPackageRecalculatesPrice() {

        int id = createAppointment(11);

        BookingRequest request =
                createBookingRequest(futureDate(11));

        // Change Full Interior ($179) to Elite ($279)
        request.setPackageId(4);

        ResponseEntity<Map<String, Object>> response =
                controller.updateAppointment(id, request);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        Appointment appointment =
                appointmentService.getAppointmentById(id);

        assertEquals(
                "Elite Package",
                appointment.getDetailingPackage()
                        .getPackageName()
        );

        assertEquals(
                279.00,
                appointment.getBookedPrice(),
                0.001
        );

        assertEquals(
                279.00,
                (Double) response.getBody().get("price"),
                0.001
        );
    }

    // Test 10: Changing the vehicle category recalculates price
    @Test
    public void testChangingVehicleCategoryRecalculatesPrice() {

        int id = createAppointment(11);

        BookingRequest request =
                createBookingRequest(futureDate(11));

        request.setMake("Ford");
        request.setModel("Bronco");
        request.setYear(2024);
        request.setType("Large SUV");

        assertEquals(
                HttpStatus.OK,
                controller.updateAppointment(id, request)
                        .getStatusCode()
        );

        Appointment appointment =
                appointmentService.getAppointmentById(id);

        assertEquals(
                "Ford",
                appointment.getVehicle().getMake()
        );

        assertEquals(
                "Bronco",
                appointment.getVehicle().getModel()
        );

        assertEquals(
                2024,
                appointment.getVehicle().getYear()
        );

        assertEquals(
                "Large SUV",
                appointment.getVehicle().getType()
        );

        assertEquals(
                199.00,
                appointment.getBookedPrice(),
                0.001
        );
    }

    // Test 11: Reject incorrect vehicle classification
    @Test
    public void testIncorrectVehicleClassificationRejected() {

        int id = createAppointment(11);

        BookingRequest request =
                createBookingRequest(futureDate(11));

        request.setMake("Ford");
        request.setModel("Bronco");
        request.setType("Sedan");

        ResponseEntity<Map<String, Object>> response =
                controller.updateAppointment(id, request);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode()
        );

        assertTrue(
                ((String) response.getBody().get("message"))
                        .contains("Incorrect vehicle type")
        );

        assertEquals(
                "Nissan",
                appointmentService.getAppointmentById(id)
                        .getVehicle().getMake()
        );
    }

    // Test 12: Declined appointments cannot be edited
    @Test
    public void testEditingDeclinedAppointmentRejected() {

        int id = createAppointment(11);

        assertEquals(
                HttpStatus.OK,
                controller.declineAppointment(id)
                        .getStatusCode()
        );

        BookingRequest request =
                createBookingRequest(futureDate(13));

        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.updateAppointment(id, request)
                        .getStatusCode()
        );

        assertEquals(
                "Declined",
                appointmentService.getAppointmentById(id)
                        .getStatus()
        );
    }

    // Test 13: Nonexistent appointments cannot be edited
    @Test
    public void testEditingNonexistentAppointmentRejected() {

        BookingRequest request =
                createBookingRequest(futureDate(11));

        assertEquals(
                HttpStatus.NOT_FOUND,
                controller.updateAppointment(999, request)
                        .getStatusCode()
        );

        assertTrue(
                appointmentService.getAllAppointments().isEmpty()
        );
    }

    // Test 14: Editing preserves confirmed status
    @Test
    public void testConfirmedStatusPreservedAfterEditing() {

        int id = createAppointment(11);

        assertEquals(
                HttpStatus.OK,
                controller.confirmAppointment(id)
                        .getStatusCode()
        );

        BookingRequest request =
                createBookingRequest(futureDate(13));

        assertEquals(
                HttpStatus.OK,
                controller.updateAppointment(id, request)
                        .getStatusCode()
        );

        Appointment appointment =
                appointmentService.getAppointmentById(id);

        assertEquals("Confirmed", appointment.getStatus());

        assertEquals(id, appointment.getAppointmentId());

        assertEquals(
                futureDate(13),
                appointment.getAppointmentDateTime()
        );
    }

    // Test 15: Unrelated edits preserve the original booked price
    @Test
    public void testOriginalBookedPricePreserved() {

        int id = createAppointment(11);

        // Simulate a previously quoted price
        appointmentService.getAppointmentById(id)
                .setBookedPrice(159.00);

        BookingRequest request =
                createBookingRequest(futureDate(11));

        request.setPhoneNumber("6195550000");

        assertEquals(
                HttpStatus.OK,
                controller.updateAppointment(id, request)
                        .getStatusCode()
        );

        assertEquals(
                159.00,
                appointmentService.getAppointmentById(id)
                        .getBookedPrice(),
                0.001
        );
    }

    // Test 16: Reject missing required information
    @Test
    public void testMissingRequiredInformationRejected() {

        int id = createAppointment(11);

        BookingRequest request =
                createBookingRequest(futureDate(11));

        request.setName("");

        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.updateAppointment(id, request)
                        .getStatusCode()
        );

        assertEquals(
                "Carlos Garcia",
                appointmentService.getAppointmentById(id)
                        .getUser().getName()
        );
    }

    // Test 17: Reject package changes that create overlaps
    @Test
    public void testLongerPackageOverlapRejected() {

        int firstId = createAppointment(9);
        createAppointment(11);

        BookingRequest request =
                createBookingRequest(futureDate(9));

        // Ceramic lasts four hours instead of two
        request.setPackageId(1);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.updateAppointment(firstId, request)
                        .getStatusCode()
        );

        Appointment appointment =
                appointmentService.getAppointmentById(firstId);

        assertEquals(
                2,
                appointment.getDetailingPackage().getPackageId()
        );

        assertEquals(
                179.00,
                appointment.getBookedPrice(),
                0.001
        );
    }

    // Test 18: Allow longer package without an overlap
    @Test
    public void testLongerPackageWithoutOverlapAccepted() {

        int id = createAppointment(9);

        BookingRequest request =
                createBookingRequest(futureDate(9));

        request.setPackageId(1);

        assertEquals(
                HttpStatus.OK,
                controller.updateAppointment(id, request)
                        .getStatusCode()
        );

        Appointment appointment =
                appointmentService.getAppointmentById(id);

        assertEquals(
                240,
                appointment.getDetailingPackage()
                        .getPackageDuration()
        );

        assertEquals(
                199.00,
                appointment.getBookedPrice(),
                0.001
        );

        // The extended appointment now occupies 9 AM to 1 PM
        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.createAppointment(
                        createBookingRequest(futureDate(11))
                ).getStatusCode()
        );
    }

    // Test 19: Reject unavailable package and vehicle combination
    @Test
    public void testUnavailablePackageForVehicleRejected() {

        int id = createAppointment(9);

        BookingRequest request =
                createBookingRequest(futureDate(9));

        request.setMake("Honda");
        request.setModel("Odyssey");
        request.setType("Van");
        request.setPackageId(1);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.updateAppointment(id, request)
                        .getStatusCode()
        );

        Appointment appointment =
                appointmentService.getAppointmentById(id);

        assertEquals(
                "Sedan",
                appointment.getVehicle().getType()
        );

        assertEquals(
                2,
                appointment.getDetailingPackage().getPackageId()
        );
    }

    // Test 20: Reject an invalid detailing package
    @Test
    public void testInvalidPackageRejected() {

        int id = createAppointment(11);

        BookingRequest request =
                createBookingRequest(futureDate(11));

        request.setPackageId(99);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.updateAppointment(id, request)
                        .getStatusCode()
        );

        assertEquals(
                2,
                appointmentService.getAppointmentById(id)
                        .getDetailingPackage().getPackageId()
        );
    }
}