package com.leoni.platform.service;

import com.leoni.platform.entity.Role;
import com.leoni.platform.entity.User;
import com.leoni.platform.repository.UserRepository;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class AdminEmailService {

    private final JavaMailSender mailSender;
    private final UserRepository userRepository;

    @Value("${app.mail.from-address}")
    private String fromAddress;

    @Value("${app.mail.from-name:LEONI Platform}")
    private String fromName;

    public AdminEmailService(
            JavaMailSender mailSender,
            UserRepository userRepository
    ) {
        this.mailSender = mailSender;
        this.userRepository = userRepository;
    }

    /**
     * Metals monthly auto-import success email.
     */
    public void sendAutoImportSuccessEmail(String details) {
        sendEmailToAdmins(
                "LEOmetals - Monthly Auto Import Success",
                details
        );
    }

    /**
     * Sustainability monthly auto-import success email.
     */
    public void sendSustainabilityAutoImportSuccessEmail(String details) {
        sendEmailToAdmins(
                "LEOSustainability - Monthly Auto Import Success",
                details
        );
    }

    /**
     * Common method used by Metals and Sustainability.
     */
    private void sendEmailToAdmins(
            String subject,
            String details
    ) {
        List<User> admins = userRepository.findByRole(Role.ADMIN);

        if (admins == null || admins.isEmpty()) {
            System.out.println("⚠️ No ADMIN users found. Email not sent.");
            return;
        }

        int sentEmails = 0;

        for (User admin : admins) {

            if (admin.getEmail() == null
                    || admin.getEmail().isBlank()) {

                System.out.println(
                        "⚠️ Admin without email skipped: "
                                + admin.getId()
                );

                continue;
            }

            try {
                MimeMessage message = mailSender.createMimeMessage();

                MimeMessageHelper helper =
                        new MimeMessageHelper(
                                message,
                                false,
                                StandardCharsets.UTF_8.name()
                        );

                helper.setFrom(fromAddress, fromName);
                helper.setTo(admin.getEmail());
                helper.setSubject(subject);
                helper.setText(details, false);

                mailSender.send(message);

                sentEmails++;

                System.out.println(
                        "📧 Email sent to admin: "
                                + admin.getEmail()
                );

            } catch (Exception e) {
                throw new RuntimeException(
                        "Failed to send email to "
                                + admin.getEmail()
                                + ": "
                                + e.getMessage(),
                        e
                );
            }
        }

        System.out.println(
                "✅ Total admin emails sent: " + sentEmails
        );
    }
}