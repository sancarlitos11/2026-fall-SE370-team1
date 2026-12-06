package com.autodetailflow.service;

import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

@Service
public class EmailTemplateService {

    public String createAppointmentEmail(
            String heading,
            String customerName,
            String message,
            String appointmentDate,
            String appointmentTime,
            String serviceName,
            String vehicle,
            String serviceAddress,
            String price,
            String status) {

        String statusColor = getStatusColor(status);

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport"
                          content="width=device-width, initial-scale=1.0">
                    <title>AutoDetail Flow</title>
                </head>

                <body style="margin:0;
                             padding:20px;
                             background-color:#f3f5f4;
                             font-family:Arial,sans-serif;
                             color:#26332e;">

                    <table role="presentation"
                           width="100%%"
                           cellspacing="0"
                           cellpadding="0">

                        <tr>
                            <td align="center">

                                <table role="presentation"
                                       width="100%%"
                                       cellspacing="0"
                                       cellpadding="0"
                                       style="max-width:600px;
                                              background-color:#ffffff;
                                              border:1px solid #dce5df;
                                              border-radius:12px;">

                                    <tr>
                                        <td align="center"
                                            style="background-color:#174b3c;
                                                   padding:30px;
                                                   color:#ffffff;
                                                   border-radius:12px 12px 0 0;">

                                            <h1 style="margin:0;
                                                       font-size:28px;">
                                                AutoDetail Flow
                                            </h1>

                                            <p style="margin:8px 0 0;
                                                      color:#d5e5df;
                                                      font-size:14px;">
                                                Professional Detailing Services
                                            </p>

                                        </td>
                                    </tr>

                                    <tr>
                                        <td style="padding:28px;">

                                            <h2 style="text-align:center;
                                                       color:#174b3c;
                                                       margin:0 0 24px;">
                                                %s
                                            </h2>

                                            <p>Hello %s,</p>

                                            <p style="line-height:1.6;">
                                                %s
                                            </p>

                                            <table role="presentation"
                                                   width="100%%"
                                                   cellspacing="0"
                                                   cellpadding="0"
                                                   style="background-color:#f3f6f4;
                                                          border-radius:8px;
                                                          margin:24px 0;">

                                                %s
                                                %s
                                                %s
                                                %s
                                                %s

                                                <tr>
                                                    <td colspan="2"
                                                        style="padding:0 18px;">
                                                        <hr style="border:0;
                                                                   border-top:1px solid #d5dfd9;">
                                                    </td>
                                                </tr>

                                                <tr>
                                                    <td style="padding:16px 18px;
                                                               font-weight:bold;">
                                                        Total Price
                                                    </td>

                                                    <td align="right"
                                                        style="padding:16px 18px;
                                                               color:#174b3c;
                                                               font-size:22px;
                                                               font-weight:bold;">
                                                        %s
                                                    </td>
                                                </tr>

                                                <tr>
                                                    <td style="padding:16px 18px;
                                                               font-weight:bold;">
                                                        Status
                                                    </td>

                                                    <td align="right"
                                                        style="padding:16px 18px;">

                                                        <span style="color:%s;
                                                                     font-weight:bold;">
                                                            %s
                                                        </span>

                                                    </td>
                                                </tr>

                                            </table>

                                            <p style="line-height:1.6;">
                                                If you have any questions or need
                                                to cancel or reschedule, please
                                                contact our team.
                                            </p>

                                            <p style="line-height:1.6;">
                                                Thank you for choosing
                                                AutoDetail Flow!
                                            </p>

                                        </td>
                                    </tr>

                                    <tr>
                                        <td align="center"
                                            style="background-color:#e7eeea;
                                                   padding:20px;
                                                   border-radius:0 0 12px 12px;">

                                            <p style="margin:0;
                                                      font-weight:bold;
                                                      color:#174b3c;">
                                                AutoDetail Flow
                                            </p>

                                            <p style="margin:8px 0 0;
                                                      font-size:12px;
                                                      color:#66756d;">
                                                Automated appointment notification
                                            </p>

                                        </td>
                                    </tr>

                                </table>

                            </td>
                        </tr>

                    </table>

                </body>
                </html>
                """.formatted(
                escape(heading),
                escape(customerName),
                escape(message),
                createDetailRow("Date", appointmentDate),
                createDetailRow("Time", appointmentTime),
                createDetailRow("Service", serviceName),
                createDetailRow("Vehicle", vehicle),
                createDetailRow("Service Address", serviceAddress),
                escape(price),
                statusColor,
                escape(status)
        );
    }

    // Creates a reusable appointment detail row
    private String createDetailRow(
            String label,
            String value) {

        return """
                <tr>
                    <td colspan="2"
                        style="padding:12px 18px;">

                        <div style="font-size:12px;
                                    color:#66756d;
                                    margin-bottom:5px;">
                            %s
                        </div>

                        <div style="font-size:16px;
                                    font-weight:bold;
                                    color:#26332e;">
                            %s
                        </div>

                    </td>
                </tr>
                """.formatted(
                escape(label),
                escape(value)
        );
    }

    // Selects a color based on the appointment status
    private String getStatusColor(String status) {

        if ("Confirmed".equalsIgnoreCase(status) ||
                "Scheduled".equalsIgnoreCase(status)) {

            return "#174b3c";
        }

        if ("Pending".equalsIgnoreCase(status)) {

            return "#a16207";
        }

        if ("Declined".equalsIgnoreCase(status) ||
                "Canceled".equalsIgnoreCase(status)) {

            return "#b91c1c";
        }

        return "#66756d";
    }

    // Prevents customer information from being interpreted as HTML
    private String escape(String value) {

        if (value == null || value.isBlank()) {

            return "Not available";
        }

        return HtmlUtils.htmlEscape(value);
    }
}