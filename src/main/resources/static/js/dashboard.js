
document.addEventListener("DOMContentLoaded", async () => {

    const currentDate = document.getElementById("currentDate");

    currentDate.textContent = new Date().toLocaleDateString(
        undefined,
        {
            weekday: "long",
            year: "numeric",
            month: "long",
            day: "numeric"
        }
    );

    const logoutButton = document.getElementById("logoutButton");

    logoutButton.addEventListener("click", async (event) => {

        event.preventDefault();

        try {
            await fetch("/api/auth/logout", {
                method: "POST",
                credentials: "include"
            });
        } finally {
            window.location.href = "/login.html";
        }

    });

    async function loadDashboard() {

        try {

            const [dashboardResponse, assessmentResponse] = await Promise.all([
                fetch("/api/user/dashboard", {
                    credentials: "include"
                }),
                fetch("/api/user/assessments", {
                    credentials: "include"
                })
            ]);

            if (dashboardResponse.status === 401 ||
                dashboardResponse.status === 403) {
                window.location.href = "/login.html";
                return;
            }

            if (!dashboardResponse.ok || !assessmentResponse.ok) {
                throw new Error("Unable to load dashboard information.");
            }

            const dashboard = await dashboardResponse.json();
            const assessments = await assessmentResponse.json();

            document.getElementById("userEmail").textContent =
                dashboard.email || "CyberShield User";

            document.getElementById("userAvatar").textContent =
                (dashboard.email || "U").charAt(0).toUpperCase();

            const completed = assessments.filter(
                item => item.status === "COMPLETED"
            );

            const highRisk = assessments.filter(
                item => ["HIGH", "CRITICAL"].includes(item.overallRiskLevel)
            );

            document.getElementById("totalAssessments").textContent =
                assessments.length;

            document.getElementById("completedAssessments").textContent =
                completed.length;

            document.getElementById("highRiskAssessments").textContent =
                highRisk.length;

            document.getElementById("recentAssessments").innerHTML = "";

            if (assessments.length === 0) {

                document.getElementById("recentAssessments").innerHTML =
                    '<div class="empty-state">No assessments yet. Start your first security assessment.</div>';

            } else {

                const recent = assessments.slice(0, 5);

                recent.forEach(item => {

                    const row = document.createElement("div");
                    row.className = "assessment-row";

                    const information = document.createElement("div");

                    const heading = document.createElement("h4");
                    heading.textContent = item.categoryName;

                    const detail = document.createElement("small");
                    detail.textContent =
                        item.assessmentCode + " · " +
                        (item.startedAt
                            ? new Date(item.startedAt).toLocaleString()
                            : "Date unavailable");

                    information.append(heading, detail);

                    const risk = document.createElement("span");
                    const level = item.overallRiskLevel || "UNKNOWN";

                    risk.className = "risk-badge risk-" + level;
                    risk.textContent = level;

                    row.append(information, risk);

                    row.style.cursor = "pointer";
                    row.addEventListener("click", () => {
                        window.location.href =
                            "/history.html";
                    });

                    document.getElementById("recentAssessments")
                        .appendChild(row);

                });

            }

            // Load actual finding totals from assessment detail records.
            const detailResponses = await Promise.all(
                assessments.map(item =>
                    fetch("/api/user/assessments/" + item.assessmentId, {
                        credentials: "include"
                    })
                )
            );

            let findingCount = 0;

            for (const response of detailResponses) {
                if (response.ok) {
                    const detail = await response.json();
                    findingCount += (detail.findings || []).length;
                }
            }

            document.getElementById("totalFindings").textContent =
                findingCount;

        } catch (error) {

            console.error("Dashboard error:", error);

            document.getElementById("recentAssessments").innerHTML =
                '<div class="empty-state">Unable to load dashboard data. Please refresh.</div>';

        }

    }

    await loadDashboard();

});
