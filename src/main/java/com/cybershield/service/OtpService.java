package com.cybershield.service;

import com.cybershield.config.OtpProperties;
import com.cybershield.entity.User;
import com.cybershield.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class OtpService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    public record OtpDispatchResult(
            boolean newlyGenerated,
            OtpMailService.DeliveryChannel deliveryChannel,
            LocalDateTime expiresAt
    ) {}

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpMailService otpMailService;
    private final OtpProperties otpProperties;

    public OtpService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            OtpMailService otpMailService,
            OtpProperties otpProperties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.otpMailService = otpMailService;
        this.otpProperties = otpProperties;
    }

    @Transactional
    public OtpDispatchResult issueRegistrationOtp(User user) {
        user.setEmailVerified(false);
        return generateAndSend(user, true);
    }

    @Transactional
    public OtpDispatchResult prepareLoginOtp(User user) {
        if (!Boolean.TRUE.equals(user.getEmailVerified()) && hasActiveOtp(user)) {
            OtpMailService.DeliveryChannel channel = otpMailService.isSmtpConfigured()
                    ? OtpMailService.DeliveryChannel.EMAIL
                    : OtpMailService.DeliveryChannel.CONSOLE_FALLBACK;
            return new OtpDispatchResult(false, channel, user.getOtpExpiresAt());
        }
        return generateAndSend(user, false);
    }

    @Transactional
    public OtpDispatchResult resendLoginOtp(User user) {
        if (user.getOtpSentAt() != null) {
            long secondsSinceLast = Duration.between(user.getOtpSentAt(), LocalDateTime.now()).getSeconds();
            long remainingCooldown = otpProperties.getResendCooldownSeconds() - secondsSinceLast;
            if (remainingCooldown > 0) {
                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Please wait " + remainingCooldown + " seconds before requesting a new code."
                );
            }
        }
        return generateAndSend(user, !Boolean.TRUE.equals(user.getEmailVerified()));
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public void verifyOtp(User user, String rawOtp) {
        String code = rawOtp == null ? "" : rawOtp.trim();
        if (!code.matches("\\d{6}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Enter a valid 6-digit verification code."
            );
        }

        if (user.getOtpHash() == null || user.getOtpExpiresAt() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No active verification code found. Please sign in again to receive a new code."
            );
        }

        if (user.getOtpExpiresAt().isBefore(LocalDateTime.now())) {
            clearOtp(user);
            userRepository.save(user);
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Verification code has expired. Click Resend OTP to get a new code."
            );
        }

        int currentAttempts = user.getOtpAttempts() == null ? 0 : user.getOtpAttempts();
        int maxAttempts = Math.max(1, otpProperties.getMaxAttempts());
        if (currentAttempts >= maxAttempts) {
            clearOtp(user);
            userRepository.save(user);
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many failed attempts. Please request a new verification code."
            );
        }

        if (!passwordEncoder.matches(code, user.getOtpHash())) {
            int updatedAttempts = currentAttempts + 1;
            user.setOtpAttempts(updatedAttempts);
            if (updatedAttempts >= maxAttempts) {
                clearOtp(user);
                userRepository.save(user);
                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Too many failed verification attempts. Please request a new code."
                );
            }
            userRepository.save(user);
            int remaining = maxAttempts - updatedAttempts;
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid verification code. " + remaining + " attempt"
                            + (remaining == 1 ? "" : "s") + " remaining."
            );
        }

        clearOtp(user);
        user.setEmailVerified(true);
        userRepository.save(user);
    }

    private OtpDispatchResult generateAndSend(User user, boolean registration) {
        String otpCode = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusMinutes(Math.max(1, otpProperties.getExpirationMinutes()));

        user.setOtpHash(passwordEncoder.encode(otpCode));
        user.setOtpSentAt(now);
        user.setOtpExpiresAt(expiresAt);
        user.setOtpAttempts(0);
        userRepository.save(user);

        OtpMailService.DeliveryChannel channel = otpMailService.sendOtp(
                user.getEmail(),
                user.getFirstName(),
                otpCode,
                registration
        );

        return new OtpDispatchResult(true, channel, expiresAt);
    }

    private boolean hasActiveOtp(User user) {
        int attempts = user.getOtpAttempts() == null ? 0 : user.getOtpAttempts();
        return user.getOtpHash() != null
                && user.getOtpExpiresAt() != null
                && user.getOtpExpiresAt().isAfter(LocalDateTime.now())
                && attempts < Math.max(1, otpProperties.getMaxAttempts());
    }

    private void clearOtp(User user) {
        user.setOtpHash(null);
        user.setOtpExpiresAt(null);
        user.setOtpSentAt(null);
        user.setOtpAttempts(0);
    }
}
