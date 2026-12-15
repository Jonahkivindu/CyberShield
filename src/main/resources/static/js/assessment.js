document.addEventListener("DOMContentLoaded", () => {
    const categorySelect = document.getElementById("categoryCode");
    const questionsContainer = document.getElementById("questionsContainer");
    const assessmentForm = document.getElementById("assessmentForm");
    const message = document.getElementById("assessmentMessage");
    const submitButton = document.getElementById("submitAssessment");

    // FIX: match the id used in assessment.html
    const logoutButton = document.getElementById("logoutButton");

    const questionSets = {
        PHISHING: [
            {
                key: "unknown_sender",
                label: "Is the message from an unknown or unrecognised sender?",
                type: "boolean"
            },
            {
                key: "requests_password",
                label: "Does the message request your password?",
                type: "boolean"
            },
            {
                key: "urgent_language",
                label: "Does the message use urgent or threatening language?",
                type: "boolean"
            },
            {
                key: "requests_sensitive_information",
                label: "Does it request sensitive personal or financial information?",
                type: "boolean"
            }
        ],

        URL_THREAT: [
            {
                key: "uses_http",
                label: "Does the website use HTTP instead of HTTPS?",
                type: "boolean"
            },
            {
                key: "requests_sensitive_information",
                label: "Does the website request sensitive information?",
                type: "boolean"
            }
        ],

        MALWARE: [
            {
                key: "file_from_untrusted_source",
                label: "Did the file come from an unknown or untrusted source?",
                type: "boolean"
            },
            {
                key: "executable_file",
                label: "Is the file executable (for example, .exe or .msi)?",
                type: "boolean"
            }
        ],

        PASSWORD_SECURITY: [
            {
                key: "password_length",
                label: "What is the password length in characters?",
                type: "number"
            },
            {
                key: "password_is_common",
                label: "Is the password common or easy to guess?",
                type: "boolean"
            }
        ]
    };

    function showQuestions(category) {
        questionsContainer.innerHTML = "";

        const questions = questionSets[category];

        if (!questions) {
            questionsContainer.innerHTML =
                "<p>Select a category to display its assessment questions.</p>";
            return;
        }

        questions.forEach(question => {
            const wrapper = document.createElement("div");
            wrapper.className = "question-item";

            const label = document.createElement("label");
            label.textContent = question.label;

            const input = document.createElement("select");
            input.name = question.key;
            input.required = true;

            const placeholder = document.createElement("option");
            placeholder.value = "";
            placeholder.textContent = "Choose an answer";
            input.appendChild(placeholder);

            if (question.type === "boolean") {
                const yes = document.createElement("option");
                yes.value = "true";
                yes.textContent = "Yes";

                const no = document.createElement("option");
                no.value = "false";
                no.textContent = "No";

                input.append(yes, no);
            } else {
                const values = [4, 8, 11, 12, 16, 20, 24, 32, 40];

                values.forEach(value => {
                    const option = document.createElement("option");
                    option.value = value;
                    option.textContent = value + " characters";
                    input.appendChild(option);
                });
            }

            wrapper.append(label, input);
            questionsContainer.appendChild(wrapper);
        });
    }

    categorySelect.addEventListener("change", () => {
        showQuestions(categorySelect.value);
        message.textContent = "";
        message.className = "assessment-message";
    });

    assessmentForm.addEventListener("submit", async event => {
        event.preventDefault();

        const categoryCode = categorySelect.value;

        if (!categoryCode || !questionSets[categoryCode]) {
            message.textContent = "Please select a valid assessment category.";
            message.className = "assessment-message error";
            return;
        }

        const facts = {};

        questionsContainer.querySelectorAll("select").forEach(input => {
            if (input.value === "") {
                return;
            }

            if (input.name === "password_length") {
                facts[input.name] = Number(input.value);
            } else {
                facts[input.name] = input.value === "true";
            }
        });

        if (Object.keys(facts).length !== questionSets[categoryCode].length) {
            message.textContent = "Please answer every question.";
            message.className = "assessment-message error";
            return;
        }

        submitButton.disabled = true;
        submitButton.textContent = "Analysing...";

        message.textContent = "CyberShield is analysing your answers...";
        message.className = "assessment-message";

        try {
            const response = await fetch("/api/user/assessments", {
                method: "POST",
                credentials: "include",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    categoryCode,
                    facts
                })
            });

            const result = await response.json();

            if (response.status === 401 || response.status === 403) {
                window.location.href = "/login.html";
                return;
            }

            if (!response.ok) {
                throw new Error(result.message || "Assessment submission failed.");
            }

            sessionStorage.setItem(
                "cybershieldLatestAssessment",
                JSON.stringify(result)
            );

            window.location.href = "/result.html";

        } catch (error) {
            message.textContent = error.message;
            message.className = "assessment-message error";
        } finally {
            submitButton.disabled = false;
            submitButton.textContent = "Analyse Security Risk";
        }
    });

    if (logoutButton) {
        logoutButton.addEventListener("click", async (event) => {
            event.preventDefault();

            await fetch("/api/auth/logout", {
                method: "POST",
                credentials: "include"
            });

            window.location.href = "/login.html";
        });
    }
});