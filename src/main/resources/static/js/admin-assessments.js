
const ASSESSMENT_API = "/api/admin/assessments";
const CATEGORY_API = "/api/admin/categories";

document.addEventListener("DOMContentLoaded", () => {
    loadSummary();
    loadCategories();
    loadAssessments();

    document.getElementById("assessmentSearch")
        ?.addEventListener("input", loadAssessments);

    document.getElementById("assessmentCategoryFilter")
        ?.addEventListener("change", loadAssessments);

    document.getElementById("assessmentRiskFilter")
        ?.addEventListener("change", loadAssessments);

    document.getElementById("assessmentStatusFilter")
        ?.addEventListener("change", loadAssessments);

    document.getElementById("closeAssessmentDetailsBtn")
        ?.addEventListener("click", closeAssessmentDetails);

    document.getElementById("assessmentsTableBody")
        ?.addEventListener("click", handleAssessmentAction);
});

// ===============================
// LOAD STATISTICS
// ===============================

async function loadSummary() {
    try {
        const response = await fetch(`${ASSESSMENT_API}/summary`, {
            credentials: "include"
        });

        if (!response.ok) {
            throw new Error("Could not load assessment statistics.");
        }

        const data = await response.json();

        setText("monitorTotalAssessments", data.totalAssessments);
        setText("monitorCompletedAssessments", data.completedAssessments);
        setText("monitorInProgressAssessments", data.inProgressAssessments);
        setText("monitorHighRiskAssessments", data.highRiskAssessments);
        setText("monitorCriticalRiskAssessments", data.criticalRiskAssessments);

    } catch (error) {
        console.error("Statistics error:", error);
    }
}

// ===============================
// LOAD CATEGORIES
// ===============================

async function loadCategories() {
    const select = document.getElementById("assessmentCategoryFilter");

    if (!select) return;

    try {
        const response = await fetch(CATEGORY_API, {
            credentials: "include"
        });

        if (!response.ok) {
            throw new Error("Could not load categories.");
        }

        const categories = await response.json();

        select.innerHTML = '<option value="">All Categories</option>';

        categories.forEach(category => {
            const option = document.createElement("option");
            option.value = category.name;
            option.textContent = category.name;
            select.appendChild(option);
        });

    } catch (error) {
        console.error("Category loading error:", error);
    }
}

// ===============================
// LOAD ASSESSMENTS
// ===============================

async function loadAssessments() {
    const tbody = document.getElementById("assessmentsTableBody");

    if (!tbody) return;

    tbody.innerHTML = `
        <tr>
            <td colspan="7">Loading assessments...</td>
        </tr>
    `;

    try {
        const params = new URLSearchParams();

        const search = document.getElementById("assessmentSearch")?.value.trim();
        const category = document.getElementById("assessmentCategoryFilter")?.value;
        const risk = document.getElementById("assessmentRiskFilter")?.value;
        const status = document.getElementById("assessmentStatusFilter")?.value;

        if (search) params.append("search", search);
        if (category) params.append("category", category);
        if (risk) params.append("riskLevel", risk);
        if (status) params.append("status", status);

        const url = params.toString()
            ? `${ASSESSMENT_API}?${params.toString()}`
            : ASSESSMENT_API;

        const response = await fetch(url, {
            credentials: "include"
        });

        if (!response.ok) {
            throw new Error(`Assessment request failed: ${response.status}`);
        }

        const assessments = await response.json();

        if (!Array.isArray(assessments)) {
            throw new Error("Unexpected assessment response format.");
        }

        renderAssessments(assessments);

        setText("assessmentCount", `${assessments.length} assessments`);

    } catch (error) {
        console.error("Assessment loading error:", error);

        tbody.innerHTML = `
            <tr>
                <td colspan="7">Unable to load assessments. Please refresh.</td>
            </tr>
        `;

        setText("assessmentCount", "Unable to load assessments");
        showAssessmentMessage(error.message, "error");
    }
}

// ===============================
// DISPLAY ASSESSMENT TABLE
// ===============================

function renderAssessments(assessments) {
    const tbody = document.getElementById("assessmentsTableBody");

    if (!tbody) return;

    if (assessments.length === 0) {
        tbody.innerHTML = `
            <tr>
                <td colspan="7">No assessments found.</td>
            </tr>
        `;
        return;
    }

    tbody.innerHTML = assessments.map(item => `
        <tr>
            <td>
                <strong>${escapeHTML(item.assessmentCode)}</strong>
            </td>

            <td>
                ${escapeHTML(item.userName)}
                <br>
                <small>${escapeHTML(item.userEmail)}</small>
            </td>

            <td>${escapeHTML(item.categoryName)}</td>

            <td>
                <span class="risk-badge ${getRiskClass(item.riskLevel)}">
                    ${escapeHTML(item.riskLevel || "NOT ASSESSED")}
                </span>
            </td>

            <td>
                <span class="status-badge ${getStatusClass(item.status)}">
                    ${escapeHTML(item.status)}
                </span>
            </td>

            <td>${formatDate(item.startedAt)}</td>

            <td>
                <button
                    type="button"
                    class="view-assessment-btn"
                    data-assessment-id="${Number(item.id)}">
                    View Details
                </button>
            </td>
        </tr>
    `).join("");
}

