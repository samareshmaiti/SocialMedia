
package com.sam.auth.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    private static final String FROM_EMAIL = "samaresh01maiti@gmail.com";

    @Async
    public void sendWelcomeEmail(String toEmail) {
        Context context = new Context();
        context.setVariable("title", "Welcome to Swasth Vault");
        context.setVariable("message", "We are glad to have you on board. Your account has been created successfully.");
        context.setVariable("actionText", "Login to Your Account");
        context.setVariable("actionUrl", "http://localhost:3000/login");

        sendHtmlEmail(
                toEmail,
                "Welcome to Authentication service!",
                "email/welcome",
                context
        );
    }

    @Async
    public void sendTempPasswordEmail(String toEmail, String password) {
        Context context = new Context();

        context.setVariable("title", "Password Updated Successfully");
        context.setVariable("message", "Your login password has been updated successfully.");
        context.setVariable("password", password);
        context.setVariable("actionText", "Login Now");
        context.setVariable("actionUrl", "http://localhost:3000/login");

        sendHtmlEmail(toEmail,
                "Your authentication Password Has Been Updated",
                "email/password-reset",
                context
        );
    }

    private void sendHtmlEmail(
            String toEmail,
            String subject,
            String templateName,
            Context context
    ) {
        try {
            String htmlContent = templateEngine.process(templateName, context);

            MimeMessage mimeMessage = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(
                    mimeMessage,
                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                    StandardCharsets.UTF_8.name()
            );

            helper.setFrom(FROM_EMAIL);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);

            mailSender.send(mimeMessage);

            log.info("Email sent successfully to {}", toEmail);

        } catch (MessagingException | RuntimeException e) {
            log.error("Failed to send email to {}", toEmail, e);
            throw new RuntimeException("Email sending failed", e);
        }
    }
}
