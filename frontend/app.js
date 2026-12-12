/**
 * Standalone frontend for the VoiceBox FastAPI backend.
 * Configure API base URL here if needed.
 */
const API_BASE_URL = "http://localhost:8000";

const state = {
  schools: [],
  complaints: [],
  auditLogs: [],
  selectedTrackingCode: null,
  session: null, // { role, school, school_display_name }
};

const els = {
  apiStatus: document.getElementById("apiStatus"),
  apiStatusText: document.getElementById("apiStatusText"),
  complaintForm: document.getElementById("complaintForm"),
  schoolSelect: document.getElementById("schoolSelect"),
  categorySelect: document.getElementById("categorySelect"),
  descriptionInput: document.getElementById("descriptionInput"),
  submitBtn: document.getElementById("submitBtn"),
  submitStatus: document.getElementById("submitStatus"),
  submissionResult: document.getElementById("submissionResult"),
  roleSelect: document.getElementById("roleSelect"),
  loginSchoolWrap: document.getElementById("loginSchoolWrap"),
  loginSchoolSelect: document.getElementById("loginSchoolSelect"),
  passwordInput: document.getElementById("passwordInput"),
  loginBtn: document.getElementById("loginBtn"),
  loginStatus: document.getElementById("loginStatus"),
  filterSchoolSelect: document.getElementById("filterSchoolSelect"),
  filterStatusSelect: document.getElementById("filterStatusSelect"),
  refreshBtn: document.getElementById("refreshBtn"),
  refreshLogsBtn: document.getElementById("refreshLogsBtn"),
  complaintsTableBody: document.getElementById("complaintsTableBody"),
  auditTableBody: document.getElementById("auditTableBody"),
  detailPanel: document.getElementById("detailPanel"),
  sessionInfo: document.getElementById("sessionInfo"),
};

function setStatus(el, msg, type = "") {
  el.textContent = msg;
  el.className = `status-text ${type}`.trim();
}

function fmtDate(ms) {
  if (!ms) return "-";
  const d = new Date(ms);
  if (Number.isNaN(d.getTime())) return String(ms);
  return d.toLocaleString();
}

