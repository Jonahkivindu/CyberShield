package com.cybershield.controller;

import com.cybershield.config.OtpProperties;
import com.cybershield.dto.LoginRequest;
import com.cybershield.dto.RegisterRequest;
import com.cybershield.dto.VerifyOtpRequest;
import com.cybershield.entity.User;
import com.cybershield.repository.UserRepository;
import com.cybershield.security.CustomUserDetailsService;
import com.cybershield.service.AuthService;
import com.cybershield.service.OtpMailService;
import com.cybershield.service.OtpService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public static final String PENDING_OTP_EMAIL_SESSION_KEY = "CYBERSHIELD_PENDING_OTP_EMAIL";

    private final AuthService authService;
    private final OtpService otpService;
    private final OtpProperties otpProperties;
    private final UserRepository userRepository;
    private final CustomUserDetailsService userDetailsService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    public AuthController(
            AuthService authService,
            OtpService otpService,
            OtpProperties otpProperties,
            UserRepository userRepository,
            CustomUserDetailsService userDetailsService,
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository) {
        this.authService = authService;
        this.otpService = otpService;
        this.otpProperties = otpProperties;
        this.userRepository = userRepository;
        this.userDetailsService = userDetailsService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(
            @Valid @RequestBody RegisterRequest request) {

        OtpService.OtpDispatchResult dispatch = authService.register(request);

        Map<String, Object> body = new LinkedHashMap<>();
        if (dispatch != null) {
            body.put("message", buildOtpNotice(dispatch.deliveryChannel(), true));
            body.put("otpSent", true);
            body.put("deliveryChannel", dispatch.deliveryChannel().name());
        } else {
            body.put("message", "Registration successful. You can now log in.");
            body.put("otpSent", false);
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            normalizedEmail,
                            request.getPassword()
                    )
            );

            if (otpProperties.isEnabled()) {
                SecurityContextHolder.clearContext();

                User user = userRepository.findByEmail(normalizedEmail)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED, "Invalid email or password"));

                OtpService.OtpDispatchResult dispatch = otpService.prepareLoginOtp(user);

                HttpSession session = httpRequest.getSession(true);
                session.setAttribute(PENDING_OTP_EMAIL_SESSION_KEY, user.getEmail());

                Map<String, Object> body = new LinkedHashMap<>();
                body.put("otpRequired", true);
                body.put("email", user.getEmail());
                body.put("deliveryChannel", dispatch.deliveryChannel().name());
                body.put("firstLoginVerification", !Boolean.TRUE.equals(user.getEmailVerified()));
                body.put("message", dispatch.newlyGenerated()
                        ? buildOtpNotice(dispatch.deliveryChannel(), false)
                        : buildExistingRegistrationOtpNotice(dispatch.deliveryChannel()));
                return ResponseEntity.ok(body);
            }

            return completeAuthenticatedSession(authentication, httpRequest, httpResponse, "Login successful");

        } catch (AuthenticationException exception) {
            SecurityContextHolder.clearContext();

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid email or password"));
        }
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<Map<String, Object>> verifyOtp(
            @Valid @RequestBody VerifyOtpRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        HttpSession session = httpRequest.getSession(false);
        String pendingEmail = session != null
                ? (String) session.getAttribute(PENDING_OTP_EMAIL_SESSION_KEY)
                : null;

        String requestedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);

        if (pendingEmail == null || !pendingEmail.equalsIgnoreCase(requestedEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Your verification session has expired. Please sign in again."
            );
        }

        User user = userRepository.findByEmail(pendingEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User account not found."));

        otpService.verifyOtp(user, request.getOtp());

        session.removeAttribute(PENDING_OTP_EMAIL_SESSION_KEY);

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities()
        );

        return completeAuthenticatedSession(
                authentication,
                httpRequest,
                httpResponse,
                "Two-factor verification successful."
        );
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<Map<String, Object>> resendOtp(HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);
        String pendingEmail = session != null
                ? (String) session.getAttribute(PENDING_OTP_EMAIL_SESSION_KEY)
                : null;

        if (pendingEmail == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Your verification session has expired. Please sign in again."
            );
        }

        User user = userRepository.findByEmail(pendingEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User account not found."));

        OtpService.OtpDispatchResult dispatch = otpService.resendLoginOtp(user);

        return ResponseEntity.ok(Map.of(
                "message", buildOtpNotice(dispatch.deliveryChannel(), false),
                "deliveryChannel", dispatch.deliveryChannel().name()
        ));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        SecurityContextHolder.clearContext();

        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleResponseStatusException(
            ResponseStatusException exception) {
        String message = exception.getReason() != null
                ? exception.getReason()
                : "Authentication request failed.";
        return ResponseEntity.status(exception.getStatusCode())
                .body(Map.of("message", message));
    }

    private ResponseEntity<Map<String, Object>> completeAuthenticatedSession(
            Authentication authentication,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse,
            String message) {

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        String roles = authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .collect(Collectors.joining(","));

        return ResponseEntity.ok(Map.of(
                "otpRequired", false,
                "message", message,
                "email", authentication.getName(),
                "roles", roles
        ));
    }

    private String buildOtpNotice(OtpMailService.DeliveryChannel channel, boolean registration) {
        if (channel == OtpMailService.DeliveryChannel.EMAIL) {
            return registration
                    ? "Account created. We sent a 6-digit verification code to your email—enter it when you first sign in."
                    : "A 6-digit verification code has been sent to your email.";
        }
        return registration
                ? "Account created. A 6-digit verification code was generated (check your email or server console in local dev mode) to use on your first sign-in."
                : "A 6-digit verification code has been generated. Check your email (or the server console in local dev mode).";
    }

    private String buildExistingRegistrationOtpNotice(OtpMailService.DeliveryChannel channel) {
        if (channel == OtpMailService.DeliveryChannel.EMAIL) {
            return "Enter the 6-digit verification code sent to your email during registration to finish signing in.";
        }
        return "Enter the 6-digit verification code generated during registration (check your email or server console) to finish signing in.";
    }
}
