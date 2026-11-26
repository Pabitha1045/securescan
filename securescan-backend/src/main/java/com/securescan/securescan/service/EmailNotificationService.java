
package com.securescan.securescan.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationService {

    private static final Logger logger =
            LoggerFactory.getLogger(EmailNotificationService.class);

    private final JavaMailSender mailSender;

    @Value("${securescan.notification.email}")
    private String recipientEmail;

    @Value("${spring.mail.username}")
    private String senderEmail;

    public EmailNotificationService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendScanSummary(
            String repositoryName,
            int totalDependencies,
            int vulnerableDependencies,
            int totalVulnerabilities) {

        if (vulnerableDependencies <= 0) {
            logger.info(
                    "No vulnerable dependencies found in {}. Alert email skipped.",
                    repositoryName
            );
            return;
        }

        String subject =
                "SecureScan Alert: Vulnerabilities found in " + repositoryName;

        String body = """
                Hello,

                SecureScan has completed its automated security scan.

                Repository: %s

                SCAN SUMMARY
                ------------------------------
                Total Dependencies: %d
                Vulnerable Dependencies: %d
                Total Vulnerability Findings: %d

                Please review the affected packages and update them
                to secure versions.

                This is an automated notification from SecureScan.

                SecureScan - Automated Dependency Security
                """.formatted(
                repositoryName,
                totalDependencies,
                vulnerableDependencies,
                totalVulnerabilities
        );

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(recipientEmail);
        message.setSubject(subject);
        message.setText(body);

        try {
            mailSender.send(message);

            logger.info(
                    "Security alert email sent for repository: {}",
                    repositoryName
            );

        } catch (MailException exception) {
            logger.error(
                    "Failed to send security alert email for repository: {}",
                    repositoryName,
                    exception
            );

            throw exception;
        }
    }
}
