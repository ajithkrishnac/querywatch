const $ = (id) => document.getElementById(id);
let performanceChart;

async function getJson(path) {
  const response = await fetch(path);
  if (!response.ok) throw new Error(`Request failed (${response.status})`);
  return response.json();
}
function fmt(value, digits = 0) {
  return Number(value ?? 0).toLocaleString(undefined, { maximumFractionDigits: digits, minimumFractionDigits: digits });
}
function renderOverview(data) {
  $("server-name").textContent = data.server || "SQL Server";
  $("active-sessions").textContent = fmt(data.activeSessions);
  $("slow-queries").textContent = fmt(data.slowQueries);
  $("nav-query-count").textContent = fmt(data.slowQueries);
  $("avg-duration").textContent = fmt(data.avgDurationMs, 1);
  $("db-status").textContent = data.status || "Unknown";
  $("db-name").textContent = data.database || "—";
  $("health-db").textContent = data.database || "—";
  $("mode-label").textContent = data.mode || "—";
  $("uptime").textContent = data.uptime || "Not available";
  $("last-updated").textContent = new Date(data.sampledAt || Date.now()).toLocaleTimeString([], {hour:"2-digit",minute:"2-digit"});
  const cpu = data.cpuPercent, memory = data.memoryPercent;
  $("cpu-value").textContent = cpu == null ? "N/A" : `${cpu}%`;
  $("memory-value").textContent = memory == null ? "N/A" : `${memory}%`;
  $("cpu-bar").style.width = `${Math.min(100, cpu ?? 0)}%`;
  $("memory-bar").style.width = `${Math.min(100, memory ?? 0)}%`;
  $("connection-label").textContent = data.mode === "DEMO" ? "Demo environment" : "SQL Server connected";
  const trend = data.trend || [];
  if (performanceChart) performanceChart.destroy();
  const ctx = $("performance-chart").getContext("2d");
  performanceChart = new Chart(ctx, {
    type: "line",
    data: { labels: trend.map(x => x.time), datasets: [{ data: trend.map(x => x.duration), borderColor:"#6485f1", backgroundColor:"rgba(100,133,241,.10)", fill:true, tension:.38, borderWidth:2, pointRadius:3, pointBackgroundColor:"#fff", pointBorderColor:"#6485f1", pointBorderWidth:2 }] },
    options: { responsive:true, maintainAspectRatio:false, plugins:{legend:{display:false},tooltip:{displayColors:false,callbacks:{label:c=>`${c.parsed.y} ms`}}}, scales:{x:{grid:{display:false},ticks:{color:"#a0a9b8",font:{size:9}}},y:{beginAtZero:false,grid:{color:"#f0f2f7"},ticks:{color:"#a0a9b8",font:{size:9},callback:v=>`${v} ms`}}} }
  });
  if (trend.length) $("chart-current").textContent = `${fmt(trend[trend.length-1].duration)} ms`;
}
let allQueries = [];
function renderQueries(rows) {
  allQueries = rows;
  $("query-count").textContent = `${rows.length} queries monitored`;
  drawQueryTable(rows);
}
function drawQueryTable(rows) {
  const body = $("query-table");
  if (!rows.length) { body.innerHTML = '<tr><td colspan="5" class="loading">No matching queries found.</td></tr>'; return; }
  body.innerHTML = rows.map(q => `<tr>
    <td class="query-cell"><strong title="${escapeHtml(q.query)}">${escapeHtml(q.query)}</strong><small>${escapeHtml(q.procedure || "Ad hoc query")}</small></td>
    <td class="number-cell">${fmt(q.maxDurationMs,1)} ms</td><td>${fmt(q.avgCpuMs,1)} ms</td>
    <td>${fmt(q.executions)}</td><td><span class="severity ${(q.severity||"low").toLowerCase()}">${escapeHtml(q.severity || "Low")}</span></td>
  </tr>`).join("");
}
function renderSessions(rows) {
  $("session-table").innerHTML = rows.length ? rows.map(s => `<tr>
    <td class="number-cell">#${fmt(s.sessionId)}</td><td>${escapeHtml(s.login || "—")}</td>
    <td>${escapeHtml(s.host || "—")}</td><td>${escapeHtml(s.command || "—")}</td>
    <td>${fmt(s.elapsedMs)} ms</td><td><span class="status-pill ${(s.status||"sleeping").toLowerCase()}">${escapeHtml(s.status || "Unknown")}</span></td>
  </tr>`).join("") : '<tr><td colspan="6" class="loading">No active user sessions.</td></tr>';
}
function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
}
async function refresh() {
  $("refresh-btn").textContent = "…";
  try {
    const [overview, queries, sessions] = await Promise.all([
      getJson("/api/overview"), getJson("/api/slow-queries"), getJson("/api/sessions")
    ]);
    renderOverview(overview); renderQueries(queries); renderSessions(sessions);
  } catch (error) {
    showToast(`Could not load monitoring data: ${error.message}`);
  } finally {
    $("refresh-btn").textContent = "↻";
  }
}
let toastTimer;
function showToast(message) {
  const toast = $("toast"); toast.textContent = message; toast.classList.add("show");
  clearTimeout(toastTimer); toastTimer = setTimeout(() => toast.classList.remove("show"), 3500);
}
$("refresh-btn").addEventListener("click", refresh);
$("query-search").addEventListener("input", e => {
  const term = e.target.value.toLowerCase();
  drawQueryTable(allQueries.filter(q => `${q.query} ${q.procedure}`.toLowerCase().includes(term)));
});
refresh();
setInterval(refresh, 30000);
