package com.autodetailflow.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EmailTemplateServiceTest {

    private EmailTemplateService templateService;

    @BeforeEach
    void setUp() {

        templateService = new EmailTemplateService();
    }

    // Creates a sample email for testing
    private String createEmail(
            String heading,
            String status) {

        return templateService.createAppointmentEmail(
                heading,
                "John Smith",
                "Your appointment information is below.",
                "Thursday, December 10, 2026",
                "11:00 AM",
                "Elite Detail",
                "2024 Toyota Camry",
                "123 Example Street",
                "$279.00",
                status
        );
    }

    // Test 1: Email contains our branding
    @Test
    void testEmailBranding() {

        String html = createEmail(
                "Appointment Confirmed",
                "Confirmed"
        );

        assertTrue(html.contains("AutoDetail Flow"));
        assertTrue(html.contains("Professional Detailing Services"));
        assertTrue(html.contains("#174b3c"));
    }

    // Test 2: Email contains customer information
    @Test
    void testCustomerInformation() {

        String html = createEmail(
                "Appointment Confirmed",
                "Confirmed"
        );

        assertTrue(html.contains("Hello John Smith,"));
    }

    // Test 3: Email contains appointment date and time
    @Test
    void testAppointmentDateAndTime() {

        String html = createEmail(
                "Appointment Confirmed",
                "Confirmed"
        );

        assertTrue(html.contains("Thursday, December 10, 2026"));
        assertTrue(html.contains("11:00 AM"));
    }

    // Test 4: Email contains the selected detailing service
    @Test
    void testServiceInformation() {

        String html = createEmail(
                "Appointment Confirmed",
                "Confirmed"
        );

        assertTrue(html.contains("Elite Detail"));
    }

    // Test 5: Email contains vehicle information
    @Test
    void testVehicleInformation() {

        String html = createEmail(
                "Appointment Confirmed",
                "Confirmed"
        );

        assertTrue(html.contains("2024 Toyota Camry"));
    }

    // Test 6: Email contains the service address
    @Test
    void testServiceAddress() {

        String html = createEmail(
                "Appointment Confirmed",
                "Confirmed"
        );

        assertTrue(html.contains("123 Example Street"));
    }

    // Test 7: Email contains the total booked price
    @Test
    void testTotalPrice() {

        String html = createEmail(
                "Appointment Confirmed",
                "Confirmed"
        );

        assertTrue(html.contains("Total Price"));
        assertTrue(html.contains("$279.00"));
    }

    // Test 8: Pending notification uses the correct status color
    @Test
    void testPendingEmail() {

        String html = createEmail(
                "Appointment Request Received",
                "Pending"
        );

        assertTrue(html.contains("Appointment Request Received"));
        assertTrue(html.contains("Pending"));
        assertTrue(html.contains("color:#a16207"));
    }

    // Test 9: Confirmation notification uses the correct status color
    @Test
    void testConfirmedEmail() {

        String html = createEmail(
                "Appointment Confirmed",
                "Confirmed"
        );

        assertTrue(html.contains("Appointment Confirmed"));
        assertTrue(html.contains("Confirmed"));
        assertTrue(html.contains("color:#174b3c"));
    }

    // Test 10: Declined notification uses the correct status color
    @Test
    void testDeclinedEmail() {

        String html = createEmail(
                "Appointment Declined",
                "Declined"
        );

        assertTrue(html.contains("Appointment Declined"));
        assertTrue(html.contains("Declined"));
        assertTrue(html.contains("color:#b91c1c"));
    }

    // Test 11: Canceled notification uses the correct status color
    @Test
    void testCanceledEmail() {

        String html = createEmail(
                "Appointment Canceled",
                "Canceled"
        );

        assertTrue(html.contains("Appointment Canceled"));
        assertTrue(html.contains("Canceled"));
        assertTrue(html.contains("color:#b91c1c"));
    }

    // Test 12: Rescheduled notification contains updated date and time
    @Test
    void testRescheduledEmail() {

        String html = templateService.createAppointmentEmail(
                "Appointment Rescheduled",
                "John Smith",
                "Your appointment has been rescheduled.",
                "Friday, December 11, 2026",
                "1:00 PM",
                "Elite Detail",
                "2024 Toyota Camry",
                "123 Example Street",
                "$279.00",
                "Confirmed"
        );

        assertTrue(html.contains("Appointment Rescheduled"));
        assertTrue(html.contains("Friday, December 11, 2026"));
        assertTrue(html.contains("1:00 PM"));
        assertTrue(html.contains("Confirmed"));
    }

    // Test 13: Updated appointment notification
    @Test
    void testUpdatedEmail() {

        String html = createEmail(
                "Appointment Updated",
                "Confirmed"
        );

        assertTrue(html.contains("Appointment Updated"));
        assertTrue(html.contains("Confirmed"));
    }

    // Test 14: Appointment ID is not displayed
    @Test
    void testNoAppointmentId() {

        String html = createEmail(
                "Appointment Confirmed",
                "Confirmed"
        );

        assertFalse(
                html.toLowerCase().contains("appointment id")
        );
    }

    // Test 15: Customer information is safely escaped
    @Test
    void testHtmlEscaping() {

        String html = templateService.createAppointmentEmail(
                "Appointment Confirmed",
                "<script>alert('test')</script>",
                "Your appointment is confirmed.",
                "December 10, 2026",
                "11:00 AM",
                "Elite Detail",
                "2024 Toyota Camry",
                "123 Main & First Street",
                "$279.00",
                "Confirmed"
        );

        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("&lt;script&gt;"));
        assertTrue(html.contains("Main &amp; First Street"));
    }

    // Test 16: Missing information is handled safely
    @Test
    void testMissingInformation() {

        String html = templateService.createAppointmentEmail(
                "Appointment Confirmed",
                null,
                "Your appointment is confirmed.",
                "December 10, 2026",
                "11:00 AM",
                "Elite Detail",
                "2024 Toyota Camry",
                "",
                null,
                "Confirmed"
        );

        assertNotNull(html);
        assertTrue(html.contains("Not available"));
        assertFalse(html.contains("Hello null"));
    }

    // Test 17: Email contains the automated notification footer
    @Test
    void testEmailFooter() {

        String html = createEmail(
                "Appointment Confirmed",
                "Confirmed"
        );

        assertTrue(html.contains("Automated appointment notification"));
        assertTrue(html.contains("Thank you for choosing"));
    }

    // Test 18: Email includes mobile-friendly HTML formatting
    @Test
    void testResponsiveFormatting() {

        String html = createEmail(
                "Appointment Confirmed",
                "Confirmed"
        );

        assertTrue(html.contains("name=\"viewport\""));
        assertTrue(html.contains("max-width:600px"));
        assertTrue(html.contains("width=\"100%\""));
    }
}