// ===============================
// VIEW DETAILS BUTTON
// ===============================

async function handleAssessmentAction(event) {
    const button = event.target.closest(".view-assessment-btn");

    if (!button) return;

    const assessmentId = button.dataset.assessmentId;

    if (!assessmentId || !Number.isInteger(Number(assessmentId))) {
        return;
    }

    await loadAssessmentDetails(assessmentId);
}

// ===============================
// LOAD ASSESSMENT DETAILS
// ===============================

async function loadAssessmentDetails(id) {
    const container = document.getElementById("assessmentDetailsContainer");
    const content = document.getElementById("assessmentDetailsContent");

    if (!container || !content) return;

    container.hidden = false;
    content.innerHTML = "<p>Loading assessment details...</p>";

    try {
        const response = await fetch(`${ASSESSMENT_API}/${id}`, {
            credentials: "include"
        });

        if (!response.ok) {
            throw new Error(`Could not load details: ${response.status}`);
        }

        const assessment = await response.json();

        renderAssessmentDetails(assessment);

        container.scrollIntoView({
            behavior: "smooth",
            block: "start"
        });

    } catch (error) {
        console.error("Assessment details error:", error);
        content.innerHTML = `
            <p>Unable to load assessment details.</p>
        `;
    }
}

// ===============================
// DISPLAY ASSESSMENT DETAILS
// ===============================

function renderAssessmentDetails(item) {
    const content = document.getElementById("assessmentDetailsContent");

    if (!content) return;

    const answers = item.answers || [];
    const findings = item.findings || [];
    const rules = item.matchedRules || [];

    content.innerHTML = `
        <div class="assessment-detail-overview">

            <h3>${escapeHTML(item.assessmentCode)}</h3>

            <p><strong>User:</strong> ${escapeHTML(item.userName)}</p>
            <p><strong>Email:</strong> ${escapeHTML(item.userEmail)}</p>
            <p><strong>Category:</strong> ${escapeHTML(item.categoryName)}</p>

            <p><strong>Risk Level:</strong>
                <span class="risk-badge ${getRiskClass(item.riskLevel)}">
                    ${escapeHTML(item.riskLevel)}
                </span>
            </p>

            <p><strong>Status:</strong> ${escapeHTML(item.status)}</p>
            <p><strong>Date Submitted:</strong> ${formatDate(item.startedAt)}</p>

            <div class="assessment-summary">
                <h4>Assessment Summary</h4>
                <p>${escapeHTML(item.summary || "No summary available.")}</p>
            </div>
        </div>

        <div class="assessment-detail-section">
            <h4>Submitted Answers (${answers.length})</h4>

            ${answers.length ? answers.map(answer => `
                <div class="answer-item">
                    <strong>${escapeHTML(answer.factKey)}</strong>
                    <span>${escapeHTML(answer.answerValue)}</span>
                </div>
            `).join("") : "<p>No answers recorded.</p>"}
        </div>

        <div class="assessment-detail-section">
            <h4>Detected Findings (${findings.length})</h4>

            ${findings.length ? findings.map(finding => `
                <div class="finding-card">
                    <h5>${escapeHTML(finding.title)}</h5>

                    <span class="risk-badge ${getRiskClass(finding.riskLevel)}">
                        ${escapeHTML(finding.riskLevel)}
                    </span>

                    <p>${escapeHTML(finding.description)}</p>
                    <small>${escapeHTML(finding.findingCode)}</small>
                </div>
            `).join("") : "<p>No findings recorded.</p>"}
        </div>

        <div class="assessment-detail-section">
            <h4>Matched Expert Rules (${rules.length})</h4>

            ${rules.length ? rules.map(rule => `
                <div class="matched-rule-card">
                    <h5>${escapeHTML(rule.ruleCode)} - ${escapeHTML(rule.ruleName)}</h5>
                    <p>${escapeHTML(rule.explanation)}</p>
                </div>
            `).join("") : "<p>No expert rules matched.</p>"}
        </div>
    `;
}

// ===============================
// CLOSE DETAILS
// ===============================

function closeAssessmentDetails() {
    const container = document.getElementById("assessmentDetailsContainer");

    if (container) {
        container.hidden = true;
    }
}

// ===============================
// HELPER FUNCTIONS
// ===============================

function setText(id, value) {
    const element = document.getElementById(id);

    if (element) {
        element.textContent = value ?? 0;
    }
}

function escapeHTML(value) {
    return String(value ?? "").replace(/[&<>"']/g, character => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#039;"
    })[character]);
}

function getRiskClass(risk) {
    return `risk-${String(risk || "").toLowerCase()}`;
}

function getStatusClass(status) {
    return `status-${String(status || "").toLowerCase().replaceAll("_", "-")}`;
}

function formatDate(date) {
    if (!date) return "Not available";

    const parsed = new Date(date);

    if (Number.isNaN(parsed.getTime())) {
        return escapeHTML(date);
    }

    return escapeHTML(parsed.toLocaleString());
}

function showAssessmentMessage(message, type) {
    const element = document.getElementById("assessmentMonitoringMessage");

    if (!element) return;

    element.hidden = false;
    element.textContent = message;
    element.dataset.type = type;
}
