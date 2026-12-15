
document.addEventListener("DOMContentLoaded", () => {
    const API_URL = "/api/admin/audit-logs";

    const tableBody = document.getElementById("auditLogsTableBody");
    const messageBox = document.getElementById("auditLogMessage");

    const searchInput = document.getElementById("auditSearch");
    const actionFilter = document.getElementById("auditActionFilter");
    const entityFilter = document.getElementById("auditEntityFilter");

    const refreshButton = document.getElementById("refreshAuditLogsBtn");

    const detailsContainer = document.getElementById("auditDetailsContainer");
    const detailsContent = document.getElementById("auditDetailsContent");
    const closeDetailsButton = document.getElementById("closeAuditDetailsBtn");

    let allAuditLogs = [];
    let filteredAuditLogs = [];

    async function loadAuditLogs() {
        showMessage("", "");

        tableBody.innerHTML = `
            <tr>
                <td colspan="7">Loading audit logs...</td>
            </tr>
        `;

        try {
            const response = await fetch(API_URL, {
                method: "GET",
                credentials: "include"
            });

            if (!response.ok) {
                throw new Error("Unable to load audit logs. HTTP " + response.status);
            }

            allAuditLogs = await response.json();

            populateFilters();
            updateStatistics();
            applyFilters();

        } catch (error) {
            console.error("Audit logs error:", error);

            tableBody.innerHTML = `
                <tr>
                    <td colspan="7">Failed to load audit logs.</td>
                </tr>
            `;

            showMessage(error.message, "error");
        }
    }

    function populateFilters() {
        const actions = [
            ...new Set(
                allAuditLogs
                    .map(log => log.action)
                    .filter(Boolean)
            )
        ].sort();

        const entityTypes = [
            ...new Set(
                allAuditLogs
                    .map(log => log.entityType)
                    .filter(Boolean)
            )
        ].sort();

        const selectedAction = actionFilter.value;
        const selectedEntity = entityFilter.value;

        actionFilter.innerHTML = `<option value="">All Actions</option>`;
        entityFilter.innerHTML = `<option value="">All Entity Types</option>`;

        actions.forEach(action => {
            actionFilter.add(new Option(action, action));
        });

        entityTypes.forEach(entity => {
            entityFilter.add(new Option(entity, entity));
        });

        actionFilter.value = selectedAction;
        entityFilter.value = selectedEntity;
    }

    function updateStatistics() {
        document.getElementById("auditTotalCount").textContent =
            allAuditLogs.length;

        document.getElementById("auditCreateCount").textContent =
            countAction("CREATE");

        document.getElementById("auditUpdateCount").textContent =
            countAction("UPDATE");

        document.getElementById("auditDeleteCount").textContent =
            countAction("DELETE");
    }

    function countAction(action) {
        return allAuditLogs.filter(log =>
            (log.action || "").toUpperCase() === action
        ).length;
    }

    function applyFilters() {
        const search = searchInput.value.trim().toLowerCase();
        const action = actionFilter.value.toLowerCase();
        const entity = entityFilter.value.toLowerCase();

        filteredAuditLogs = allAuditLogs.filter(log => {
            const searchableText = [
                log.userName,
                log.userEmail,
                log.action,
                log.entityType,
                log.entityId,
                JSON.stringify(log.details || {})
            ].join(" ").toLowerCase();

            const matchesSearch =
                !search || searchableText.includes(search);

            const matchesAction =
                !action || (log.action || "").toLowerCase() === action;

            const matchesEntity =
                !entity || (log.entityType || "").toLowerCase() === entity;

            return matchesSearch && matchesAction && matchesEntity;
        });

        renderAuditLogs();

        document.getElementById("auditLogCount").textContent =
            `${filteredAuditLogs.length} records`;
    }

    function renderAuditLogs() {
        if (filteredAuditLogs.length === 0) {
            tableBody.innerHTML = `
                <tr>
                    <td colspan="7" class="audit-empty">
                        No audit records found.
                    </td>
                </tr>
            `;
            return;
        }

        tableBody.innerHTML = filteredAuditLogs.map(log => `
            <tr>
                <td>#${escapeHTML(log.id)}</td>

                <td>
                    <div class="audit-user">
                        <strong>${escapeHTML(log.userName || "System")}</strong>
                        <small>${escapeHTML(log.userEmail || "N/A")}</small>
                    </div>
                </td>

                <td>
                    <span class="audit-action-badge ${getActionClass(log.action)}">
                        ${escapeHTML(log.action || "UNKNOWN")}
                    </span>
                </td>

                <td>${escapeHTML(log.entityType || "N/A")}</td>

                <td>${escapeHTML(log.entityId ?? "N/A")}</td>

                <td>${formatDate(log.createdAt)}</td>

                <td>
                    <button
                        type="button"
                        class="audit-view-btn"
                        data-audit-id="${escapeHTML(log.id)}">
                        View Details
                    </button>
                </td>
            </tr>
        `).join("");
    }

    function showAuditDetails(logId) {
        const log = allAuditLogs.find(item =>
            String(item.id) === String(logId)
        );

        if (!log) {
            showMessage("The selected audit record could not be found.", "error");
            return;
        }

        const details = log.details || {};

        detailsContent.innerHTML = `
            <div class="audit-detail-grid">

                <div class="audit-detail-item">
                    <span>Activity ID</span>
                    <strong>#${escapeHTML(log.id)}</strong>
                </div>

                <div class="audit-detail-item">
                    <span>Performed By</span>
                    <strong>${escapeHTML(log.userName || "System")}</strong>
                </div>

                <div class="audit-detail-item">
                    <span>Email Address</span>
                    <strong>${escapeHTML(log.userEmail || "N/A")}</strong>
                </div>

                <div class="audit-detail-item">
                    <span>Action</span>
                    <strong>${escapeHTML(log.action || "N/A")}</strong>
                </div>

                <div class="audit-detail-item">
                    <span>Entity Type</span>
                    <strong>${escapeHTML(log.entityType || "N/A")}</strong>
                </div>

                <div class="audit-detail-item">
                    <span>Entity ID</span>
                    <strong>${escapeHTML(log.entityId ?? "N/A")}</strong>
                </div>

                <div class="audit-detail-item">
                    <span>Date and Time</span>
                    <strong>${formatDate(log.createdAt)}</strong>
                </div>

            </div>

            <div class="audit-json-container">
                <h4>Additional Activity Information</h4>
                <pre>${escapeHTML(JSON.stringify(details, null, 4))}</pre>
            </div>
        `;

        detailsContainer.hidden = false;
        detailsContainer.scrollIntoView({
            behavior: "smooth",
            block: "start"
        });
    }

    function getActionClass(action) {
        switch ((action || "").toUpperCase()) {
            case "CREATE":
                return "audit-action-create";
            case "UPDATE":
                return "audit-action-update";
            case "DELETE":
                return "audit-action-delete";
            case "LOGIN":
                return "audit-action-login";
            default:
                return "audit-action-default";
        }
    }

    function formatDate(value) {
        if (!value) return "N/A";

        const date = new Date(value);

        if (Number.isNaN(date.getTime())) {
            return escapeHTML(value);
        }

        return date.toLocaleString();
    }

    function escapeHTML(value) {
        return String(value ?? "").replace(/[&<>"']/g, character => ({
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#39;"
        })[character]);
    }

    function showMessage(message, type) {
        if (!message) {
            messageBox.hidden = true;
            messageBox.textContent = "";
            messageBox.className = "audit-log-message";
            return;
        }

        messageBox.hidden = false;
        messageBox.textContent = message;
        messageBox.className = `audit-log-message ${type}`;
    }

    searchInput.addEventListener("input", applyFilters);
    actionFilter.addEventListener("change", applyFilters);
    entityFilter.addEventListener("change", applyFilters);

    refreshButton.addEventListener("click", loadAuditLogs);

    tableBody.addEventListener("click", event => {
        const button = event.target.closest("[data-audit-id]");

        if (button) {
            showAuditDetails(button.dataset.auditId);
        }
    });

    closeDetailsButton.addEventListener("click", () => {
        detailsContainer.hidden = true;
    });

    loadAuditLogs();
});
