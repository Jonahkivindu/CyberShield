
document.addEventListener("DOMContentLoaded", () => {
    const API = "/api/admin/recommendations";

    const tableBody = document.getElementById("recommendationsTableBody");
    const searchInput = document.getElementById("recommendationSearch");
    const countElement = document.getElementById("recommendationCount");
    const messageElement = document.getElementById("recommendationManagementMessage");

    const formContainer = document.getElementById("recommendationFormContainer");
    const form = document.getElementById("recommendationForm");

    const addButton = document.getElementById("addRecommendationBtn");
    const refreshButton = document.getElementById("refreshRecommendationsBtn");
    const cancelButton = document.getElementById("cancelRecommendationBtn");
    const closeButton = document.getElementById("closeRecommendationFormBtn");

    const idInput = document.getElementById("recommendationId");
    const codeInput = document.getElementById("recommendationCode");
    const titleInput = document.getElementById("recommendationTitle");
    const descriptionInput = document.getElementById("recommendationDescription");
    const stepsInput = document.getElementById("recommendationActionSteps");

    const formTitle = document.getElementById("recommendationFormTitle");
    const saveButton = document.getElementById("saveRecommendationBtn");

    let recommendations = [];

    function escapeHTML(value) {
        return String(value ?? "").replace(/[&<>"']/g, character => ({
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#39;"
        })[character]);
    }

    function showMessage(message, type = "success") {
        messageElement.className = `management-message ${type}`;
        messageElement.textContent = message;
    }

    function clearMessage() {
        messageElement.textContent = "";
        messageElement.className = "";
    }

    async function request(url, options = {}) {
        const response = await fetch(url, {
            ...options,
            credentials: "include",
            headers: {
                "Content-Type": "application/json",
                ...(options.headers || {})
            }
        });

        if (!response.ok) {
            let message = `Request failed (${response.status})`;

            try {
                const data = await response.json();
                message = data.message || data.error || message;
            } catch {
                // Keep the default message.
            }

            throw new Error(message);
        }

        if (response.status === 204) {
            return null;
        }

        return response.json();
    }

    function isActive(item) {
        return item.active ?? item.isActive ?? false;
    }

    function renderRecommendations() {
        const search = searchInput.value.trim().toLowerCase();

        const filtered = recommendations.filter(item => {
            const searchable = [
                item.code,
                item.title,
                item.description,
                item.actionSteps
            ].join(" ").toLowerCase();

            return searchable.includes(search);
        });

        countElement.textContent =
            `${filtered.length} of ${recommendations.length} recommendations`;

        if (filtered.length === 0) {
            tableBody.innerHTML = `
                <tr>
                    <td colspan="6" class="empty-state">
                        No recommendations found.
                    </td>
                </tr>
            `;
            return;
        }

        tableBody.innerHTML = filtered.map(item => {
            const active = isActive(item);

            return `
                <tr>
                    <td><strong>${escapeHTML(item.code)}</strong></td>
                    <td>${escapeHTML(item.title)}</td>
                    <td class="description-cell">
                        ${escapeHTML(item.description)}
                    </td>
                    <td class="description-cell">
                        ${escapeHTML(item.actionSteps)}
                    </td>
                    <td>
                        <span class="status-badge ${active ? "active" : "inactive"}">
                            ${active ? "Active" : "Inactive"}
                        </span>
                    </td>
                    <td>
                        <div class="table-actions">
                            <button
                                type="button"
                                class="small-action-btn edit-btn"
                                data-action="edit"
                                data-id="${item.id}"
                            >Edit</button>

                            <button
                                type="button"
                                class="small-action-btn ${active ? "deactivate-btn" : "activate-btn"}"
                                data-action="status"
                                data-id="${item.id}"
                                data-active="${!active}"
                            >${active ? "Deactivate" : "Activate"}</button>
                        </div>
                    </td>
                </tr>
            `;
        }).join("");
    }

    async function loadRecommendations() {
        tableBody.innerHTML = `
            <tr><td colspan="6">Loading recommendations...</td></tr>
        `;

        try {
            const data = await request(API);
            recommendations = Array.isArray(data) ? data : [];
            renderRecommendations();
            clearMessage();
        } catch (error) {
            tableBody.innerHTML = `
                <tr><td colspan="6">Unable to load recommendations.</td></tr>
            `;
            showMessage(error.message, "error");
        }
    }

    function openForm(item = null) {
        clearMessage();
        form.reset();

        if (item) {
            formTitle.textContent = "Edit Recommendation";
            saveButton.textContent = "Update Recommendation";

            idInput.value = item.id;
            codeInput.value = item.code || "";
            titleInput.value = item.title || "";
            descriptionInput.value = item.description || "";
            stepsInput.value = item.actionSteps || "";
        } else {
            formTitle.textContent = "Add Recommendation";
            saveButton.textContent = "Save Recommendation";
            idInput.value = "";
        }

        formContainer.hidden = false;
        formContainer.scrollIntoView({ behavior: "smooth", block: "start" });
    }

    function closeForm() {
        formContainer.hidden = true;
        form.reset();
        idInput.value = "";
    }

    addButton.addEventListener("click", () => openForm());
    cancelButton.addEventListener("click", closeForm);
    closeButton.addEventListener("click", closeForm);

    refreshButton.addEventListener("click", loadRecommendations);
    searchInput.addEventListener("input", renderRecommendations);

    form.addEventListener("submit", async event => {
        event.preventDefault();
        clearMessage();

        const id = idInput.value;

        const payload = {
            code: codeInput.value.trim(),
            title: titleInput.value.trim(),
            description: descriptionInput.value.trim(),
            actionSteps: stepsInput.value.trim()
        };

        if (!payload.code || !payload.title ||
            !payload.description || !payload.actionSteps) {
            showMessage("Please complete all fields.", "error");
            return;
        }

        saveButton.disabled = true;
        saveButton.textContent = id ? "Updating..." : "Saving...";

        try {
            await request(id ? `${API}/${id}` : API, {
                method: id ? "PUT" : "POST",
                body: JSON.stringify(payload)
            });

            closeForm();
            await loadRecommendations();

            showMessage(
                id ? "Recommendation updated successfully."
                   : "Recommendation created successfully.",
                "success"
            );
        } catch (error) {
            showMessage(error.message, "error");
        } finally {
            saveButton.disabled = false;
            saveButton.textContent = idInput.value
                ? "Update Recommendation"
                : "Save Recommendation";
        }
    });

    tableBody.addEventListener("click", async event => {
        const button = event.target.closest("button[data-action]");
        if (!button) return;

        const id = Number(button.dataset.id);
        const action = button.dataset.action;

        const item = recommendations.find(rec => rec.id === id);
        if (!item) return;

        if (action === "edit") {
            openForm(item);
            return;
        }

        if (action === "status") {
            const active = button.dataset.active === "true";
            const actionText = active ? "activate" : "deactivate";

            if (!confirm(`Are you sure you want to ${actionText} this recommendation?`)) {
                return;
            }

            try {
                await request(`${API}/${id}/status?active=${active}`, {
                    method: "PATCH"
                });

                await loadRecommendations();
                showMessage(
                    `Recommendation ${active ? "activated" : "deactivated"} successfully.`,
                    "success"
                );
            } catch (error) {
                showMessage(error.message, "error");
            }
        }
    });

    loadRecommendations();
});
