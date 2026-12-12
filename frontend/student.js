/**
 * Student page script - submits complaints/feedback only.
 */
const API_BASE_URL = "http://localhost:8000";

const els = {
  complaintForm: document.getElementById("complaintForm"),
  schoolSelect: document.getElementById("schoolSelect"),
  categorySelect: document.getElementById("categorySelect"),
  descriptionInput: document.getElementById("descriptionInput"),
  submitBtn: document.getElementById("submitBtn"),
  submitStatus: document.getElementById("submitStatus"),
  submissionResult: document.getElementById("submissionResult"),
};

function setStatus(message, type = "") {
  els.submitStatus.textContent = message;
  els.submitStatus.className = `status-text ${type}`.trim();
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

async function loadSchools() {
  try {
    const schools = await api("/schools");
    els.schoolSelect.innerHTML = schools.map(
      (s) => `<option value="${escapeHtml(s.code)}">${escapeHtml(s.display_name)}</option>`
    ).join("");
  } catch (err) {
    els.schoolSelect.innerHTML = `<option value="">Unable to load schools</option>`;
    setStatus(`Could not connect to API at ${API_BASE_URL}. Start the backend first.`, "error");
    console.error(err);
  }
}

async function handleSubmit(e) {
  e.preventDefault();
  els.submissionResult.classList.add("hidden");
  setStatus("Submitting...", "");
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

    setStatus("Submitted successfully.", "success");
    els.submissionResult.classList.remove("hidden");
    els.submissionResult.innerHTML = `
      <strong>Feedback submitted.</strong><br/>
      Tracking code: <code>${escapeHtml(created.tracking_code)}</code><br/>
      School: ${escapeHtml(created.school_display_name || created.school)}
    `;
    els.complaintForm.reset();
    await loadSchools(); // restore school options after reset
  } catch (err) {
    setStatus(err.message, "error");
  } finally {
    els.submitBtn.disabled = false;
  }
}

document.addEventListener("DOMContentLoaded", () => {
  els.complaintForm.addEventListener("submit", handleSubmit);
  loadSchools();
});
