package com.cybershield.service;

import com.cybershield.config.OtpProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Delivers one-time passcodes via SMTP email when configured, with an automatic
 * server-console fallback for local development without SMTP credentials.
 */
@Service
public class OtpMailService {

    private static final Logger log = LoggerFactory.getLogger(OtpMailService.class);

    public enum DeliveryChannel {
        EMAIL,
        CONSOLE_FALLBACK
    }

    private final JavaMailSender mailSender;
    private final OtpProperties otpProperties;
    private final String mailUsername;
    private final String mailPassword;

    public OtpMailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            OtpProperties otpProperties,
            @Value("${spring.mail.username:}") String mailUsername,
            @Value("${spring.mail.password:}") String mailPassword) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.otpProperties = otpProperties;
        this.mailUsername = mailUsername;
        this.mailPassword = mailPassword;
    }

    public boolean isSmtpConfigured() {
        return mailSender != null
                && mailUsername != null && !mailUsername.isBlank()
                && mailPassword != null && !mailPassword.isBlank();
    }

    public DeliveryChannel sendOtp(String recipientEmail, String firstName, String otpCode, boolean registration) {
        if (isSmtpConfigured()) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(otpProperties.getFromAddress());
                message.setTo(recipientEmail);
                message.setSubject(registration
                        ? "CyberShield — Verify your account (OTP)"
                        : "CyberShield — Your sign-in verification code");
                message.setText(buildEmailBody(firstName, otpCode, registration));

                mailSender.send(message);
                log.info("Sent OTP email via SMTP to {}", recipientEmail);
                return DeliveryChannel.EMAIL;
            } catch (MailException ex) {
                log.warn("Failed to send OTP email via SMTP to {} ({}); using console fallback.",
                        recipientEmail, ex.getMessage());
            }
        }

        log.info("=================================================================");
        log.info("[CYBERSHIELD OTP] Verification code for {} : {}", recipientEmail, otpCode);
        log.info("[CYBERSHIELD OTP] Valid for {} minutes (SMTP not configured — local dev fallback)",
                otpProperties.getExpirationMinutes());
        log.info("=================================================================");
        return DeliveryChannel.CONSOLE_FALLBACK;
    }

    private String buildEmailBody(String firstName, String otpCode, boolean registration) {
        String greetingName = (firstName == null || firstName.isBlank()) ? "there" : firstName.trim();
        String purpose = registration
                ? "Thank you for registering with CyberShield. Enter this verification code when you first sign in:"
                : "Use this one-time verification code to complete your CyberShield sign-in:";

        return """
                Hello %s,

                %s

                    %s

                This code expires in %d minutes and can only be used once.
                If you did not attempt to sign in to CyberShield, please ignore this email and change your password.

                — CyberShield Security
                """.formatted(greetingName, purpose, otpCode, otpProperties.getExpirationMinutes());
    }
}
