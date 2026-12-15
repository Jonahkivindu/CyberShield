
const ASSESSMENT_API = "/api/admin/assessments";
const CATEGORY_API = "/api/admin/categories";

document.addEventListener("DOMContentLoaded", () => {
    const refreshBtn = document.getElementById("refreshAssessmentsBtn");
    const searchInput = document.getElementById("assessmentSearch");
    const categoryFilter = document.getElementById("assessmentCategoryFilter");
    const riskFilter = document.getElementById("assessmentRiskFilter");
    const statusFilter = document.getElementById("assessmentStatusFilter");
    const tableBody = document.getElementById("assessmentsTableBody");
    const messageBox = document.getElementById("assessmentMonitoringMessage");
    const detailsContainer = document.getElementById("assessmentDetailsContainer");
    const detailsContent = document.getElementById("assessmentDetailsContent");
    const closeDetailsBtn = document.getElementById("closeAssessmentDetailsBtn");

    let assessments = [];

    function escapeHtml(value) {
        return String(value ?? "")
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#039;");
    }

    function showMessage(message, type = "info") {
        messageBox.hidden = false;
        messageBox.textContent = message;
        messageBox.dataset.type = type;
    }

    function hideMessage() {
        messageBox.hidden = true;
        messageBox.textContent = "";
    }

    async function apiRequest(url, options = {}) {
        const response = await fetch(url, {
            credentials: "include",
            ...options,
            headers: {
                "Content-Type": "application/json",
                ...(options.headers || {})
            }
        });

        if (response.status === 401 || response.status === 403) {
            throw new Error("Administrator access is required. Please log in again.");
        }

        if (!response.ok) {
            const errorText = await response.text();
            throw new Error(errorText || `Request failed: HTTP ${response.status}`);
        }

        if (response.status === 204) {
            return null;
        }

        return response.json();
    }

    function formatDate(dateValue) {
        if (!dateValue) return "—";

        const date = new Date(dateValue);

        if (Number.isNaN(date.getTime())) {
            return escapeHtml(dateValue);
        }

        return date.toLocaleString();
    }

    function formatLabel(value) {
        if (!value) return "Not specified";

        return String(value)
            .replace(/_/g, " ")
            .toLowerCase()
            .replace(/\b\w/g, character => character.toUpperCase());
    }

    function riskClass(risk) {
        switch (String(risk || "").toUpperCase()) {
            case "LOW":
                return "low";
            case "MEDIUM":
                return "medium";
            case "HIGH":
                return "high";
            case "CRITICAL":
                return "critical";
            default:
                return "unknown";
        }
    }

    function renderRisk(risk) {
        const label = risk ? formatLabel(risk) : "Not assessed";

        return `
            <span class="assessment-risk-badge ${riskClass(risk)}">
                ${escapeHtml(label)}
            </span>
        `;
    }

    function renderStatus(status) {
        const normalized = String(status || "").toUpperCase();
        const cssClass = normalized === "COMPLETED"
            ? "completed"
            : normalized === "IN_PROGRESS"
                ? "in-progress"
                : "other";

        return `
            <span class="assessment-status-badge ${cssClass}">
                ${escapeHtml(formatLabel(status))}
            </span>
        `;
    }

    async function loadSummary() {
        const summary = await apiRequest(`${ASSESSMENT_API}/summary`);

        document.getElementById("monitorTotalAssessments").textContent =
            summary.totalAssessments ?? 0;

        document.getElementById("monitorCompletedAssessments").textContent =
            summary.completedAssessments ?? 0;

        document.getElementById("monitorInProgressAssessments").textContent =
            summary.inProgressAssessments ?? 0;

        document.getElementById("monitorHighRiskAssessments").textContent =
            summary.highRiskAssessments ?? 0;

        document.getElementById("monitorCriticalRiskAssessments").textContent =
            summary.criticalRiskAssessments ?? 0;
    }

    async function loadCategories() {
        const categories = await apiRequest(CATEGORY_API);

        categoryFilter.innerHTML =
            '<option value="">All Categories</option>';

        categories.forEach(category => {
            const option = document.createElement("option");
            option.value = category.name;
            option.textContent = category.name;
            categoryFilter.appendChild(option);
        });
    }

    async function loadAssessments() {
        hideMessage();

        tableBody.innerHTML = `
            <tr>
                <td colspan="7">Loading assessments...</td>
            </tr>
        `;

        const params = new URLSearchParams();

        const search = searchInput.value.trim();
        const category = categoryFilter.value;
        const risk = riskFilter.value;
        const status = statusFilter.value;

        if (search) params.append("search", search);
        if (category) params.append("category", category);
        if (risk) params.append("riskLevel", risk);
        if (status) params.append("status", status);

        try {
            const query = params.toString();
            const url = query
                ? `${ASSESSMENT_API}?${query}`
                : ASSESSMENT_API;

            assessments = await apiRequest(url);

            renderAssessments(assessments);

            document.getElementById("assessmentCount").textContent =
                `${assessments.length} assessment${assessments.length === 1 ? "" : "s"}`;

        } catch (error) {
            tableBody.innerHTML = `
                <tr>
                    <td colspan="7">Unable to load assessments.</td>
                </tr>
            `;

            showMessage(error.message, "error");
        }
    }

    function renderAssessments(records) {
        if (!records || records.length === 0) {
            tableBody.innerHTML = `
                <tr>
                    <td colspan="7">
                        No assessments found matching your search.
                    </td>
                </tr>
            `;
            return;
        }

        tableBody.innerHTML = records.map(assessment => `
            <tr>
                <td>
                    <strong class="assessment-code">
                        ${escapeHtml(assessment.assessmentCode)}
                    </strong>
                </td>

                <td>
                    <div class="assessment-user-name">
                        ${escapeHtml(assessment.userName)}
                    </div>
                    <small class="assessment-user-email">
                        ${escapeHtml(assessment.userEmail)}
                    </small>
                </td>

                <td>${escapeHtml(assessment.categoryName)}</td>

                <td>${renderRisk(assessment.riskLevel)}</td>

                <td>${renderStatus(assessment.status)}</td>

                <td>${formatDate(assessment.startedAt)}</td>

                <td>
                    <button
                        type="button"
                        class="assessment-view-btn"
                        data-assessment-id="${Number(assessment.id)}">
                        View Details
                    </button>
                </td>
            </tr>
        `).join("");
    }

    async function viewAssessmentDetails(id) {
        try {
            detailsContainer.hidden = false;
            detailsContent.innerHTML = "<p>Loading assessment details...</p>";

            detailsContainer.scrollIntoView({
                behavior: "smooth",
                block: "start"
            });

            const assessment = await apiRequest(`${ASSESSMENT_API}/${id}`);

            renderAssessmentDetails(assessment);

        } catch (error) {
            detailsContent.innerHTML = `
                <p>Unable to load assessment details.</p>
            `;
            showMessage(error.message, "error");
        }
    }

    function renderAssessmentDetails(assessment) {
        const answers = assessment.answers || [];
        const findings = assessment.findings || [];
        const matchedRules = assessment.matchedRules || [];

        detailsContent.innerHTML = `
            <div class="assessment-detail-overview">

                <div class="assessment-detail-item">
                    <span>Assessment Code</span>
                    <strong>${escapeHtml(assessment.assessmentCode)}</strong>
                </div>

                <div class="assessment-detail-item">
                    <span>User</span>
                    <strong>${escapeHtml(assessment.userName)}</strong>
                    <small>${escapeHtml(assessment.userEmail)}</small>
                </div>

                <div class="assessment-detail-item">
                    <span>Category</span>
                    <strong>${escapeHtml(assessment.categoryName)}</strong>
                </div>

                <div class="assessment-detail-item">
                    <span>Risk Level</span>
                    ${renderRisk(assessment.riskLevel)}
                </div>

                <div class="assessment-detail-item">
                    <span>Status</span>
                    ${renderStatus(assessment.status)}
                </div>

                <div class="assessment-detail-item">
                    <span>Started At</span>
                    <strong>${formatDate(assessment.startedAt)}</strong>
                </div>

                <div class="assessment-detail-item">
                    <span>Completed At</span>
                    <strong>${formatDate(assessment.completedAt)}</strong>
                </div>

            </div>

            <div class="assessment-detail-section">
                <h4>Assessment Summary</h4>
                <p>${escapeHtml(assessment.summary || "No summary available.")}</p>
            </div>

            <div class="assessment-detail-section">
                <h4>Submitted Assessment Answers (${answers.length})</h4>

                ${answers.length ? `
                    <div class="assessment-answer-list">
                        ${answers.map(answer => `
                            <div class="assessment-answer-item">
                                <strong>${escapeHtml(formatLabel(answer.factKey))}</strong>
                                <span>${escapeHtml(answer.answerValue)}</span>
                            </div>
                        `).join("")}
                    </div>
                ` : "<p>No answers recorded.</p>"}
            </div>

            <div class="assessment-detail-section">
                <h4>Detected Findings (${findings.length})</h4>

                ${findings.length ? findings.map(finding => `
                    <article class="assessment-finding-item">
                        <div class="assessment-finding-heading">
                            <strong>${escapeHtml(finding.title)}</strong>
                            ${renderRisk(finding.riskLevel)}
                        </div>

                        <small>${escapeHtml(finding.findingCode)}</small>

                        <p>${escapeHtml(finding.description)}</p>

                        <small>Category: ${escapeHtml(finding.categoryName)}</small>
                    </article>
                `).join("") : "<p>No findings recorded.</p>"}
            </div>

            <div class="assessment-detail-section">
                <h4>Matched Expert Rules (${matchedRules.length})</h4>

                ${matchedRules.length ? matchedRules.map(rule => `
                    <article class="assessment-rule-item">
                        <strong>${escapeHtml(rule.ruleCode)}</strong>
                        <h5>${escapeHtml(rule.ruleName)}</h5>
                        <p>${escapeHtml(rule.explanation)}</p>
                        <small>Matched: ${formatDate(rule.matchedAt)}</small>
                    </article>
                `).join("") : "<p>No expert rules matched.</p>"}
            </div>
        `;
    }

    refreshBtn.addEventListener("click", refreshAll);

    searchInput.addEventListener("input", loadAssessments);
    categoryFilter.addEventListener("change", loadAssessments);
    riskFilter.addEventListener("change", loadAssessments);
    statusFilter.addEventListener("change", loadAssessments);

    tableBody.addEventListener("click", event => {
        const button = event.target.closest(".assessment-view-btn");

        if (!button) return;

        viewAssessmentDetails(button.dataset.assessmentId);
    });

    closeDetailsBtn.addEventListener("click", () => {
        detailsContainer.hidden = true;
    });

    async function refreshAll() {
        refreshBtn.disabled = true;
        refreshBtn.textContent = "Refreshing...";

        try {
            await Promise.all([
                loadSummary(),
                loadCategories()
            ]);

            await loadAssessments();

        } catch (error) {
            showMessage(error.message, "error");
        } finally {
            refreshBtn.disabled = false;
            refreshBtn.textContent = "↻ Refresh Assessments";
        }
    }

    refreshAll();
});
