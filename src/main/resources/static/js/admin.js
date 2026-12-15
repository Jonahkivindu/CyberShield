document.addEventListener("DOMContentLoaded", async () => {
    const message = document.getElementById("adminMessage");
    const content = document.getElementById("adminContent");

    try {
        const response = await fetch("/api/admin/dashboard", {
            credentials: "include"
        });

        if (response.status === 401 || response.status === 403) {
            message.textContent =
                "Access denied. Please log in with an administrator account.";

            message.className = "admin-message error";

            setTimeout(() => {
                window.location.href = "/login.html";
            }, 2000);

            return;
        }

        if (!response.ok) {
            throw new Error("Unable to verify administrator access.");
        }

        const data = await response.json();

        document.getElementById("adminEmail").textContent =
            data.email || "Administrator";

        document.getElementById("totalUsers").textContent =
            data.totalUsers ?? 0;

        document.getElementById("totalAssessments").textContent =
            data.totalAssessments ?? 0;

        document.getElementById("highRiskAssessments").textContent =
            data.highRiskAssessments ?? 0;

        document.getElementById("totalRules").textContent =
            data.totalRules ?? 0;

        const initial = (data.email || "A").charAt(0).toUpperCase();
        document.querySelector(".admin-avatar").textContent = initial;

        message.hidden = true;
        content.hidden = false;

    } catch (error) {
        message.textContent = error.message;
        message.className = "admin-message error";
    }

    document.getElementById("logoutBtn").addEventListener("click", async () => {
        try {
            await fetch("/api/auth/logout", {
                method: "POST",
                credentials: "include"
            });
        } finally {
            window.location.href = "/login.html";
        }
    });
});