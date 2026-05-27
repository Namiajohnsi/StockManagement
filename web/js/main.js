const API_BASE = 'http://localhost:8080/StockManagement/api';

// Check auth token
function checkAuth(requiredRole = null) {
    const token = localStorage.getItem('token');
    const role = localStorage.getItem('role');

    if (!token) {
        window.location.href = 'login.html';
        return false;
    }

    if (requiredRole && role !== requiredRole) {
        alert('Unauthorized access');
        window.location.href = role === 'admin' ? 'adashboard.html' : 'cdashboard.html';
        return false;
    }

    return { token, role, username: localStorage.getItem('username') };
}

// User details in sidebar
function setupSidebar(user) {
    const userDisplay = document.getElementById('sidebar-username');
    const roleDisplay = document.getElementById('sidebar-role');
    if (userDisplay && user.username) userDisplay.innerText = user.username;
    if (roleDisplay && user.role) roleDisplay.innerText = user.role;
}

// Sidebar toggle
function toggleSidebar() {
    const sidebar = document.getElementById("sidebar");
    const icon = document.getElementById("toggleIcon");
    const mainContent = document.querySelector(".main-content");

    sidebar.classList.toggle("collapsed");

    if (sidebar.classList.contains("collapsed")) {
        mainContent.style.marginLeft = "80px";
        icon.classList.replace("bi-chevron-left", "bi-chevron-right");
    } else {
        mainContent.style.marginLeft = "250px";
        icon.classList.replace("bi-chevron-right", "bi-chevron-left");
    }
}

// Logout
function logout() {
    localStorage.removeItem('token');
    localStorage.removeItem('role');
    localStorage.removeItem('username');
    window.location.href = 'login.html';
}

// API Helper
async function apiCall(endpoint, method = 'GET', body = null) {
    const { token } = checkAuth();
    if (!token) return null;

    const headers = {
        'Authorization': 'Bearer ' + token,
        'Content-Type': 'application/json'
    };

    const options = { method, headers };
    if (body) options.body = JSON.stringify(body);

    try {
        const response = await fetch(`${API_BASE}${endpoint}`, options);
        if (response.status === 401 || response.status === 403) {
            logout();
            return null;
        }

        const contentType = response.headers.get("content-type");
        if (contentType && contentType.indexOf("application/json") !== -1) {
            const data = await response.json();
            return { ok: response.ok, status: response.status, data };
        } else {
            const text = await response.text();
            return { ok: response.ok, status: response.status, data: text };
        }
    } catch (error) {
        console.error('API Error:', error);
        throw error;
    }
}
