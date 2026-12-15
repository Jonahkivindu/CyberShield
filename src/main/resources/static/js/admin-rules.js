
document.addEventListener("DOMContentLoaded", () => {
    const API = "/api/admin/rules";
    const CATEGORY_API = "/api/admin/categories";
    const RECOMMENDATION_API = "/api/admin/recommendations";

    const tableBody = document.getElementById("rulesTableBody");
    const formContainer = document.getElementById("ruleFormContainer");
    const form = document.getElementById("ruleForm");
    const message = document.getElementById("ruleManagementMessage");
    const recommendationSelect = document.getElementById("ruleRecommendations");

    let rules = [];
    let categories = [];
    let recommendations = [];

    const operators = [
        "EQUALS",
        "NOT_EQUALS",
        "CONTAINS",
        "NOT_CONTAINS",
        "GREATER_THAN",
        "LESS_THAN",
        "GREATER_THAN_OR_EQUAL",
        "LESS_THAN_OR_EQUAL",
        "EXISTS",
        "NOT_EXISTS"
    ];

    function escapeHtml(value) {
        return String(value ?? "").replace(/[&<>"']/g, char => ({
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#39;"
        })[char]);
    }

    async function request(url, options = {}) {
        const response = await fetch(url, {
            credentials: "include",
            ...options,
            headers: {
                "Content-Type": "application/json",
                ...(options.headers || {})
            }
        });

        if (!response.ok) {
            let error = `Request failed (${response.status})`;

            try {
                const data = await response.json();
                error = data.message || data.detail || error;
            } catch (_) {}

            throw new Error(error);
        }

        if (response.status === 204) return null;

        return response.json();
    }

    function showMessage(text, type = "success") {
        message.innerHTML = `
            <div class="rule-message ${type}">
                ${escapeHtml(text)}
            </div>
        `;

        setTimeout(() => {
            message.innerHTML = "";
        }, 5000);
    }

    async function loadCategories() {
        categories = await request(CATEGORY_API);

        const select = document.getElementById("ruleCategory");

        select.innerHTML = '<option value="">Select category</option>';

        categories.filter(category => category.active).forEach(category => {
            select.innerHTML += `
                <option value="${category.id}">
                    ${escapeHtml(category.name)}
                </option>
            `;
        });
    }

    // Load recommendations from the database.
    async function loadRecommendations() {
        recommendations = await request(RECOMMENDATION_API);

        const selectedIds = Array.from(
            recommendationSelect.selectedOptions
        ).map(option => Number(option.value));

        recommendationSelect.innerHTML = "";

        recommendations
            .filter(recommendation => recommendation.active)
            .forEach(recommendation => {
                const option = document.createElement("option");

                option.value = recommendation.id;
                option.textContent =
                    `${recommendation.code} - ${recommendation.title}`;

                option.selected = selectedIds.includes(
                    Number(recommendation.id)
                );

                recommendationSelect.appendChild(option);
            });
    }

    async function loadRules() {
        try {
            rules = await request(API);
            renderRules();
        } catch (error) {
            showMessage(error.message, "error");
            tableBody.innerHTML = `
                <tr><td colspan="8">Unable to load rules.</td></tr>
            `;
        }
    }

    function renderRules() {
        const search = document.getElementById("ruleSearch")
            .value.toLowerCase();

        const filtered = rules.filter(rule =>
            rule.ruleCode.toLowerCase().includes(search) ||
            rule.name.toLowerCase().includes(search) ||
            rule.categoryName.toLowerCase().includes(search)
        );

        document.getElementById("ruleCount").textContent = rules.length;

        if (!filtered.length) {
            tableBody.innerHTML = `
                <tr><td colspan="8">No matching rules found.</td></tr>
            `;
            return;
        }

        tableBody.innerHTML = filtered.map(rule => {
            const risk = rule.conclusions.find(
                conclusion => conclusion.conclusionType === "RISK_LEVEL"
            );

            return `
                <tr>
                    <td><strong>${escapeHtml(rule.ruleCode)}</strong></td>
                    <td>${escapeHtml(rule.name)}</td>
                    <td>${escapeHtml(rule.categoryName)}</td>
                    <td>${rule.priority}</td>
                    <td>${rule.conditions.length}</td>
                    <td>${escapeHtml(risk?.riskLevel || "N/A")}</td>
                    <td>
                        <span class="rule-status ${rule.active ? "active" : "inactive"}">
                            ${rule.active ? "Active" : "Inactive"}
                        </span>
                    </td>
                    <td>
                        <button class="admin-btn small secondary"
                                data-edit="${rule.id}">Edit</button>

                        <button class="admin-btn small ${rule.active ? "danger" : "primary"}"
                                data-toggle="${rule.id}"
                                data-active="${!rule.active}">
                            ${rule.active ? "Deactivate" : "Activate"}
                        </button>
                    </td>
                </tr>
            `;
        }).join("");
    }

    function addCondition(condition = {}) {
        const container = document.getElementById("conditionsContainer");

        const row = document.createElement("div");
        row.className = "rule-condition-row";

        row.innerHTML = `
            <input type="number" class="condition-group"
                   min="1" value="${condition.conditionGroup || 1}"
                   placeholder="Group" required>

            <input type="text" class="condition-fact"
                   value="${escapeHtml(condition.factKey || "")}"
                   placeholder="Fact key e.g. unknown_sender" required>

            <select class="condition-operator">
                ${operators.map(operator => `
                    <option value="${operator}"
                        ${condition.operator === operator ? "selected" : ""}>
                        ${operator}
                    </option>
                `).join("")}
            </select>

            <input type="text" class="condition-value"
                   value="${escapeHtml(condition.expectedValue ?? "")}"
                   placeholder="Expected value" required>

            <button type="button" class="remove-rule-row">Remove</button>
        `;

        container.appendChild(row);
    }

    function addConclusion(conclusion = {}) {
        const container = document.getElementById("conclusionsContainer");

        const row = document.createElement("div");
        row.className = "rule-conclusion-row";

        row.innerHTML = `
            <select class="conclusion-type">
                <option value="THREAT"
                    ${conclusion.conclusionType === "THREAT" ? "selected" : ""}>
                    THREAT
                </option>
                <option value="RISK_LEVEL"
                    ${conclusion.conclusionType === "RISK_LEVEL" ? "selected" : ""}>
                    RISK_LEVEL
                </option>
            </select>

            <input type="text" class="conclusion-value"
                   value="${escapeHtml(conclusion.conclusionValue || "")}"
                   placeholder="e.g. POSSIBLE_PHISHING" required>

            <select class="conclusion-risk">
                <option value="">No risk level</option>
                ${["LOW", "MEDIUM", "HIGH", "CRITICAL"].map(level => `
                    <option value="${level}"
                        ${conclusion.riskLevel === level ? "selected" : ""}>
                        ${level}
                    </option>
                `).join("")}
            </select>

            <button type="button" class="remove-rule-row">Remove</button>
        `;

        container.appendChild(row);
    }

    function resetForm() {
        form.reset();

        document.getElementById("ruleId").value = "";
        document.getElementById("conditionsContainer").innerHTML = "";
        document.getElementById("conclusionsContainer").innerHTML = "";

        addCondition();
        addCondition();
        addConclusion({ conclusionType: "THREAT" });
        addConclusion({ conclusionType: "RISK_LEVEL" });

        document.getElementById("ruleFormTitle").textContent =
            "Create Knowledge Base Rule";

        document.getElementById("saveRuleBtn").textContent = "Save Rule";

        Array.from(recommendationSelect.options)
            .forEach(option => option.selected = false);
    }

    function openForm() {
        formContainer.hidden = false;
        formContainer.scrollIntoView({ behavior: "smooth" });
    }

    function closeForm() {
        formContainer.hidden = true;
        resetForm();
    }

    function editRule(id) {
        const rule = rules.find(item => item.id === id);
        if (!rule) return;

        resetForm();

        document.getElementById("ruleId").value = rule.id;
        document.getElementById("ruleCategory").value = rule.categoryId;
        document.getElementById("ruleCode").value = rule.ruleCode;
        document.getElementById("ruleName").value = rule.name;
        document.getElementById("ruleDescription").value = rule.description || "";
        document.getElementById("rulePriority").value = rule.priority;

        document.getElementById("conditionsContainer").innerHTML = "";
        rule.conditions.forEach(addCondition);

        document.getElementById("conclusionsContainer").innerHTML = "";
        rule.conclusions.forEach(addConclusion);

        Array.from(recommendationSelect.options).forEach(option => {
            option.selected = rule.recommendations.some(
                recommendation => recommendation.id === Number(option.value)
            );
        });

        document.getElementById("ruleFormTitle").textContent =
            "Edit Knowledge Base Rule";

        document.getElementById("saveRuleBtn").textContent = "Update Rule";

        openForm();
    }

    function collectFormData() {
        const conditions = [...document.querySelectorAll(".rule-condition-row")]
            .map(row => ({
                conditionGroup: Number(row.querySelector(".condition-group").value),
                factKey: row.querySelector(".condition-fact").value.trim(),
                operator: row.querySelector(".condition-operator").value,
                expectedValue: row.querySelector(".condition-value").value
            }));

        const conclusions = [...document.querySelectorAll(".rule-conclusion-row")]
            .map(row => ({
                conclusionType: row.querySelector(".conclusion-type").value,
                conclusionValue: row.querySelector(".conclusion-value").value.trim(),
                riskLevel: row.querySelector(".conclusion-risk").value || null
            }));

        const recommendationIds = Array.from(
            recommendationSelect.selectedOptions
        ).map(option => Number(option.value));

        return {
            categoryId: Number(document.getElementById("ruleCategory").value),
            ruleCode: document.getElementById("ruleCode").value.trim(),
            name: document.getElementById("ruleName").value.trim(),
            description: document.getElementById("ruleDescription").value.trim(),
            priority: Number(document.getElementById("rulePriority").value),
            conditions,
            conclusions,
            recommendationIds
        };
    }

    form.addEventListener("submit", async event => {
        event.preventDefault();

        const id = document.getElementById("ruleId").value;
        const data = collectFormData();

        try {
            const url = id ? `${API}/${id}` : API;
            const method = id ? "PUT" : "POST";

            await request(url, {
                method,
                body: JSON.stringify(data)
            });

            showMessage(
                id ? "Rule updated successfully." : "Rule created successfully."
            );

            closeForm();
            await loadRules();

        } catch (error) {
            showMessage(error.message, "error");
        }
    });

    tableBody.addEventListener("click", async event => {
        const editButton = event.target.closest("[data-edit]");
        const toggleButton = event.target.closest("[data-toggle]");

        if (editButton) {
            editRule(Number(editButton.dataset.edit));
        }

        if (toggleButton) {
            const id = Number(toggleButton.dataset.toggle);
            const active = toggleButton.dataset.active === "true";

            try {
                await request(`${API}/${id}/status?active=${active}`, {
                    method: "PATCH"
                });

                showMessage("Rule status updated successfully.");
                await loadRules();

            } catch (error) {
                showMessage(error.message, "error");
            }
        }
    });

    document.getElementById("addRuleBtn").addEventListener("click", () => {
        resetForm();
        openForm();
    });

    document.getElementById("refreshRulesBtn")
        .addEventListener("click", loadRules);

    document.getElementById("ruleSearch")
        .addEventListener("input", renderRules);

    document.getElementById("addConditionBtn")
        .addEventListener("click", () => addCondition());

    document.getElementById("addConclusionBtn")
        .addEventListener("click", () => addConclusion());

    document.getElementById("conditionsContainer")
        .addEventListener("click", removeRow);

    document.getElementById("conclusionsContainer")
        .addEventListener("click", removeRow);

    function removeRow(event) {
        if (event.target.classList.contains("remove-rule-row")) {
            event.target.closest(
                ".rule-condition-row, .rule-conclusion-row"
            ).remove();
        }
    }

    document.getElementById("cancelRuleBtn").addEventListener("click", closeForm);
    document.getElementById("closeRuleFormBtn").addEventListener("click", closeForm);

    async function initialize() {
        try {
            await loadCategories();
            await loadRecommendations();
            resetForm();
            await loadRules();
        } catch (error) {
            showMessage(error.message, "error");
        }
    }

    initialize();
});
