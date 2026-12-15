document.addEventListener("DOMContentLoaded", () => {

    const authHeading = document.getElementById("authHeading");
    const authSubtitle = document.getElementById("authSubtitle");
    const loginForm = document.getElementById("loginForm");
    const otpForm = document.getElementById("otpForm");
    const registerPrompt = document.getElementById("registerPrompt");
    const loginMessage = document.getElementById("loginMessage");

    const loginButton = document.getElementById("loginButton");
    const loginButtonText = document.getElementById("loginButtonText");
    const passwordInput = document.getElementById("password");
    const togglePassword = document.getElementById("togglePassword");

    const otpEmailDisplay = document.getElementById("otpEmailDisplay");
    const otpCodeInput = document.getElementById("otpCode");
    const verifyOtpButton = document.getElementById("verifyOtpButton");
    const verifyOtpButtonText = document.getElementById("verifyOtpButtonText");
    const resendOtpButton = document.getElementById("resendOtpButton");
    const backToLoginButton = document.getElementById("backToLoginButton");

    let pendingOtpEmail = "";

    function showMessage(text, type) {
        loginMessage.textContent = text;
        loginMessage.className = `message ${type}`;
    }

    function hideMessage() {
        loginMessage.className = "message hidden";
        loginMessage.textContent = "";
    }

    function enterOtpStep(email, noticeText) {
        pendingOtpEmail = email;

        if (loginForm) loginForm.classList.add("hidden");
        if (registerPrompt) registerPrompt.classList.add("hidden");
        if (otpForm) otpForm.classList.remove("hidden");

        if (authHeading) authHeading.textContent = "Two-factor verification";
        if (authSubtitle) {
            authSubtitle.textContent =
                "Enter the 6-digit verification code to complete your sign-in.";
        }
        if (otpEmailDisplay) otpEmailDisplay.textContent = email;

        showMessage(
            noticeText || "Enter the 6-digit verification code sent to your email.",
            "info"
        );

        if (otpCodeInput) {
            otpCodeInput.value = "";
            otpCodeInput.focus();
        }
    }

    function exitOtpStep() {
        pendingOtpEmail = "";
        if (otpForm) otpForm.classList.add("hidden");
        if (loginForm) loginForm.classList.remove("hidden");
        if (registerPrompt) registerPrompt.classList.remove("hidden");
        if (authHeading) authHeading.textContent = "Sign in";
        if (authSubtitle) {
            authSubtitle.textContent =
                "Enter your email and password to access your workspace.";
        }
        hideMessage();
    }

    const params = new URLSearchParams(window.location.search);
    if (params.get("registered") === "1") {
        showMessage(
            "Account created. A 6-digit verification code was sent to your email (or server console in local dev mode). Sign in to verify it.",
            "success"
        );
    }

    // Show or hide password
    if (togglePassword && passwordInput) {
        togglePassword.addEventListener("click", () => {
            const isPassword = passwordInput.type === "password";
            passwordInput.type = isPassword ? "text" : "password";
            togglePassword.textContent = isPassword ? "Hide" : "Show";
        });
    }

    // Enforce digits-only on OTP input
    if (otpCodeInput) {
        otpCodeInput.addEventListener("input", () => {
            otpCodeInput.value = otpCodeInput.value.replace(/\D/g, "").slice(0, 6);
        });
    }

    // Step 1: Email + Password
    if (loginForm) {
        loginForm.addEventListener("submit", async (event) => {
            event.preventDefault();

            const email = document.getElementById("email").value.trim();
            const password = passwordInput.value;

            hideMessage();
            loginButton.disabled = true;
            loginButtonText.textContent = "Signing in...";

            try {
                const response = await fetch("/api/auth/login", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    credentials: "include",
                    body: JSON.stringify({ email, password })
                });

                const data = await response.json().catch(() => ({}));

                if (!response.ok) {
                    throw new Error(
                        data.message || data.error ||
                        "Login failed. Check your email and password."
                    );
                }

                if (data.otpRequired) {
                    enterOtpStep(data.email || email, data.message);
                    return;
                }

                showMessage(data.message || "Login successful.", "success");
                setTimeout(() => {
                    window.location.href = "/dashboard.html";
                }, 500);

            } catch (error) {
                showMessage(
                    error.message || "Unable to connect to CyberShield.",
                    "error"
                );
            } finally {
                loginButton.disabled = false;
                loginButtonText.textContent = "Sign In";
            }
        });
    }

    // Step 2: Verify 6-digit OTP
    if (otpForm) {
        otpForm.addEventListener("submit", async (event) => {
            event.preventDefault();

            const otp = otpCodeInput ? otpCodeInput.value.trim() : "";
            if (!/^\d{6}$/.test(otp)) {
                showMessage("Please enter a valid 6-digit verification code.", "error");
                if (otpCodeInput) otpCodeInput.focus();
                return;
            }

            hideMessage();
            verifyOtpButton.disabled = true;
            verifyOtpButtonText.textContent = "Verifying...";

            try {
                const response = await fetch("/api/auth/verify-otp", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    credentials: "include",
                    body: JSON.stringify({
                        email: pendingOtpEmail,
                        otp
                    })
                });

                const data = await response.json().catch(() => ({}));

                if (!response.ok) {
                    throw new Error(
                        data.message || data.error ||
                        "Verification failed. Check your code and try again."
                    );
                }

                showMessage(
                    data.message || "Verification successful. Redirecting...",
                    "success"
                );
                setTimeout(() => {
                    window.location.href = "/dashboard.html";
                }, 500);

            } catch (error) {
                showMessage(
                    error.message || "Unable to verify code.",
                    "error"
                );
            } finally {
                verifyOtpButton.disabled = false;
                verifyOtpButtonText.textContent = "Verify & Sign In";
            }
        });
    }

    // Resend OTP
    if (resendOtpButton) {
        resendOtpButton.addEventListener("click", async () => {
            resendOtpButton.disabled = true;
            const originalLabel = resendOtpButton.textContent;
            resendOtpButton.textContent = "Sending...";

            try {
                const response = await fetch("/api/auth/resend-otp", {
                    method: "POST",
                    credentials: "include"
                });

                const data = await response.json().catch(() => ({}));

                if (!response.ok) {
                    throw new Error(
                        data.message || "Unable to resend verification code."
                    );
                }

                showMessage(
                    data.message || "A new verification code has been sent.",
                    "info"
                );
                if (otpCodeInput) {
                    otpCodeInput.value = "";
                    otpCodeInput.focus();
                }
            } catch (error) {
                showMessage(error.message, "error");
            } finally {
                resendOtpButton.disabled = false;
                resendOtpButton.textContent = originalLabel;
            }
        });
    }

    if (backToLoginButton) {
        backToLoginButton.addEventListener("click", exitOtpStep);
    }

});
