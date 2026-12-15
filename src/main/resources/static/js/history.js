
document.addEventListener("DOMContentLoaded", () => {

    const message = document.getElementById("historyMessage");
    const table = document.getElementById("historyTable");
    const tableBody = document.getElementById("historyTableBody");
    const riskFilter = document.getElementById("riskFilter");

    const totalAssessments = document.getElementById("totalAssessments");
    const highRiskCount = document.getElementById("highRiskCount");
    const completedCount = document.getElementById("completedCount");

    let assessments = [];

    // Format assessment date
    function formatDate(value) {

        if (!value) return "—";

        const date = new Date(value);

        if (Number.isNaN(date.getTime())) {
            return value;
        }

        return date.toLocaleString();
    }

    // Create table cell safely
    function createCell(value) {

        const cell = document.createElement("td");
        cell.textContent = value ?? "—";

        return cell;
    }

    // Display message
    function showMessage(text, type = "") {

        message.textContent = text;
        message.className = "history-message " + type;
        message.hidden = false;

        table.hidden = true;
    }

    // Render assessment history
    function renderHistory() {

        const selectedRisk = riskFilter.value;

        const filtered = assessments.filter(item => {

            const risk = (item.overallRiskLevel || "UNKNOWN").toUpperCase();

            if (selectedRisk === "ALL") {
                return true;
            }

            return risk === selectedRisk;
        });

        tableBody.replaceChildren();

        if (filtered.length === 0) {

            showMessage(
                assessments.length === 0
                    ? "You have not submitted any assessments yet."
                    : "No assessments match the selected risk level.",
                "empty"
            );

            return;
        }

        message.hidden = true;
        table.hidden = false;

        filtered.forEach(item => {

            const row = document.createElement("tr");

            // Category
            row.appendChild(
                createCell(item.categoryName || "Unknown Category")
            );

            // Date
            row.appendChild(
                createCell(formatDate(item.startedAt))
            );

            // Risk level
            const riskCell = document.createElement("td");

            const riskBadge = document.createElement("span");

            const risk = (
                item.overallRiskLevel || "UNKNOWN"
            ).toUpperCase();

            riskBadge.className =
                "risk-badge risk-" +
                risk.toLowerCase();

            riskBadge.textContent = risk;

            riskCell.appendChild(riskBadge);
            row.appendChild(riskCell);

            // View results
            const actionCell = document.createElement("td");

            const viewButton = document.createElement("button");

            viewButton.className = "view-result-button";
            viewButton.textContent = "View Results";

            viewButton.addEventListener("click", () => {

                sessionStorage.setItem(
                    "cybershieldLatestAssessment",
                    JSON.stringify({
                        assessmentId: item.assessmentId,
                        assessmentCode: item.assessmentCode,
                        status: item.status
                    })
                );

                window.location.href = "/result.html";
            });

            actionCell.appendChild(viewButton);
            row.appendChild(actionCell);

            tableBody.appendChild(row);
        });
    }

    // Update summary cards
    function updateSummary() {

        totalAssessments.textContent = assessments.length;

        completedCount.textContent =
            assessments.filter(item =>
                (item.status || "").toUpperCase() === "COMPLETED"
            ).length;

        highRiskCount.textContent =
            assessments.filter(item =>
                ["HIGH", "CRITICAL"].includes(
                    (item.overallRiskLevel || "").toUpperCase()
                )
            ).length;
    }

    // Load history from backend
    async function loadHistory() {

        showMessage("Loading your assessment history...");

        try {

            const response = await fetch("/api/user/assessments", {
                method: "GET",
                credentials: "include"
            });

            if (response.status === 401 || response.status === 403) {

                window.location.href = "/login.html";
                return;
            }

            if (!response.ok) {
                throw new Error(
                    "Unable to load assessment history. Please try again."
                );
            }

            const data = await response.json();

            assessments = Array.isArray(data) ? data : [];

            updateSummary();

            renderHistory();

        } catch (error) {

            console.error("Assessment history error:", error);

            showMessage(
                error.message || "Something went wrong while loading your history.",
                "error"
            );
        }
    }

    // Risk filter
    riskFilter.addEventListener("change", renderHistory);

    // Logout
    document.getElementById("logoutBtn").addEventListener(
        "click",
        async () => {

            try {

                await fetch("/api/auth/logout", {
                    method: "POST",
                    credentials: "include"
                });

            } catch (error) {

                console.error("Logout error:", error);

            } finally {

                sessionStorage.removeItem(
                    "cybershieldLatestAssessment"
                );

                window.location.href = "/login.html";
            }
        }
    );

    // Initial load
    loadHistory();

});
