// Front end for the Insurance Claims Management System.
// Plain JavaScript: calls the Spring Boot REST API with fetch() and renders tables.

const API = "/api";
const inr = new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 0 });
const money = v => (v === null || v === undefined) ? "—" : inr.format(Number(v));
const esc = s => String(s ?? "").replace(/[&<>"']/g, c =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
const badge = s => `<span class="badge ${esc(s)}">${esc(String(s).replace("_", " "))}</span>`;

// ---------- HTTP helper: throws the server's error message on failure ----------
async function api(path, options = {}) {
    const res = await fetch(API + path, {
        headers: { "Content-Type": "application/json" },
        ...options,
        body: options.body ? JSON.stringify(options.body) : undefined
    });
    const data = res.status === 204 ? null : await res.json().catch(() => null);
    if (!res.ok) {
        const fields = data && data.fieldErrors ? Object.values(data.fieldErrors).join("; ") : "";
        throw new Error((data && data.message ? data.message : res.statusText) + (fields ? ": " + fields : ""));
    }
    return data;
}

function toast(message, isError = false) {
    const el = document.getElementById("toast");
    el.textContent = message;
    el.className = "toast" + (isError ? " error" : "");
    el.hidden = false;
    clearTimeout(toast.timer);
    toast.timer = setTimeout(() => (el.hidden = true), 4000);
}

function formJson(form) {
    const out = {};
    new FormData(form).forEach((v, k) => { if (v !== "") out[k] = v; });
    return out;
}

function table(rows, columns) {
    if (!rows.length) return "<p>No data yet.</p>";
    const head = columns.map(c => `<th class="${c.num ? "num" : ""}">${c.label}</th>`).join("");
    const body = rows.map(r => "<tr>" + columns.map(c =>
        `<td class="${c.num ? "num" : ""}">${c.fmt ? c.fmt(r[c.key]) : esc(r[c.key])}</td>`).join("") + "</tr>").join("");
    return `<table><thead><tr>${head}</tr></thead><tbody>${body}</tbody></table>`;
}

// ---------- Tabs ----------
document.querySelectorAll(".tab").forEach(btn => btn.addEventListener("click", () => {
    document.querySelectorAll(".tab").forEach(b => b.classList.toggle("active", b === btn));
    document.querySelectorAll(".view").forEach(v => (v.hidden = v.id !== btn.dataset.view));
    loaders[btn.dataset.view]();
}));

// ---------- Dashboard ----------
async function loadDashboard() {
    const [s, byStatus] = await Promise.all([api("/reports/summary"), api("/reports/claims-by-status")]);
    document.getElementById("summaryCards").innerHTML = [
        ["Total claims", s.total_claims],
        ["Pending decisions", s.pending_claims],
        ["Amount claimed", money(s.total_claimed)],
        ["Amount approved", money(s.total_approved)],
        ["Approval rate", (s.approval_rate_pct ?? 0) + "%"]
    ].map(([l, v]) => `<div class="card"><div class="label">${l}</div><div class="value">${esc(v)}</div></div>`).join("");

    const max = Math.max(1, ...byStatus.map(r => Number(r.claim_count)));
    document.getElementById("statusBars").innerHTML = byStatus.map(r => `
        <div class="bar-row">
            <div>${badge(r.status)}</div>
            <div class="bar-track"><div class="bar-fill" style="width:${100 * r.claim_count / max}%"></div></div>
            <div class="num">${r.claim_count}</div>
        </div>`).join("");
}

// ---------- Claims ----------
function claimActions(c) {
    const b = (action, label, cls = "") => `<button class="small ${cls}" data-id="${c.id}" data-action="${action}">${label}</button>`;
    switch (c.status) {
        case "SUBMITTED": return b("review", "Review", "secondary") + b("reject", "Reject", "danger");
        case "UNDER_REVIEW": return b("approve", "Approve") + b("reject", "Reject", "danger");
        case "APPROVED": return b("settle", "Settle");
        default: return "";
    }
}

async function loadClaims() {
    const status = document.getElementById("statusFilter").value;
    const [claims, policies] = await Promise.all([
        api("/claims" + (status ? "?status=" + status : "")),
        api("/policies")
    ]);
    document.getElementById("claimRows").innerHTML = claims.map(c => `
        <tr>
            <td>${esc(c.claimNumber)}</td><td>${esc(c.policyNumber)}</td><td>${esc(c.customerName)}</td>
            <td>${esc(c.incidentDate)}</td><td class="num">${money(c.claimAmount)}</td>
            <td class="num">${money(c.approvedAmount)}</td><td>${badge(c.status)}</td><td>${claimActions(c)}</td>
        </tr>`).join("") || `<tr><td colspan="8">No claims.</td></tr>`;

    document.getElementById("claimPolicy").innerHTML = policies
        .filter(p => p.status === "ACTIVE")
        .map(p => `<option value="${p.id}">${esc(p.policyNumber)} · ${esc(p.customerName)} · ${p.policyType}</option>`).join("");
}

document.getElementById("statusFilter").addEventListener("change", loadClaims);

document.getElementById("claimRows").addEventListener("click", async e => {
    const btn = e.target.closest("button[data-action]");
    if (!btn) return;
    const { id, action } = btn.dataset;
    let body;
    if (action === "approve") {
        const amount = prompt("Approved amount (₹):");
        if (!amount) return;
        body = { approvedAmount: amount, remarks: prompt("Remarks (optional):") || null };
    } else if (action === "reject") {
        const reason = prompt("Reason for rejection:");
        if (!reason) return;
        body = { remarks: reason };
    }
    try {
        const c = await api(`/claims/${id}/${action}`, { method: "PATCH", body });
        toast(`${c.claimNumber} is now ${c.status.replace("_", " ")}`);
        loadClaims();
    } catch (err) {
        toast(err.message, true);
    }
});

document.getElementById("claimForm").addEventListener("submit", async e => {
    e.preventDefault();
    try {
        const c = await api("/claims", { method: "POST", body: formJson(e.target) });
        toast(`Claim ${c.claimNumber} submitted`);
        e.target.reset();
        loadClaims();
    } catch (err) {
        toast(err.message, true);
    }
});

// ---------- Policies ----------
async function loadPolicies() {
    const [policies, customers] = await Promise.all([api("/policies"), api("/customers")]);
    document.getElementById("policyRows").innerHTML = policies.map(p => `
        <tr>
            <td>${esc(p.policyNumber)}</td><td>${esc(p.customerName)}</td><td>${p.policyType}</td>
            <td class="num">${money(p.sumInsured)}</td><td class="num">${money(p.annualPremium)}</td>
            <td>${p.startDate} → ${p.endDate}</td><td>${badge(p.status)}</td>
            <td>${p.status === "ACTIVE" ? `<button class="small danger" data-cancel="${p.id}">Cancel</button>` : ""}</td>
        </tr>`).join("");
    document.getElementById("policyCustomer").innerHTML = customers
        .map(c => `<option value="${c.id}">${esc(c.fullName)} (${esc(c.city)})</option>`).join("");
}

document.getElementById("policyRows").addEventListener("click", async e => {
    const id = e.target.dataset.cancel;
    if (!id || !confirm("Cancel this policy?")) return;
    try {
        const p = await api(`/policies/${id}/cancel`, { method: "PATCH" });
        toast(`${p.policyNumber} cancelled`);
        loadPolicies();
    } catch (err) {
        toast(err.message, true);
    }
});

document.getElementById("policyForm").addEventListener("submit", async e => {
    e.preventDefault();
    try {
        const p = await api("/policies", { method: "POST", body: formJson(e.target) });
        toast(`Policy ${p.policyNumber} created`);
        e.target.reset();
        loadPolicies();
    } catch (err) {
        toast(err.message, true);
    }
});

// ---------- Customers ----------
async function loadCustomers() {
    const q = document.getElementById("customerSearch").value.trim();
    const customers = await api("/customers" + (q ? "?name=" + encodeURIComponent(q) : ""));
    document.getElementById("customerRows").innerHTML = customers.map(c => `
        <tr><td>${c.id}</td><td>${esc(c.fullName)}</td><td>${esc(c.email)}</td>
            <td>${esc(c.phone)}</td><td>${esc(c.city)}</td></tr>`).join("");
}

document.getElementById("customerSearch").addEventListener("input", () => {
    clearTimeout(loadCustomers.timer);
    loadCustomers.timer = setTimeout(loadCustomers, 250);
});

document.getElementById("customerForm").addEventListener("submit", async e => {
    e.preventDefault();
    try {
        const c = await api("/customers", { method: "POST", body: formJson(e.target) });
        toast(`Customer ${c.fullName} added`);
        e.target.reset();
        loadCustomers();
    } catch (err) {
        toast(err.message, true);
    }
});

// ---------- Reports ----------
async function loadReports() {
    const [loss, top, trend, cover] = await Promise.all([
        api("/reports/loss-ratio"), api("/reports/top-claimants"),
        api("/reports/monthly-trend"), api("/reports/cover-utilisation")
    ]);
    document.getElementById("reportLoss").innerHTML = table(loss, [
        { key: "policy_type", label: "Type" },
        { key: "policy_count", label: "Policies", num: true },
        { key: "premium_collected", label: "Premium", num: true, fmt: money },
        { key: "paid_claim_count", label: "Paid claims", num: true },
        { key: "claims_paid", label: "Paid out", num: true, fmt: money },
        { key: "loss_ratio_pct", label: "Loss ratio %", num: true }
    ]);
    document.getElementById("reportTop").innerHTML = table(top, [
        { key: "claimant_rank", label: "Rank", num: true },
        { key: "customer_name", label: "Customer" },
        { key: "city", label: "City" },
        { key: "claim_count", label: "Claims", num: true },
        { key: "total_claimed", label: "Claimed", num: true, fmt: money }
    ]);
    document.getElementById("reportTrend").innerHTML = table(trend, [
        { key: "incident_year", label: "Year" },
        { key: "incident_month", label: "Month" },
        { key: "claim_count", label: "Claims", num: true },
        { key: "total_claimed", label: "Claimed", num: true, fmt: money }
    ]);
    document.getElementById("reportCover").innerHTML = table(cover, [
        { key: "policy_number", label: "Policy" },
        { key: "customer_name", label: "Customer" },
        { key: "policy_type", label: "Type" },
        { key: "sum_insured", label: "Sum insured", num: true, fmt: money },
        { key: "used_cover", label: "Used", num: true, fmt: money },
        { key: "remaining_cover", label: "Remaining", num: true, fmt: money },
        { key: "utilisation_pct", label: "Used %", num: true }
    ]);
}

const loaders = {
    dashboard: loadDashboard,
    claims: loadClaims,
    policies: loadPolicies,
    customers: loadCustomers,
    reports: loadReports
};

loadDashboard().catch(err => toast(err.message, true));
