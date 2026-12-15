
document.addEventListener("DOMContentLoaded", () => {

    const registerForm = document.getElementById("registerForm");
    const registerMessage = document.getElementById("registerMessage");
    const registerButton = document.getElementById("registerButton");
    const registerButtonText = document.getElementById("registerButtonText");

    const passwordInput = document.getElementById("password");
    const confirmPasswordInput = document.getElementById("confirmPassword");

    // Show/hide password fields
    document.querySelectorAll("[data-toggle]").forEach(button => {
        button.addEventListener("click", () => {

            const input = document.getElementById(button.dataset.toggle);
            const isPassword = input.type === "password";

            input.type = isPassword ? "text" : "password";
            button.textContent = isPassword ? "Hide" : "Show";

        });
    });

    function showMessage(message, type) {
        registerMessage.textContent = message;
        registerMessage.className = `message ${type}`;
    }

    registerForm.addEventListener("submit", async event => {

        event.preventDefault();

        const firstName = document.getElementById("firstName").value.trim();
        const lastName = document.getElementById("lastName").value.trim();
        const email = document.getElementById("email").value.trim();
        const password = passwordInput.value;
        const confirmPassword = confirmPasswordInput.value;

        registerMessage.className = "message hidden";

        if (password.length < 8) {
            showMessage("Password must contain at least 8 characters.", "error");
            return;
        }

        if (password !== confirmPassword) {
            showMessage("Passwords do not match.", "error");
            confirmPasswordInput.focus();
            return;
        }

        registerButton.disabled = true;
        registerButtonText.textContent = "Creating account...";

        try {

            const response = await fetch("/api/auth/register", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                credentials: "include",
                body: JSON.stringify({
                    firstName,
                    lastName,
                    email,
                    password,
                    confirmPassword
                })
            });

            const data = await response.json().catch(() => ({}));

            if (!response.ok) {
                throw new Error(
                    data.message ||
                    data.error ||
                    "Registration failed. Please check your details."
                );
            }

            showMessage(
                data.message || "Account created successfully! Redirecting to login...",
                "success"
            );

            registerForm.reset();

            setTimeout(() => {
                window.location.href = "/login.html?registered=1";
            }, 1500);

        } catch (error) {

            showMessage(
                error.message || "Unable to connect to CyberShield.",
                "error"
            );

        } finally {

            registerButton.disabled = false;
            registerButtonText.textContent = "Create Account";

        }

    });

});
