package com.autodetailflow.service;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;

import java.util.Properties;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmailNotificationServiceTest {

    private JavaMailSender mailSender;
    private EmailNotificationService emailService;

    private final String fromEmail =
            "no-reply@autodetailflow.com";

    private final String customerEmail =
            "customer@example.com";

    @BeforeEach
    void setUp() {

        mailSender = mock(JavaMailSender.class);

        emailService = new EmailNotificationService(
                mailSender,
                true,
                fromEmail
        );
    }

    // Test 1: Plain-text email is sent successfully
    @Test
    void testSendPlainTextEmail() {

        boolean result = emailService.sendEmail(
                customerEmail,
                "Appointment Confirmed",
                "Your appointment has been confirmed."
        );

        assertTrue(result);

        verify(mailSender).send(
                any(SimpleMailMessage.class)
        );
    }

    // Test 2: Disabled email settings prevent delivery
    @Test
    void testDisabledPlainTextEmail() {

        EmailNotificationService disabledService =
                new EmailNotificationService(
                        mailSender,
                        false,
                        fromEmail
                );

        boolean result = disabledService.sendEmail(
                customerEmail,
                "Appointment Confirmed",
                "Test message"
        );

        assertFalse(result);

        verifyNoInteractions(mailSender);
    }

    // Test 3: Null recipient is rejected
    @Test
    void testNullRecipient() {

        boolean result = emailService.sendEmail(
                null,
                "Test Subject",
                "Test message"
        );

        assertFalse(result);

        verifyNoInteractions(mailSender);
    }

    // Test 4: Empty recipient is rejected
    @Test
    void testEmptyRecipient() {

        boolean result = emailService.sendEmail(
                "",
                "Test Subject",
                "Test message"
        );

        assertFalse(result);

        verifyNoInteractions(mailSender);
    }

    // Test 5: Blank recipient is rejected
    @Test
    void testBlankRecipient() {

        boolean result = emailService.sendEmail(
                "   ",
                "Test Subject",
                "Test message"
        );

        assertFalse(result);

        verifyNoInteractions(mailSender);
    }

    // Test 6: Plain-text email failure is handled
    @Test
    void testPlainTextEmailFailure() {

        doThrow(new MailSendException("Test email failure"))
                .when(mailSender)
                .send(any(SimpleMailMessage.class));

        boolean result = emailService.sendEmail(
                customerEmail,
                "Test Subject",
                "Test message"
        );

        assertFalse(result);
    }

    // Test 7: HTML email is sent successfully
    @Test
    void testSendHtmlEmail() throws Exception {

        MimeMessage message = new MimeMessage(
                Session.getInstance(new Properties())
        );

        when(mailSender.createMimeMessage())
                .thenReturn(message);

        boolean result = emailService.sendHtmlEmail(
                customerEmail,
                "Appointment Confirmed",
                "Your appointment is confirmed.",
                "<h1>Appointment Confirmed</h1>"
        );

        assertTrue(result);

        verify(mailSender).send(message);

        assertEquals(
                "Appointment Confirmed",
                message.getSubject()
        );

        assertEquals(
                customerEmail,
                message.getAllRecipients()[0].toString()
        );

        assertEquals(
                fromEmail,
                message.getFrom()[0].toString()
        );
    }

    // Test 8: Disabled HTML emails are not sent
    @Test
    void testDisabledHtmlEmail() {

        EmailNotificationService disabledService =
                new EmailNotificationService(
                        mailSender,
                        false,
                        fromEmail
                );

        boolean result = disabledService.sendHtmlEmail(
                customerEmail,
                "Test Subject",
                "Plain text",
                "<p>HTML message</p>"
        );

        assertFalse(result);

        verifyNoInteractions(mailSender);
    }

    // Test 9: HTML email rejects a null recipient
    @Test
    void testHtmlEmailNullRecipient() {

        boolean result = emailService.sendHtmlEmail(
                null,
                "Test Subject",
                "Plain text",
                "<p>HTML message</p>"
        );

        assertFalse(result);

        verifyNoInteractions(mailSender);
    }

    // Test 10: HTML email rejects a blank recipient
    @Test
    void testHtmlEmailBlankRecipient() {

        boolean result = emailService.sendHtmlEmail(
                "   ",
                "Test Subject",
                "Plain text",
                "<p>HTML message</p>"
        );

        assertFalse(result);

        verifyNoInteractions(mailSender);
    }

    // Test 11: HTML email delivery failure is handled
    @Test
    void testHtmlEmailFailure() {

        MimeMessage message = new MimeMessage(
                Session.getInstance(new Properties())
        );

        when(mailSender.createMimeMessage())
                .thenReturn(message);

        doThrow(new MailSendException("Test HTML email failure"))
                .when(mailSender)
                .send(any(MimeMessage.class));

        boolean result = emailService.sendHtmlEmail(
                customerEmail,
                "Test Subject",
                "Plain text",
                "<p>HTML message</p>"
        );

        assertFalse(result);
    }

    // Test 12: Recipient whitespace is removed
    @Test
    void testRecipientWhitespace() throws Exception {

        MimeMessage message = new MimeMessage(
                Session.getInstance(new Properties())
        );

        when(mailSender.createMimeMessage())
                .thenReturn(message);

        boolean result = emailService.sendHtmlEmail(
                "  " + customerEmail + "  ",
                "Test Subject",
                "Plain text",
                "<p>HTML message</p>"
        );

        assertTrue(result);

        assertEquals(
                customerEmail,
                message.getAllRecipients()[0].toString()
        );
    }
}