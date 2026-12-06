package com.autodetailflow.service;

import com.autodetailflow.model.Appointment;
import com.autodetailflow.model.User;
import com.autodetailflow.model.Vehicle;
import com.autodetailflow.model.DetailingPackage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AppointmentNotificationTest {

    private AvailabilityService availabilityService;
    private AppointmentService appointmentService;
    private EmailNotificationService emailService;

    private LocalDateTime appointmentTime;

    private final String customerEmail =
            "test@example.com";

    @BeforeEach
    void setUp() {

        availabilityService = new AvailabilityService();

        appointmentService =
                new AppointmentService(availabilityService);

        emailService =
                mock(EmailNotificationService.class);

        appointmentService.setEmailNotificationService(
                emailService
        );

        appointmentService.setEmailTemplateService(
                new EmailTemplateService()
        );

        appointmentTime =
                LocalDateTime.now()
                        .plusDays(7)
                        .toLocalDate()
                        .atTime(11, 0);

        when(emailService.sendHtmlEmail(
                anyString(),
                anyString(),
                anyString(),
                anyString()
        )).thenReturn(true);
    }

    // Creates a sample appointment
    private Appointment createAppointment(
            int id,
            String status) {

        User customer = new User(
                id,
                "Test Customer",
                customerEmail,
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

    // Verifies that the expected notification was sent
    private void verifyNotification(String subject) {

        verify(emailService).sendHtmlEmail(
                eq(customerEmail),
                eq("AutoDetail Flow - " + subject),
                anyString(),
                anyString()
        );
    }

    // Test 1: New appointment requests trigger an email
    @Test
    void testAppointmentRequestNotification() {

        createAppointment(1, "Pending");

        verifyNotification(
                "Appointment Request Received"
        );
    }

    // Test 2: Confirming an appointment triggers an email
    @Test
    void testConfirmationNotification() {

        createAppointment(1, "Pending");

        clearInvocations(emailService);

        appointmentService.confirmAppointment(1);

        verifyNotification("Appointment Confirmed");
    }

    // Test 3: Declining an appointment triggers an email
    @Test
    void testDeclineNotification() {

        createAppointment(1, "Pending");

        clearInvocations(emailService);

        appointmentService.declineAppointment(1);

        verifyNotification("Appointment Declined");
    }

    // Test 4: Canceling an appointment triggers an email
    @Test
    void testCancellationNotification() {

        createAppointment(1, "Confirmed");

        appointmentService.cancelAppointment(1);

        verifyNotification("Appointment Canceled");
    }

    // Test 5: Rescheduling an appointment triggers an email
    @Test
    void testRescheduleNotification() {

        Appointment appointment =
                createAppointment(1, "Confirmed");

        LocalDateTime newTime =
                appointmentTime.plusHours(2);

        appointmentService.updateAppointment(
                1,
                appointment.getUser(),
                appointment.getVehicle(),
                appointment.getDetailingPackage(),
                newTime,
                appointment.getServiceAddress()
        );

        verifyNotification("Appointment Rescheduled");
    }

    // Test 6: Rescheduling emails contain the new date and time
    @Test
    void testRescheduleEmailDetails() {

        Appointment appointment =
                createAppointment(1, "Confirmed");

        LocalDateTime newTime =
                appointmentTime.plusDays(1)
                        .withHour(13);

        appointmentService.updateAppointment(
                1,
                appointment.getUser(),
                appointment.getVehicle(),
                appointment.getDetailingPackage(),
                newTime,
                appointment.getServiceAddress()
        );

        ArgumentCaptor<String> plainText =
                ArgumentCaptor.forClass(String.class);

        ArgumentCaptor<String> html =
                ArgumentCaptor.forClass(String.class);

        verify(emailService).sendHtmlEmail(
                eq(customerEmail),
                eq("AutoDetail Flow - Appointment Rescheduled"),
                plainText.capture(),
                html.capture()
        );

        String expectedDate = newTime.format(
                DateTimeFormatter.ofPattern(
                        "EEEE, MMMM d, yyyy",
                        Locale.US
                )
        );

        assertTrue(
                plainText.getValue().contains(expectedDate)
        );

        assertTrue(
                html.getValue().contains(expectedDate)
        );

        assertTrue(
                plainText.getValue().contains("1:00 PM")
        );

        assertTrue(
                html.getValue().contains("1:00 PM")
        );

        assertFalse(
                html.getValue().contains("11:00 AM")
        );
    }

    // Test 7: Editing appointment details triggers an email
    @Test
    void testUpdatedAppointmentNotification() {

        Appointment appointment =
                createAppointment(1, "Confirmed");

        appointmentService.updateAppointment(
                1,
                appointment.getUser(),
                appointment.getVehicle(),
                appointment.getDetailingPackage(),
                appointmentTime,
                "456 Updated Street"
        );

        verifyNotification("Appointment Updated");
    }

    // Test 8: Updated emails contain the new service address
    @Test
    void testUpdatedAddressInEmail() {

        Appointment appointment =
                createAppointment(1, "Confirmed");

        appointmentService.updateAppointment(
                1,
                appointment.getUser(),
                appointment.getVehicle(),
                appointment.getDetailingPackage(),
                appointmentTime,
                "456 Updated Street"
        );

        verify(emailService).sendHtmlEmail(
                eq(customerEmail),
                eq("AutoDetail Flow - Appointment Updated"),
                contains("456 Updated Street"),
                contains("456 Updated Street")
        );
    }

    // Test 9: Cancellation emails contain the canceled status
    @Test
    void testCancellationEmailStatus() {

        createAppointment(1, "Confirmed");

        appointmentService.cancelAppointment(1);

        verify(emailService).sendHtmlEmail(
                eq(customerEmail),
                eq("AutoDetail Flow - Appointment Canceled"),
                contains("Status: Canceled"),
                contains("Canceled")
        );
    }

    // Test 10: Completed appointments do not trigger emails
    @Test
    void testCompletedAppointmentDoesNotSendEmail() {

        createAppointment(1, "Confirmed");

        appointmentService.completeAppointment(1);

        verifyNoInteractions(emailService);
    }

    // Test 11: Invalid cancellation does not trigger an email
    @Test
    void testInvalidCancellationDoesNotSendEmail() {

        createAppointment(1, "Pending");

        clearInvocations(emailService);

        assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.cancelAppointment(1)
        );

        verifyNoInteractions(emailService);
    }

    // Test 12: Invalid confirmation does not trigger an email
    @Test
    void testInvalidConfirmationDoesNotSendEmail() {

        createAppointment(1, "Confirmed");

        assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.confirmAppointment(1)
        );

        verifyNoInteractions(emailService);
    }

    // Test 13: Invalid rescheduling does not trigger an email
    @Test
    void testInvalidRescheduleDoesNotSendEmail() {

        Appointment appointment =
                createAppointment(1, "Confirmed");

        assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.updateAppointment(
                        1,
                        appointment.getUser(),
                        appointment.getVehicle(),
                        appointment.getDetailingPackage(),
                        appointmentTime.withHour(18),
                        appointment.getServiceAddress()
                )
        );

        verifyNoInteractions(emailService);

        assertEquals(
                appointmentTime,
                appointment.getAppointmentDateTime()
        );
    }

    // Test 14: Rejected overlapping bookings do not send emails
    @Test
    void testOverlappingBookingDoesNotSendEmail() {

        createAppointment(1, "Confirmed");

        assertThrows(
                IllegalArgumentException.class,
                () -> createAppointment(2, "Pending")
        );

        verifyNoInteractions(emailService);
    }

    // Test 15: Canceling twice does not send duplicate emails
    @Test
    void testDuplicateCancellationDoesNotSendEmail() {

        createAppointment(1, "Confirmed");

        appointmentService.cancelAppointment(1);

        assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.cancelAppointment(1)
        );

        verifyNotification("Appointment Canceled");

        verifyNoMoreInteractions(emailService);
    }

    // Test 16: Emails do not include the appointment ID
    @Test
    void testAppointmentIdNotIncluded() {

        createAppointment(1, "Pending");

        ArgumentCaptor<String> plainText =
                ArgumentCaptor.forClass(String.class);

        ArgumentCaptor<String> html =
                ArgumentCaptor.forClass(String.class);

        verify(emailService).sendHtmlEmail(
                eq(customerEmail),
                eq("AutoDetail Flow - Appointment Request Received"),
                plainText.capture(),
                html.capture()
        );

        assertFalse(
                plainText.getValue()
                        .toLowerCase()
                        .contains("appointment id")
        );

        assertFalse(
                html.getValue()
                        .toLowerCase()
                        .contains("appointment id")
        );
    }

    // Test 17: Emails contain the actual booked price
    @Test
    void testEmailContainsBookedPrice() {

        Appointment appointment =
                createAppointment(1, "Confirmed");

        appointment.setBookedPrice(159.00);

        appointmentService.cancelAppointment(1);

        verify(emailService).sendHtmlEmail(
                eq(customerEmail),
                eq("AutoDetail Flow - Appointment Canceled"),
                contains("$159.00"),
                contains("$159.00")
        );
    }

    // Test 18: Email delivery failure does not prevent booking
    @Test
    void testEmailFailureDoesNotPreventBooking() {

        when(emailService.sendHtmlEmail(
                anyString(),
                anyString(),
                anyString(),
                anyString()
        )).thenReturn(false);

        assertDoesNotThrow(
                () -> createAppointment(1, "Pending")
        );

        assertEquals(
                1,
                appointmentService.getAllAppointments().size()
        );

        assertEquals(
                "Pending",
                appointmentService.getAppointmentById(1)
                        .getStatus()
        );

        verifyNotification("Appointment Request Received");
    }

    // Test 19: Email exceptions do not prevent confirmation
    @Test
    void testEmailExceptionDoesNotPreventConfirmation() {

        createAppointment(1, "Pending");

        clearInvocations(emailService);

        when(emailService.sendHtmlEmail(
                anyString(),
                anyString(),
                anyString(),
                anyString()
        )).thenThrow(
                new RuntimeException("Test email exception")
        );

        assertDoesNotThrow(
                () -> appointmentService.confirmAppointment(1)
        );

        assertEquals(
                "Confirmed",
                appointmentService.getAppointmentById(1)
                        .getStatus()
        );

        verifyNotification("Appointment Confirmed");
    }

    // Test 20: Emails wait until the transaction commits
    @Test
    void testEmailSentAfterCommit() {

        TransactionSynchronizationManager
                .initSynchronization();

        TransactionSynchronizationManager
                .setActualTransactionActive(true);

        try {

            createAppointment(1, "Pending");

            verifyNoInteractions(emailService);

            assertEquals(
                    1,
                    TransactionSynchronizationManager
                            .getSynchronizations().size()
            );

            for (TransactionSynchronization synchronization :
                    TransactionSynchronizationManager
                            .getSynchronizations()) {

                synchronization.afterCommit();
            }

            verifyNotification(
                    "Appointment Request Received"
            );

        } finally {

            TransactionSynchronizationManager
                    .clearSynchronization();

            TransactionSynchronizationManager
                    .setActualTransactionActive(false);
        }
    }

    // Test 21: Rolled-back transactions do not send emails
    @Test
    void testRollbackDoesNotSendEmail() {

        TransactionSynchronizationManager
                .initSynchronization();

        TransactionSynchronizationManager
                .setActualTransactionActive(true);

        try {

            createAppointment(1, "Pending");

            assertEquals(
                    1,
                    TransactionSynchronizationManager
                            .getSynchronizations().size()
            );

            for (TransactionSynchronization synchronization :
                    TransactionSynchronizationManager
                            .getSynchronizations()) {

                synchronization.afterCompletion(
                        TransactionSynchronization.STATUS_ROLLED_BACK
                );
            }

            verifyNoInteractions(emailService);

        } finally {

            TransactionSynchronizationManager
                    .clearSynchronization();

            TransactionSynchronizationManager
                    .setActualTransactionActive(false);
        }
    }
}