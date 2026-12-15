
document.addEventListener("DOMContentLoaded", () => {

    const categoryTableBody = document.getElementById("categoriesTableBody");
    const categoryCount = document.getElementById("categoryCount");
    const categorySearch = document.getElementById("categorySearch");

    const addCategoryBtn = document.getElementById("addCategoryBtn");
    const refreshCategoriesBtn = document.getElementById("refreshCategoriesBtn");

    const categoryFormContainer = document.getElementById("categoryFormContainer");
    const categoryForm = document.getElementById("categoryForm");
    const categoryFormTitle = document.getElementById("categoryFormTitle");

    const categoryId = document.getElementById("categoryId");
    const categoryCode = document.getElementById("categoryCode");
    const categoryName = document.getElementById("categoryName");
    const categoryDescription = document.getElementById("categoryDescription");

    const cancelCategoryBtn = document.getElementById("cancelCategoryBtn");
    const categoryManagementMessage = document.getElementById("categoryManagementMessage");

    let categories = [];
    let searchTimer;

    function escapeHtml(value) {
        return String(value ?? "").replace(/[&<>"']/g, character => ({
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#39;"
        })[character]);
    }

    function showMessage(message, type = "success") {
        categoryManagementMessage.textContent = message;
        categoryManagementMessage.className = `category-message ${type}`;
        categoryManagementMessage.hidden = false;
    }

    function hideMessage() {
        categoryManagementMessage.hidden = true;
        categoryManagementMessage.textContent = "";
    }

    function formatDate(dateValue) {
        if (!dateValue) return "—";

        const date = new Date(dateValue);

        if (Number.isNaN(date.getTime())) return "—";

        return date.toLocaleDateString();
    }

    async function apiRequest(url, options = {}) {
        const response = await fetch(url, {
            credentials: "include",
            ...options,
            headers: {
                ...(options.headers || {})
            }
        });

        const responseText = await response.text();

        let data = null;

        if (responseText) {
            try {
                data = JSON.parse(responseText);
            } catch {
                data = { message: responseText };
            }
        }

        if (response.status === 401 || response.status === 403) {
            window.location.href = "/login.html";
            throw new Error("Your administrator session has expired.");
        }

        if (!response.ok) {
            throw new Error(
                data?.detail ||
                data?.message ||
                `Request failed with status ${response.status}`
            );
        }

        return data;
    }

    async function loadCategories() {
        categoryTableBody.innerHTML = `
            <tr>
                <td colspan="6" class="category-table-empty">
                    Loading threat categories...
                </td>
            </tr>
        `;

        try {
            categories = await apiRequest("/api/admin/categories");

            if (!Array.isArray(categories)) {
                categories = [];
            }

            renderCategories();

        } catch (error) {
            categoryTableBody.innerHTML = `
                <tr>
                    <td colspan="6" class="category-table-empty">
                        Unable to load categories.
                    </td>
                </tr>
            `;

            showMessage(error.message, "error");
        }
    }

    function renderCategories() {

        const searchTerm = categorySearch.value.trim().toLowerCase();

        const filteredCategories = categories.filter(category =>
            category.code.toLowerCase().includes(searchTerm) ||
            category.name.toLowerCase().includes(searchTerm) ||
            (category.description || "").toLowerCase().includes(searchTerm)
        );

        categoryCount.textContent = filteredCategories.length;

        if (filteredCategories.length === 0) {
            categoryTableBody.innerHTML = `
                <tr>
                    <td colspan="6" class="category-table-empty">
                        No matching threat categories found.
                    </td>
                </tr>
            `;
            return;
        }

        categoryTableBody.innerHTML = filteredCategories.map(category => {

            const active = category.active === true;

            return `
                <tr>
                    <td>
                        <span class="category-code">
                            ${escapeHtml(category.code)}
                        </span>
                    </td>

                    <td>
                        <strong class="category-name">
                            ${escapeHtml(category.name)}
                        </strong>
                    </td>

                    <td class="category-description">
                        ${escapeHtml(category.description || "No description provided")}
                    </td>

                    <td>
                        <span class="category-status ${active ? "active" : "inactive"}">
                            ${active ? "Active" : "Inactive"}
                        </span>
                    </td>

                    <td>${escapeHtml(formatDate(category.createdAt))}</td>

                    <td>
                        <div class="category-action-buttons">

                            <button
                                type="button"
                                class="category-edit-btn"
                                data-action="edit"
                                data-id="${category.id}">
                                Edit
                            </button>

                            <button
                                type="button"
                                class="category-status-btn ${active ? "deactivate" : "activate"}"
                                data-action="status"
                                data-id="${category.id}"
                                data-active="${!active}">
                                ${active ? "Deactivate" : "Activate"}
                            </button>

                        </div>
                    </td>
                </tr>
            `;
        }).join("");
    }

    function openAddForm() {

        categoryForm.reset();
        categoryId.value = "";

        categoryFormTitle.textContent = "Add New Category";

        categoryCode.disabled = false;

        document.getElementById("saveCategoryBtn").textContent = "Save Category";

        categoryFormContainer.hidden = false;

        hideMessage();

        categoryFormContainer.scrollIntoView({
            behavior: "smooth",
            block: "center"
        });
    }

    function openEditForm(category) {

        categoryForm.reset();

        categoryId.value = category.id;
        categoryCode.value = category.code;
        categoryName.value = category.name;
        categoryDescription.value = category.description || "";

        categoryFormTitle.textContent = "Edit Threat Category";

        categoryCode.disabled = false;

        document.getElementById("saveCategoryBtn").textContent = "Update Category";

        categoryFormContainer.hidden = false;

        hideMessage();

        categoryFormContainer.scrollIntoView({
            behavior: "smooth",
            block: "center"
        });
    }

    function closeForm() {

        categoryForm.reset();

        categoryId.value = "";

        categoryFormContainer.hidden = true;
    }

    async function saveCategory(event) {

        event.preventDefault();

        hideMessage();

        const id = categoryId.value;

        const payload = {
            code: categoryCode.value.trim().toUpperCase(),
            name: categoryName.value.trim(),
            description: categoryDescription.value.trim()
        };

        if (!payload.code || !payload.name) {
            showMessage("Category code and name are required.", "error");
            return;
        }

        const saveButton = document.getElementById("saveCategoryBtn");

        saveButton.disabled = true;
        saveButton.textContent = id ? "Updating..." : "Saving...";

        try {

            const url = id
                ? `/api/admin/categories/${id}`
                : "/api/admin/categories";

            const method = id ? "PUT" : "POST";

            const result = await apiRequest(url, {
                method,
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify(payload)
            });

            closeForm();

            await loadCategories();

            showMessage(
                id
                    ? "Threat category updated successfully."
                    : "Threat category created successfully."
            );

        } catch (error) {

            showMessage(error.message, "error");

        } finally {

            saveButton.disabled = false;

            saveButton.textContent = categoryId.value
                ? "Update Category"
                : "Save Category";
        }
    }

    async function updateCategoryStatus(id, active) {

        const category = categories.find(item => item.id === id);

        if (!category) return;

        const action = active ? "activate" : "deactivate";

        const confirmed = window.confirm(
            `Are you sure you want to ${action} "${category.name}"?`
        );

        if (!confirmed) return;

        try {

            await apiRequest(
                `/api/admin/categories/${id}/status?active=${active}`,
                { method: "PATCH" }
            );

            await loadCategories();

            showMessage(
                `Category "${category.name}" ${active ? "activated" : "deactivated"} successfully.`
            );

        } catch (error) {

            showMessage(error.message, "error");
        }
    }

    categoryTableBody.addEventListener("click", event => {

        const button = event.target.closest("button[data-action]");

        if (!button) return;

        const id = Number(button.dataset.id);

        const action = button.dataset.action;

        if (action === "edit") {

            const category = categories.find(item => item.id === id);

            if (category) openEditForm(category);

        } else if (action === "status") {

            const active = button.dataset.active === "true";

            updateCategoryStatus(id, active);
        }
    });

    addCategoryBtn.addEventListener("click", openAddForm);

    refreshCategoriesBtn.addEventListener("click", () => {
        hideMessage();
        loadCategories();
    });

    cancelCategoryBtn.addEventListener("click", closeForm);

    categoryForm.addEventListener("submit", saveCategory);

    categorySearch.addEventListener("input", () => {

        clearTimeout(searchTimer);

        searchTimer = setTimeout(renderCategories, 200);
    });

    loadCategories();

});
