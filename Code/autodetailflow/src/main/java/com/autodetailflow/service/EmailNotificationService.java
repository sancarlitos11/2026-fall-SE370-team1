package com.autodetailflow.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationService {

    private static final Logger logger =
            LoggerFactory.getLogger(EmailNotificationService.class);

    private final JavaMailSender mailSender;
    private final boolean emailEnabled;
    private final String fromEmail;

    public EmailNotificationService(
            JavaMailSender mailSender,
            @Value("${app.email.enabled:false}") boolean emailEnabled,
            @Value("${app.email.from:no-reply@autodetailflow.com}") String fromEmail) {

        this.mailSender = mailSender;
        this.emailEnabled = emailEnabled;
        this.fromEmail = fromEmail;
    }

    // Sends a plain-text email
    public boolean sendEmail(String to, String subject, String body) {

        if (!emailEnabled) {
            logger.debug("Email notifications are disabled.");
            return false;
        }

        if (to == null || to.isBlank()) {
            logger.warn("Email notification skipped: missing recipient.");
            return false;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();

            message.setFrom(fromEmail);
            message.setTo(to.trim());
            message.setSubject(subject);
            message.setText(body);

            mailSender.send(message);

            logger.info("Email notification submitted successfully.");
            return true;

        } catch (MailException exception) {

            logger.warn("Unable to send email notification: {}",
                    exception.getClass().getSimpleName());

            return false;
        }
    }

    // Sends a formatted HTML email
    public boolean sendHtmlEmail(
            String to,
            String subject,
            String plainTextBody,
            String htmlBody) {

        if (!emailEnabled) {
            logger.debug("Email notifications are disabled.");
            return false;
        }

        if (to == null || to.isBlank()) {
            logger.warn("Email notification skipped: missing recipient.");
            return false;
        }

        try {

            MimeMessage message =
                    mailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            message,
                            true,
                            "UTF-8"
                    );

            helper.setFrom(fromEmail);
            helper.setTo(to.trim());
            helper.setSubject(subject);

            // Include both plain-text and HTML versions
            helper.setText(plainTextBody, htmlBody);

            mailSender.send(message);

            logger.info("HTML email notification submitted successfully.");
            return true;

        } catch (MessagingException | MailException exception) {

            logger.warn("Unable to send HTML email notification: {}",
                    exception.getClass().getSimpleName());

            return false;
        }
    }
}