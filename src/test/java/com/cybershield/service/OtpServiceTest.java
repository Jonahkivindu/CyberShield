package com.cybershield.service;

import com.cybershield.config.OtpProperties;
import com.cybershield.entity.User;
import com.cybershield.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OtpServiceTest {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private OtpProperties defaultProps() {
        OtpProperties props = new OtpProperties();
        props.setEnabled(true);
        props.setExpirationMinutes(5);
        props.setMaxAttempts(5);
        props.setResendCooldownSeconds(30);
        return props;
    }

    private User sampleUser() {
        User user = new User();
        user.setId(1L);
        user.setFirstName("Jane");
        user.setLastName("Doe");
        user.setEmail("jane@example.com");
        return user;
    }

    @Test
    void issuesRegistrationOtpAndReusesItOnFirstLogin() {
        UserRepository userRepo = mock(UserRepository.class);
        OtpMailService mailService = mock(OtpMailService.class);
        when(mailService.sendOtp(anyString(), anyString(), anyString(), anyBoolean()))
                .thenReturn(OtpMailService.DeliveryChannel.CONSOLE_FALLBACK);
        when(mailService.isSmtpConfigured()).thenReturn(false);

        OtpService service = new OtpService(userRepo, passwordEncoder, mailService, defaultProps());
        User user = sampleUser();

        OtpService.OtpDispatchResult regResult = service.issueRegistrationOtp(user);

        ArgumentCaptor<String> codeCaptor = ArgumentCaptor.forClass(String.class);
        verify(mailService).sendOtp(anyString(), anyString(), codeCaptor.capture(), anyBoolean());
        String sentCode = codeCaptor.getValue();

        assertThat(sentCode).matches("\\d{6}");
        assertThat(regResult.newlyGenerated()).isTrue();
        assertThat(regResult.expiresAt()).isBetween(
                LocalDateTime.now().plusMinutes(4),
                LocalDateTime.now().plusMinutes(6)
        );
        assertThat(user.getEmailVerified()).isFalse();
        assertThat(passwordEncoder.matches(sentCode, user.getOtpHash())).isTrue();

        // First login reuses active registration OTP without sending a duplicate
        OtpService.OtpDispatchResult loginResult = service.prepareLoginOtp(user);
        assertThat(loginResult.newlyGenerated()).isFalse();
        verify(mailService).sendOtp(anyString(), anyString(), anyString(), anyBoolean());

        // Verify succeeds and marks emailVerified = true
        service.verifyOtp(user, sentCode);
        assertThat(user.getEmailVerified()).isTrue();
        assertThat(user.getOtpHash()).isNull();
        assertThat(user.getOtpAttempts()).isZero();
    }

    @Test
    void generatesFreshOtpOnSubsequentLogins() {
        UserRepository userRepo = mock(UserRepository.class);
        OtpMailService mailService = mock(OtpMailService.class);
        when(mailService.sendOtp(anyString(), anyString(), anyString(), anyBoolean()))
                .thenReturn(OtpMailService.DeliveryChannel.EMAIL);

        OtpService service = new OtpService(userRepo, passwordEncoder, mailService, defaultProps());
        User user = sampleUser();
        user.setEmailVerified(true);

        OtpService.OtpDispatchResult result = service.prepareLoginOtp(user);

        assertThat(result.newlyGenerated()).isTrue();
        assertThat(result.deliveryChannel()).isEqualTo(OtpMailService.DeliveryChannel.EMAIL);
        assertThat(user.getOtpHash()).isNotBlank();
        verify(mailService).sendOtp(anyString(), anyString(), anyString(), anyBoolean());
    }

    @Test
    void rejectsWrongCodeAndLocksAfterMaxAttempts() {
        UserRepository userRepo = mock(UserRepository.class);
        OtpMailService mailService = mock(OtpMailService.class);
        OtpProperties props = defaultProps();
        props.setMaxAttempts(2);

        OtpService service = new OtpService(userRepo, passwordEncoder, mailService, props);
        User user = sampleUser();
        user.setOtpHash(passwordEncoder.encode("123456"));
        user.setOtpExpiresAt(LocalDateTime.now().plusMinutes(5));
        user.setOtpAttempts(0);

        assertThatThrownBy(() -> service.verifyOtp(user, "000000"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));

        assertThat(user.getOtpAttempts()).isEqualTo(1);
        assertThat(user.getOtpHash()).isNotNull();

        assertThatThrownBy(() -> service.verifyOtp(user, "111111"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.TOO_MANY_REQUESTS));

        assertThat(user.getOtpHash()).isNull();
    }

    @Test
    void rejectsExpiredOtpAndEnforcesResendCooldown() {
        UserRepository userRepo = mock(UserRepository.class);
        OtpMailService mailService = mock(OtpMailService.class);
        OtpService service = new OtpService(userRepo, passwordEncoder, mailService, defaultProps());

        User expiredUser = sampleUser();
        expiredUser.setOtpHash(passwordEncoder.encode("654321"));
        expiredUser.setOtpExpiresAt(LocalDateTime.now().minusMinutes(1));
        expiredUser.setOtpSentAt(LocalDateTime.now().minusMinutes(11));

        assertThatThrownBy(() -> service.verifyOtp(expiredUser, "654321"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.BAD_REQUEST));
        assertThat(expiredUser.getOtpHash()).isNull();

        User cooldownUser = sampleUser();
        cooldownUser.setOtpSentAt(LocalDateTime.now().minusSeconds(5));

        assertThatThrownBy(() -> service.resendLoginOtp(cooldownUser))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.TOO_MANY_REQUESTS));

        verify(mailService, never()).sendOtp(any(), any(), any(), anyBoolean());
    }
}
