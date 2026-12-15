
document.addEventListener("DOMContentLoaded", () => {

    const usersTableBody = document.getElementById("usersTableBody");
    const userSearch = document.getElementById("userSearch");
    const userCount = document.getElementById("userCount");
    const refreshUsersBtn = document.getElementById("refreshUsersBtn");
    const userManagementMessage =
        document.getElementById("userManagementMessage");

    let currentAdminEmail = "";

    function escapeHtml(value) {
        return String(value ?? "").replace(/[&<>"']/g, character => ({
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#39;"
        })[character]);
    }

    function showMessage(message, type = "info") {
        userManagementMessage.textContent = message;
        userManagementMessage.className =
            `user-management-message ${type}`;
        userManagementMessage.hidden = false;
    }

    function hideMessage() {
        userManagementMessage.hidden = true;
    }

    async function loadAdminEmail() {
        try {
            const response = await fetch("/api/admin/dashboard", {
                credentials: "include"
            });

            if (response.ok) {
                const data = await response.json();
                currentAdminEmail = data.email || "";
            }
        } catch (error) {
            console.error("Could not identify administrator:", error);
        }
    }

    function formatDate(dateValue) {
        if (!dateValue) return "Not available";

        const date = new Date(dateValue);

        if (Number.isNaN(date.getTime())) {
            return "Not available";
        }

        return date.toLocaleDateString();
    }

    function renderUsers(users) {

        userCount.textContent = users.length;

        if (users.length === 0) {
            usersTableBody.innerHTML = `
                <tr>
                    <td colspan="6" class="user-table-empty">
                        No registered users found.
                    </td>
                </tr>
            `;
            return;
        }

        usersTableBody.innerHTML = users.map(user => {

            const fullName =
                `${user.firstName || ""} ${user.lastName || ""}`.trim();

            const roles = Array.isArray(user.roles)
                ? user.roles.join(", ")
                : "USER";

            const active = user.active === true;

            const isCurrentAdmin =
                user.email?.toLowerCase() ===
                currentAdminEmail.toLowerCase();

            return `
                <tr>
                    <td>
                        <div class="user-name-cell">
                            <div class="user-table-avatar">
                                ${escapeHtml(
                                    (user.firstName || "U")
                                        .charAt(0).toUpperCase()
                                )}
                            </div>
                            <strong>${escapeHtml(fullName)}</strong>
                        </div>
                    </td>

                    <td>${escapeHtml(user.email)}</td>

                    <td>
                        <span class="user-role-badge">
                            ${escapeHtml(roles)}
                        </span>
                    </td>

                    <td>
                        <span class="user-status ${
                            active ? "active" : "inactive"
                        }">
                            ${active ? "Active" : "Inactive"}
                        </span>
                    </td>

                    <td>${escapeHtml(formatDate(user.createdAt))}</td>

                    <td>
                        ${
                            isCurrentAdmin && active
                                ? `<span class="current-admin-label">
                                       Your account
                                   </span>`
                                : `<button
                                    type="button"
                                    class="user-status-btn ${
                                        active ? "deactivate" : "activate"
                                    }"
                                    data-user-id="${user.id}"
                                    data-active="${!active}"
                                    data-user-name="${escapeHtml(fullName)}"
                                    >
                                    ${active ? "Deactivate" : "Activate"}
                                   </button>`
                        }
                    </td>
                </tr>
            `;
        }).join("");
    }

    async function loadUsers(search = "") {

        usersTableBody.innerHTML = `
            <tr>
                <td colspan="6" class="user-table-empty">
                    Loading registered users...
                </td>
            </tr>
        `;

        try {
            const query = new URLSearchParams();

            if (search.trim()) {
                query.set("search", search.trim());
            }

            const url = "/api/admin/users" +
                (query.toString() ? `?${query.toString()}` : "");

            const response = await fetch(url, {
                method: "GET",
                credentials: "include"
            });

            if (response.status === 401 || response.status === 403) {
                showMessage(
                    "Administrator authorization is required.",
                    "error"
                );
                usersTableBody.innerHTML = "";
                return;
            }

            if (!response.ok) {
                throw new Error("Unable to retrieve registered users.");
            }

            const users = await response.json();

            hideMessage();
            renderUsers(users);

        } catch (error) {
            console.error(error);

            usersTableBody.innerHTML = `
                <tr>
                    <td colspan="6" class="user-table-empty">
                        Could not load users. Please try again.
                    </td>
                </tr>
            `;

            showMessage(error.message, "error");
        }
    }

    async function updateUserStatus(userId, active, userName) {

        const action = active ? "activate" : "deactivate";

        const confirmed = confirm(
            `Are you sure you want to ${action} ${userName}'s account?`
        );

        if (!confirmed) return;

        try {
            const response = await fetch(
                `/api/admin/users/${userId}/status?active=${active}`,
                {
                    method: "PATCH",
                    credentials: "include"
                }
            );

            const data = await response.json();

            if (!response.ok) {
                throw new Error(
                    data.message || data.detail ||
                    `Could not ${action} this account.`
                );
            }

            showMessage(data.message, "success");

            await loadUsers(userSearch.value);

        } catch (error) {
            console.error(error);
            showMessage(error.message, "error");
        }
    }

    usersTableBody.addEventListener("click", event => {

        const button = event.target.closest(".user-status-btn");

        if (!button) return;

        const userId = button.dataset.userId;
        const active = button.dataset.active === "true";
        const userName = button.dataset.userName;

        updateUserStatus(userId, active, userName);
    });

    userSearch.addEventListener("input", () => {
        loadUsers(userSearch.value);
    });

    refreshUsersBtn.addEventListener("click", () => {
        loadUsers(userSearch.value);
    });

    async function initializeUserManagement() {
        await loadAdminEmail();
        await loadUsers();
    }

    initializeUserManagement();
});
