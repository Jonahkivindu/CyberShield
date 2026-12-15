
document.addEventListener("DOMContentLoaded", () => {

    const loginForm = document.getElementById("loginForm");
    const loginMessage = document.getElementById("loginMessage");
    const loginButton = document.getElementById("loginButton");
    const loginButtonText = document.getElementById("loginButtonText");

    const passwordInput = document.getElementById("password");
    const togglePassword = document.getElementById("togglePassword");

    // Show or hide password
    if (togglePassword && passwordInput) {
        togglePassword.addEventListener("click", () => {

            const isPassword = passwordInput.type === "password";

            passwordInput.type = isPassword ? "text" : "password";
            togglePassword.textContent = isPassword ? "Hide" : "Show";

        });
    }

    // Login form submission
    if (loginForm) {

        loginForm.addEventListener("submit", async (event) => {

            event.preventDefault();

            const email = document.getElementById("email").value.trim();
            const password = passwordInput.value;

            loginMessage.className = "message hidden";

            loginButton.disabled = true;
            loginButtonText.textContent = "Signing in...";

            try {

                const response = await fetch("/api/auth/login", {

                    method: "POST",

                    headers: {
                        "Content-Type": "application/json"
                    },

                    credentials: "include",

                    body: JSON.stringify({
                        email: email,
                        password: password
                    })

                });

                const data = await response.json();

                if (!response.ok) {

                    throw new Error(
                        data.message || data.error ||
                        "Login failed. Check your email and password."
                    );

                }

                loginMessage.textContent = data.message || "Login successful.";
                loginMessage.className = "message success";

                // Allow the session cookie to be stored before navigation.
                // The dashboard will be implemented in the next stage.
                setTimeout(() => {
                    window.location.href = "/dashboard.html";
                }, 700);

            } catch (error) {

                loginMessage.textContent =
                    error.message || "Unable to connect to CyberShield.";

                loginMessage.className = "message error";

            } finally {

                loginButton.disabled = false;
                loginButtonText.textContent = "Sign In";

            }

        });

    }

});