function escapeHtml(str) {
  return String(str ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#039;");
}

async function api(path, options = {}) {
  const res = await fetch(`${API_BASE_URL}${path}`, {
    headers: { "Content-Type": "application/json", ...(options.headers || {}) },
    ...options,
  });
  const text = await res.text();
  let data = null;
  try { data = text ? JSON.parse(text) : null; } catch { data = text; }
  if (!res.ok) {
    const detail = data?.detail || data?.message || `Request failed (${res.status})`;
    throw new Error(typeof detail === "string" ? detail : JSON.stringify(detail));
  }
  return data;
}

function updateApiStatus(ok, message) {
  const dot = els.apiStatus.querySelector(".dot");
  dot.classList.toggle("ok", ok);
  dot.classList.toggle("bad", !ok);
  els.apiStatusText.textContent = message;
}

function schoolDisplay(code) {
  return state.schools.find(s => s.code === code)?.display_name || code || "-";
}

function fillSchoolSelects() {
  const options = state.schools.map(
    s => `<option value="${escapeHtml(s.code)}">${escapeHtml(s.display_name)}</option>`
  ).join("");

  els.schoolSelect.innerHTML = options || `<option value="">No schools loaded</option>`;
  els.loginSchoolSelect.innerHTML = options || `<option value="">No schools loaded</option>`;

  const filterOptions = [`<option value="">All Schools</option>`].concat(
    state.schools.map(s => `<option value="${escapeHtml(s.code)}">${escapeHtml(s.display_name)}</option>`)
  );
  els.filterSchoolSelect.innerHTML = filterOptions.join("");
}

function syncRoleUI() {
  const isDean = els.roleSelect.value === "dean";
  els.loginSchoolWrap.style.display = isDean ? "grid" : "none";
}

function statusPill(status) {
  const cls = status === "PENDING" ? "pending" : status === "UNDER_REVIEW" ? "review" : "resolved";
  const label = status === "UNDER_REVIEW" ? "UNDER REVIEW" : status;
  return `<span class="pill ${cls}">${escapeHtml(label)}</span>`;
}

function renderComplaints() {
  const rows = state.complaints;
  if (!rows.length) {
    els.complaintsTableBody.innerHTML = `<tr><td colspan="6" class="muted">No complaints found for current filter.</td></tr>`;
    return;
  }

  els.complaintsTableBody.innerHTML = rows.map(c => `
    <tr>
      <td><strong>${escapeHtml(c.tracking_code)}</strong></td>
      <td>${escapeHtml(c.school_display_name || schoolDisplay(c.school))}</td>
      <td>${escapeHtml(c.category)}</td>
      <td>${statusPill(c.status)}</td>
      <td>${escapeHtml(fmtDate(c.timestamp))}</td>
      <td>
        <div class="actions">
          <button class="btn small" data-action="view" data-code="${escapeHtml(c.tracking_code)}">View</button>
        </div>
      </td>
    </tr>
  `).join("");
}

function renderDetail() {
  const c = state.complaints.find(x => x.tracking_code === state.selectedTrackingCode);
  if (!c) {
    els.detailPanel.className = "detail-panel muted";
    els.detailPanel.innerHTML = "No complaint selected.";
    return;
  }

  els.detailPanel.className = "detail-panel";
  els.detailPanel.innerHTML = `
    <div class="detail-grid">
      <div>
        <div class="detail-label">Tracking Code</div>
        <div class="detail-value"><strong>${escapeHtml(c.tracking_code)}</strong></div>
      </div>
      <div>
        <div class="detail-label">Status</div>
        <div class="detail-value">${statusPill(c.status)}</div>
      </div>
      <div>
        <div class="detail-label">School</div>
        <div class="detail-value">${escapeHtml(c.school_display_name || schoolDisplay(c.school))}</div>
      </div>
      <div>
        <div class="detail-label">Category</div>
        <div class="detail-value">${escapeHtml(c.category)}</div>
      </div>
      <div>
        <div class="detail-label">Submitted</div>
        <div class="detail-value">${escapeHtml(fmtDate(c.timestamp))}</div>
      </div>
      <div>
        <div class="detail-label">Resolved At</div>
        <div class="detail-value">${escapeHtml(fmtDate(c.resolved_timestamp))}</div>
      </div>
      <div class="full">
        <div class="detail-label">Description</div>
        <div class="detail-value">${escapeHtml(c.description)}</div>
      </div>
    </div>
    <div class="detail-actions">
      <button class="btn small" data-action="status" data-code="${escapeHtml(c.tracking_code)}" data-status="UNDER_REVIEW">Mark Under Review</button>
      <button class="btn small" data-action="status" data-code="${escapeHtml(c.tracking_code)}" data-status="RESOLVED">Mark Resolved</button>
      <button class="btn small danger" data-action="delete" data-code="${escapeHtml(c.tracking_code)}">Delete (Resolved only)</button>
    </div>
  `;
}

function renderAuditLogs() {
  if (!state.auditLogs.length) {
    els.auditTableBody.innerHTML = `<tr><td colspan="3" class="muted">No audit logs yet.</td></tr>`;
    return;
  }
  els.auditTableBody.innerHTML = state.auditLogs.map(log => `
    <tr>
      <td>${escapeHtml(fmtDate(log.timestamp))}</td>
      <td>${escapeHtml(log.event_type)}</td>
      <td>${escapeHtml(log.details)}</td>
    </tr>
  `).join("");
}

async function loadSchools() {
  state.schools = await api("/schools");
  fillSchoolSelects();
  syncRoleUI();
}

async function loadComplaints() {
  const params = new URLSearchParams();
  const school = els.filterSchoolSelect.value;
  const status = els.filterStatusSelect.value;
  if (school) params.set("school", school);
  if (status) params.set("status", status);
  const qs = params.toString() ? `?${params.toString()}` : "";
  state.complaints = await api(`/complaints${qs}`);
  if (state.selectedTrackingCode && !state.complaints.some(c => c.tracking_code === state.selectedTrackingCode)) {
    state.selectedTrackingCode = null;
  }
  renderComplaints();
  renderDetail();
}

async function loadAuditLogs() {
  state.auditLogs = await api("/audit-logs?limit=100");
  renderAuditLogs();
}

async function refreshAll() {
  await Promise.all([loadComplaints(), loadAuditLogs()]);
}

function applySession(session) {
  state.session = session;
  if (!session) {
    els.sessionInfo.textContent = "Not logged in (you can still view data for demo).";
    return;
  }
  if (session.role === "super_admin") {
    els.sessionInfo.textContent = "Logged in as Super Admin (demo session, local UI only).";
  } else {
    els.sessionInfo.textContent = `Logged in as Dean for ${session.school_display_name || session.school} (demo session, local UI only).`;
    // Convenience: auto-filter to dean's school
    els.filterSchoolSelect.value = session.school || "";
  }
}

async function handleSubmit(e) {
  e.preventDefault();
  els.submissionResult.classList.add("hidden");
  setStatus(els.submitStatus, "Submitting...", "");
  els.submitBtn.disabled = true;
  try {
    const payload = {
      school: els.schoolSelect.value,
      category: els.categorySelect.value,
      description: els.descriptionInput.value.trim(),
    };
    const created = await api("/complaints", {
      method: "POST",
      body: JSON.stringify(payload),
    });
    setStatus(els.submitStatus, "Submitted successfully.", "success");
    els.submissionResult.classList.remove("hidden");
    els.submissionResult.innerHTML = `
      <strong>Feedback submitted.</strong><br/>
      Tracking code: <code>${escapeHtml(created.tracking_code)}</code><br/>
      School: ${escapeHtml(created.school_display_name || schoolDisplay(created.school))}
    `;
    els.descriptionInput.value = "";
    await refreshAll();
  } catch (err) {
    setStatus(els.submitStatus, err.message, "error");
  } finally {
    els.submitBtn.disabled = false;
  }
}

async function handleLogin() {
  setStatus(els.loginStatus, "Logging in...", "");
  els.loginBtn.disabled = true;
  try {
    const payload = {
      role: els.roleSelect.value,
      school: els.roleSelect.value === "dean" ? els.loginSchoolSelect.value : null,
      password: els.passwordInput.value,
    };
    const res = await api("/auth/login", {
      method: "POST",
      body: JSON.stringify(payload),
    });
    applySession(res);
    setStatus(els.loginStatus, "Login successful (demo).", "success");
    await loadComplaints(); // apply dean filter convenience if set
  } catch (err) {
    applySession(null);
    setStatus(els.loginStatus, err.message, "error");
  } finally {
    els.loginBtn.disabled = false;
  }
}

async function updateStatus(trackingCode, status) {
  try {
    await api(`/complaints/${encodeURIComponent(trackingCode)}/status`, {
      method: "PATCH",
      body: JSON.stringify({ status }),
    });
    await refreshAll();
    state.selectedTrackingCode = trackingCode;
    renderDetail();
  } catch (err) {
    alert(`Failed to update status: ${err.message}`);
  }
}

async function deleteComplaint(trackingCode) {
  if (!confirm(`Delete resolved complaint ${trackingCode}? This cannot be undone.`)) return;
  try {
    await api(`/complaints/${encodeURIComponent(trackingCode)}`, { method: "DELETE" });
    if (state.selectedTrackingCode === trackingCode) state.selectedTrackingCode = null;
    await refreshAll();
  } catch (err) {
    alert(`Failed to delete complaint: ${err.message}`);
  }
}

function bindEvents() {
  els.complaintForm.addEventListener("submit", handleSubmit);
  els.roleSelect.addEventListener("change", syncRoleUI);
  els.loginBtn.addEventListener("click", handleLogin);
  els.refreshBtn.addEventListener("click", () => refreshAll().catch(err => alert(err.message)));
  els.refreshLogsBtn.addEventListener("click", () => loadAuditLogs().catch(err => alert(err.message)));
  els.filterSchoolSelect.addEventListener("change", () => loadComplaints().catch(err => alert(err.message)));
  els.filterStatusSelect.addEventListener("change", () => loadComplaints().catch(err => alert(err.message)));

  document.body.addEventListener("click", (e) => {
    const btn = e.target.closest("button[data-action]");
    if (!btn) return;
    const action = btn.dataset.action;
    const code = btn.dataset.code;
    if (action === "view") {
      state.selectedTrackingCode = code;
      renderDetail();
      els.detailPanel.scrollIntoView({ behavior: "smooth", block: "nearest" });
    } else if (action === "status") {
      updateStatus(code, btn.dataset.status);
    } else if (action === "delete") {
      deleteComplaint(code);
    }
  });
}

async function init() {
  bindEvents();
  syncRoleUI();
  try {
    await loadSchools();
    await refreshAll();
    updateApiStatus(true, `API connected (${API_BASE_URL})`);
  } catch (err) {
    updateApiStatus(false, "API not reachable");
    setStatus(els.submitStatus, `Cannot reach API at ${API_BASE_URL}. Start the FastAPI backend first.`, "error");
    console.error(err);
  }
}

init();
