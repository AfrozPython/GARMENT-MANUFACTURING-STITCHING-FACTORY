/* STITCH NEXUS ERP — Complete Frontend Controller (27 Modules, 18 KPIs, 20 Charts) */
const NAV_ITEMS = [
    { group: 'Overview', id: 'dashboard', label: '1. Dashboard', sub: '18 Live KPIs & 20 Interactive Charts' },
    { group: 'Workforce & HR', id: 'employees', label: '2. Employee Management', sub: '100-Employee Master, Skills & Photo Upload' },
    { group: 'Workforce & HR', id: 'attendance', label: '3. Attendance Management', sub: 'Daily Dashboard, Manual Entry & Overtime' },
    { group: 'Workforce & HR', id: 'shifts', label: '4. Shift Management', sub: 'Shift Schedules & Department Allocation' },
    { group: 'Production', id: 'orders', label: '5. Production Orders', sub: 'Size-Wise Matrix & Auto-Batch Generation' },
    { group: 'Production', id: 'planning', label: '6. Production Planning', sub: '19-Stage Visual Workflow & Bottleneck Tracker' },
    { group: 'Production', id: 'cutting', label: '7. Cutting Management', sub: 'Layer Cutting, Waste & Cutter QC' },
    { group: 'Production', id: 'stitching', label: '8. Stitching Management', sub: 'Employee-Wise Output & Quality Score' },
    { group: 'Production', id: 'excess-stitching', label: '9. Excess Stitching Monitoring', sub: 'Standard vs Actual Stitch Variance & Specs' },
    { group: 'Materials & Cost', id: 'fabric', label: '10. Fabric Inventory', sub: '13 Categories, Roll Stock & Wastage %' },
    { group: 'Materials & Cost', id: 'bom', label: '11. BOM & Costing', sub: 'Bill of Materials & Cost per Garment' },
    { group: 'Quality & Machines', id: 'quality', label: '12. Quality Control', sub: '7 Stages, FPY %, Defect Pareto & Photo Upload' },
    { group: 'Quality & Machines', id: 'rework', label: '13. Defect & Rework', sub: 'Root-Cause Attribution & Corrective Action' },
    { group: 'Quality & Machines', id: 'machines', label: '14. Machine Management', sub: 'Utilization %, Downtime & Maintenance' },
    { group: 'Finishing & Dispatch', id: 'finishing', label: '15. Finishing Management', sub: 'Trimming, Ironing, Labelling & Final Check' },
    { group: 'Finishing & Dispatch', id: 'packing', label: '16. Packing Management', sub: 'Cartons, Barcodes & Packaging Specs' },
    { group: 'Finishing & Dispatch', id: 'dispatch', label: '17. Dispatch Management', sub: 'On-Time Delivery & Shipping Docs' },
    { group: 'Payroll & Commercial', id: 'payroll', label: '18. Salary & Payroll', sub: '8-Method Calculator, Quality Incentives & Slips' },
    { group: 'Payroll & Commercial', id: 'customers', label: '19. Customers', sub: 'Domestic & European Buyers' },
    { group: 'Payroll & Commercial', id: 'suppliers', label: '20. Suppliers', sub: 'Textile Mills & Delivery Performance' },
    { group: 'Payroll & Commercial', id: 'exports', label: '21. Export Management', sub: 'EU Markets, EN-71 Checklists & Docs' },
    { group: 'Payroll & Commercial', id: 'finance', label: '22. Finance & Expenses', sub: 'P&L, Rework/Wastage Cost & Profitability' },
    { group: 'Intelligence & System', id: 'reports', label: '23. Reports & Analytics', sub: '21 Filterable Reports (Excel / CSV / PDF)' },
    { group: 'Intelligence & System', id: 'ai', label: '24. AI Insights', sub: '10 AI-Ready Modules (A-J) & ML Data Export' },
    { group: 'Intelligence & System', id: 'excel', label: '25. Excel Data Management', sub: 'All 40 Workbooks, CSV/JSON & Full ZIP' },
    { group: 'Intelligence & System', id: 'backup', label: '26. Backup & Recovery', sub: 'Daily Auto Backups & One-Click Restore' },
    { group: 'Intelligence & System', id: 'settings', label: '27. Settings', sub: 'Factory Targets, Payroll Policy & Audit Logs' }
];

let activeTab = 'dashboard';
let authToken = localStorage.getItem('sn_token') || '';
let currentUser = JSON.parse(localStorage.getItem('sn_user') || 'null') || {
    role: 'Super Administrator', displayName: 'Rajesh Verma (Super Admin)', username: 'admin'
};
const chartInstances = [];

async function api(url, opts = {}) {
    const headers = Object.assign({ 'Content-Type': 'application/json' }, opts.headers || {});
    if (authToken) headers['X-Auth-Token'] = authToken;
    const res = await fetch(url, Object.assign({}, opts, { headers }));
    if (!res.ok) {
        const err = await res.text();
        throw new Error(err || ('HTTP ' + res.status));
    }
    const ct = res.headers.get('content-type') || '';
    return ct.includes('application/json') ? res.json() : res.text();
}

function toggleSidebar() {
    document.getElementById('sidebar').classList.toggle('collapsed');
}

function filterNav(q) {
    renderSidebar(q.trim().toLowerCase());
}

function renderSidebar(filter = '') {
    const nav = document.getElementById('sidebarNav');
    let html = '', lastGroup = '';
    NAV_ITEMS.forEach(item => {
        if (filter && !item.label.toLowerCase().includes(filter) && !item.sub.toLowerCase().includes(filter)) return;
        if (item.group !== lastGroup) {
            html += `<div class="nav-group-label">${item.group}</div>`;
            lastGroup = item.group;
        }
        html += `<button class="nav-item-btn ${item.id === activeTab ? 'active' : ''}" onclick="navigate('${item.id}')">${item.label}</button>`;
    });
    nav.innerHTML = html;
}

function navigate(id) {
    activeTab = id;
    const meta = NAV_ITEMS.find(n => n.id === id) || NAV_ITEMS[0];
    document.getElementById('pageTitle').textContent = meta.label.replace(/^\d+\.\s*/, '');
    document.getElementById('pageSubtitle').textContent = meta.sub;
    renderSidebar(document.getElementById('navSearch').value.trim().toLowerCase());
    loadModule(id);
}

function destroyCharts() {
    while (chartInstances.length) {
        try { chartInstances.pop().destroy(); } catch (_) {}
    }
}

function makeChart(canvasId, type, labels, values, labelText, color = '#0f1e36', extraDataset = null) {
    const el = document.getElementById(canvasId);
    if (!el) return;
    const datasets = [{
        label: labelText,
        data: values,
        backgroundColor: type === 'line' ? 'rgba(234, 88, 12, 0.14)' : color,
        borderColor: type === 'line' ? '#ea580c' : color,
        borderWidth: 2,
        tension: 0.3,
        fill: type === 'line'
    }];
    if (extraDataset) datasets.push(extraDataset);
    chartInstances.push(new Chart(el, {
        type,
        data: { labels, datasets },
        options: {
            responsive: true, maintainAspectRatio: false,
            plugins: { legend: { display: !!extraDataset || type === 'doughnut' || type === 'pie' } }
        }
    }));
}

function badge(val) {
    const s = String(val || '');
    const l = s.toLowerCase();
    if (l.includes('alert') || l.includes('high') || l.includes('reject') || l.includes('absent') || l.includes('delay') || l.includes('critical') || l.includes('bottleneck'))
        return `<span class="status-pill pill-red">${esc(s)}</span>`;
    if (l.includes('hold') || l.includes('pending') || l.includes('rework') || l.includes('medium') || l.includes('half') || l.includes('leave'))
        return `<span class="status-pill pill-amber">${esc(s)}</span>`;
    if (l.includes('approved') || l.includes('present') || l.includes('active') || l.includes('normal') || l.includes('completed') || l.includes('passed') || l.includes('running') || l.includes('verified'))
        return `<span class="status-pill pill-green">${esc(s)}</span>`;
    return `<span class="status-pill pill-navy">${esc(s)}</span>`;
}

function esc(s) {
    return String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

function openModal(title, bodyHtml) {
    document.getElementById('erpModalTitle').textContent = title;
    document.getElementById('erpModalBody').innerHTML = bodyHtml;
    document.getElementById('erpModalBackdrop').style.display = 'flex';
}
function closeModal() {
    document.getElementById('erpModalBackdrop').style.display = 'none';
}

async function quickBackup() {
    try {
        const res = await api('/api/backups/create', { method: 'POST' });
        alert('Backup created: ' + res.fileName);
        if (activeTab === 'backup') loadModule('backup');
    } catch (e) { alert('Backup error: ' + e.message); }
}

async function loadModule(id) {
    destroyCharts();
    const mc = document.getElementById('mainContent');
    mc.innerHTML = `<div class="erp-card">Loading ${esc(id)}...</div>`;
    try {
        switch (id) {
            case 'dashboard': await renderDashboard(mc); break;
            case 'employees': await renderWorkbookModule(mc, 'Employees', 'Employee Master (100 Employees)', { photoUpload: true }); break;
            case 'attendance': await renderAttendance(mc); break;
            case 'shifts': await renderWorkbookModule(mc, 'Employee_Shift_Records', 'Shift Management'); break;
            case 'orders': await renderOrders(mc); break;
            case 'planning': await renderPlanning(mc); break;
            case 'cutting': await renderWorkbookModule(mc, 'Cutting_Records', 'Cutting Management'); break;
            case 'stitching': await renderStitching(mc); break;
            case 'excess-stitching': await renderExcessStitching(mc); break;
            case 'fabric': await renderFabric(mc); break;
            case 'bom': await renderBom(mc); break;
            case 'quality': await renderQuality(mc); break;
            case 'rework': await renderWorkbookModule(mc, 'Rework_Records', 'Defect & Rework Management'); break;
            case 'machines': await renderMachines(mc); break;
            case 'finishing': await renderWorkbookModule(mc, 'Finishing_Records', 'Finishing Management'); break;
            case 'packing': await renderWorkbookModule(mc, 'Packing_Records', 'Packing Management'); break;
            case 'dispatch': await renderWorkbookModule(mc, 'Dispatch_Records', 'Dispatch Management'); break;
            case 'payroll': await renderPayroll(mc); break;
            case 'customers': await renderWorkbookModule(mc, 'Customers', 'Customer Master (Domestic & Export)'); break;
            case 'suppliers': await renderWorkbookModule(mc, 'Suppliers', 'Supplier Master'); break;
            case 'exports': await renderExports(mc); break;
            case 'finance': await renderFinance(mc); break;
            case 'reports': await renderReports(mc); break;
            case 'ai': await renderAiInsights(mc); break;
            case 'excel': await renderExcelManager(mc); break;
            case 'backup': await renderBackups(mc); break;
            case 'settings': await renderSettings(mc); break;
        }
    } catch (e) {
        mc.innerHTML = `<div class="erp-card" style="border-left:4px solid var(--red-fail);"><strong>Error:</strong> ${esc(e.message)}</div>`;
    }
}

/* 1. DASHBOARD (18 KPIs + 20 Charts) */
async function renderDashboard(mc) {
    const data = await api('/api/dashboard');
    const k = data.kpis, c = data.charts;
    mc.innerHTML = `
        <div class="kpi-grid">
            <div class="kpi-card"><div class="kpi-label">Total Employees</div><div class="kpi-value">${k.totalEmployees}</div><div class="kpi-sub">100-staff DEMO factory</div></div>
            <div class="kpi-card ok"><div class="kpi-label">Present Employees</div><div class="kpi-value">${k.presentEmployees}</div><div class="kpi-sub">On shift today</div></div>
            <div class="kpi-card danger"><div class="kpi-label">Absent Employees</div><div class="kpi-value">${k.absentEmployees}</div><div class="kpi-sub">Unplanned / Leave</div></div>
            <div class="kpi-card"><div class="kpi-label">Total Active Orders</div><div class="kpi-value">${k.totalActiveOrders}</div><div class="kpi-sub">In production pipeline</div></div>
            <div class="kpi-card ok"><div class="kpi-label">Today's Production</div><div class="kpi-value">${k.todaysProduction}</div><div class="kpi-sub">Garments stitched</div></div>
            <div class="kpi-card"><div class="kpi-label">Monthly Production</div><div class="kpi-value">${k.monthlyProduction}</div><div class="kpi-sub">Units completed</div></div>
            <div class="kpi-card ok"><div class="kpi-label">Accepted Garments</div><div class="kpi-value">${k.acceptedGarments}</div><div class="kpi-sub">First-pass accepted</div></div>
            <div class="kpi-card danger"><div class="kpi-label">Rejected Garments</div><div class="kpi-value">${k.rejectedGarments}</div><div class="kpi-sub">Scrap / Rejected</div></div>
            <div class="kpi-card warn"><div class="kpi-label">Rework Quantity</div><div class="kpi-value">${k.reworkQuantity}</div><div class="kpi-sub">Traceable rework</div></div>
            <div class="kpi-card ok"><div class="kpi-label">Production Efficiency</div><div class="kpi-value">${k.productionEfficiencyPct}%</div><div class="kpi-sub">Std Min / Actual Min</div></div>
            <div class="kpi-card warn"><div class="kpi-label">Quality Score (FPY)</div><div class="kpi-value">${k.qualityScorePct}%</div><div class="kpi-sub">First Pass Yield</div></div>
            <div class="kpi-card"><div class="kpi-label">Fabric Consumption</div><div class="kpi-value">${k.fabricConsumptionMeters} m</div><div class="kpi-sub">Consumed meters</div></div>
            <div class="kpi-card danger"><div class="kpi-label">Fabric Wastage</div><div class="kpi-value">${k.fabricWastageMeters} m</div><div class="kpi-sub">Cutting &amp; roll waste</div></div>
            <div class="kpi-card warn"><div class="kpi-label">Machine Downtime</div><div class="kpi-value">${k.machineDowntimeHours} h</div><div class="kpi-sub">Util: ${k.avgMachineUtilizationPct}%</div></div>
            <div class="kpi-card"><div class="kpi-label">Pending Orders</div><div class="kpi-value">${k.pendingOrders}</div><div class="kpi-sub">Awaiting completion</div></div>
            <div class="kpi-card danger"><div class="kpi-label">Delayed Orders</div><div class="kpi-value">${k.delayedOrders}</div><div class="kpi-sub">Deadline at risk</div></div>
            <div class="kpi-card"><div class="kpi-label">Monthly Payroll</div><div class="kpi-value">&#8377;${Number(k.monthlyPayrollInr).toLocaleString()}</div><div class="kpi-sub">Calculated net pay</div></div>
            <div class="kpi-card"><div class="kpi-label">Production Cost</div><div class="kpi-value">&#8377;${Number(k.productionCostInr).toLocaleString()}</div><div class="kpi-sub">Tracked mfg cost</div></div>
        </div>
        <div class="charts-grid" id="chartsGrid"></div>`;

    const specs = [
        ['c1', '1. Daily Production Trend', 'line', c.dailyProductionTrend, '#ea580c'],
        ['c2', '2. Monthly Production Trend (Orders)', 'bar', c.monthlyProductionTrend, '#0f1e36'],
        ['c3', '3. Employee-wise Productivity', 'bar', c.employeeProductivity, '#16a34a'],
        ['c4', '4. Department-wise Headcount / Output', 'bar', c.departmentProduction, '#1d4ed8'],
        ['c5', '5. Product-wise Production', 'bar', c.productProduction, '#0f1e36'],
        ['c6', '6. Employee-wise Defect Rate (%)', 'bar', c.employeeDefectRate, '#dc2626'],
        ['c7', '7. Stitching Defect Analysis', 'bar', c.stitchingDefectAnalysis, '#ea580c'],
        ['c8', '8. Excess Stitching Variance (%)', 'bar', c.excessStitchingIncidents, '#dc2626'],
        ['c9', '9. Fabric Wastage Trend (%)', 'bar', c.fabricWastageTrend, '#d97706'],
        ['c10', '10. Rework Trend (Units)', 'bar', c.reworkTrend, '#f59e0b'],
        ['c11', '11. Machine Utilization (%)', 'bar', c.machineUtilization, '#16a34a'],
        ['c12', '12. Machine Downtime (Hours)', 'bar', c.machineDowntime, '#dc2626'],
        ['c13', '13. Production Target vs Actual', 'bar', { labels: c.targetVsActual.labels, values: c.targetVsActual.actual }, '#16a34a', { label: 'Target', data: c.targetVsActual.target, backgroundColor: '#94a3b8' }],
        ['c14', '14. Order Completion Performance (%)', 'bar', c.orderCompletion, '#0f1e36'],
        ['c15', '15. Attendance Trends', 'doughnut', c.attendanceTrends, ['#16a34a', '#dc2626', '#f59e0b', '#1d4ed8']],
        ['c16', '16. Overtime Analysis (Hours by Dept)', 'bar', c.overtimeAnalysis, '#ea580c'],
        ['c17', '17. Salary Distribution by Dept (INR)', 'bar', c.salaryDistribution, '#0f1e36'],
        ['c18', '18. Product-wise Manufacturing Cost/Unit (INR)', 'bar', c.productMfgCost, '#1d4ed8'],
        ['c19', '19. Quality Pareto Analysis', 'bar', c.qualityPareto, '#dc2626'],
        ['c20', '20. Customer-wise Order Volume', 'bar', c.customerOrderAnalysis, '#16a34a']
    ];
    const grid = document.getElementById('chartsGrid');
    grid.innerHTML = specs.map(s => `<div class="erp-card"><div class="erp-card-header"><h4 class="erp-card-title">${s[1]}</h4></div><div class="chart-box"><canvas id="${s[0]}"></canvas></div></div>`).join('');
    specs.forEach(s => makeChart(s[0], s[2], s[3].labels, s[3].values, s[1], s[4], s[5] || null));
}

/* GENERIC WORKBOOK TABLE + SEARCH + ADD/EDIT MODAL */
async function renderWorkbookModule(mc, workbookKey, title, opts = {}) {
    const [workbooks, rows] = await Promise.all([api('/api/excel/workbooks'), api(`/api/data/${workbookKey}`)]);
    const spec = workbooks.find(w => w.key === workbookKey);
    const cols = spec.columns;
    const displayCols = cols.slice(0, Math.min(11, cols.length));

    mc.innerHTML = `
        <div class="erp-card">
            <div class="erp-card-header">
                <h3 class="erp-card-title">${esc(title)} (${rows.length} records in ${esc(spec.fileName)})</h3>
                <div class="toolbar" style="margin:0;">
                    <input class="erp-input" id="wbSearch" placeholder="Search records..." oninput="filterTableRows('wbTable', this.value)">
                    <button class="btn-erp btn-erp-amber" onclick="openAddRecordModal('${workbookKey}')">+ Add Record</button>
                    <a class="btn-erp btn-erp-outline" href="/api/excel/download/${workbookKey}">Download .xlsx</a>
                    <a class="btn-erp btn-erp-outline" href="/api/excel/export/csv/${workbookKey}">CSV</a>
                </div>
            </div>
            ${opts.photoUpload ? `<div class="toolbar"><label style="font-size:12px;font-weight:600;">Upload Photo/Doc to Local Storage:</label><input type="file" id="empPhotoFile" onchange="uploadLocalFile('uploads', this)"></div>` : ''}
            <div class="table-wrap">
                <table class="erp-table" id="wbTable">
                    <thead><tr>${displayCols.map(c => `<th>${esc(c.replace(/_/g, ' '))}</th>`).join('')}<th>Actions</th></tr></thead>
                    <tbody>
                        ${rows.map(r => `<tr>${displayCols.map(c => `<td>${c.includes('Status') || c.includes('Flag') || c.includes('Source') ? badge(r[c]) : esc(r[c])}</td>`).join('')}
                        <td><button class="btn-erp btn-erp-outline" onclick='editRecordModal("${workbookKey}", ${JSON.stringify(r).replace(/'/g, "&#39;")})'>Edit</button></td></tr>`).join('')}
                    </tbody>
                </table>
            </div>
        </div>`;
}

function filterTableRows(tableId, query) {
    const q = query.toLowerCase();
    document.querySelectorAll(`#${tableId} tbody tr`).forEach(tr => {
        tr.style.display = tr.textContent.toLowerCase().includes(q) ? '' : 'none';
    });
}

async function openAddRecordModal(workbookKey) {
    const workbooks = await api('/api/excel/workbooks');
    const spec = workbooks.find(w => w.key === workbookKey);
    editRecordModal(workbookKey, {}, spec.columns);
}

async function editRecordModal(workbookKey, record, colsOverride = null) {
    const workbooks = await api('/api/excel/workbooks');
    const spec = workbooks.find(w => w.key === workbookKey);
    const cols = (colsOverride || spec.columns).filter(c => c !== 'Created_At' && c !== 'Updated_At');
    openModal(`Save Record — ${spec.fileName}`, `
        <form id="dynForm" onsubmit="submitDynamicForm(event, '${workbookKey}')">
            <div class="form-grid">
                ${cols.map(c => `<div class="form-field"><label>${esc(c.replace(/_/g, ' '))}</label><input name="${esc(c)}" value="${esc(record[c] || '')}" placeholder="${c === spec.idColumn ? 'Auto-generated if blank' : ''}"></div>`).join('')}
            </div>
            <div style="margin-top:16px; display:flex; gap:10px; justify-content:flex-end;">
                <button type="button" class="btn-erp btn-erp-outline" onclick="closeModal()">Cancel</button>
                <button type="submit" class="btn-erp btn-erp-navy">Save to Excel</button>
            </div>
        </form>`);
}

async function submitDynamicForm(e, workbookKey) {
    e.preventDefault();
    const fd = new FormData(e.target);
    const payload = {};
    fd.forEach((v, k) => payload[k] = v);
    await api(`/api/data/${workbookKey}`, { method: 'POST', body: JSON.stringify(payload) });
    closeModal();
    loadModule(activeTab);
}

async function uploadLocalFile(category, input) {
    if (!input.files || !input.files[0]) return;
    const fd = new FormData();
    fd.append('file', input.files[0]);
    const res = await fetch(`/api/uploads/${category}`, { method: 'POST', body: fd });
    const data = await res.json();
    alert('Saved locally in STITCH_NEXUS_DATA/' + data.relativePath);
}

/* 3. ATTENDANCE MANAGEMENT */
async function renderAttendance(mc) {
    const rows = await api('/api/data/Employee_Attendance');
    const present = rows.filter(r => r.Attendance_Status === 'Present').length;
    const absent = rows.filter(r => r.Attendance_Status === 'Absent').length;
    const otHrs = rows.reduce((s, r) => s + Number(r.Overtime_Hours || 0), 0);
    const late = rows.filter(r => String(r.Late_Arrival || '').startsWith('Yes')).length;
    mc.innerHTML = `
        <div class="kpi-grid">
            <div class="kpi-card ok"><div class="kpi-label">Present</div><div class="kpi-value">${present}</div></div>
            <div class="kpi-card danger"><div class="kpi-label">Absent</div><div class="kpi-value">${absent}</div></div>
            <div class="kpi-card warn"><div class="kpi-label">Late Arrivals</div><div class="kpi-value">${late}</div></div>
            <div class="kpi-card"><div class="kpi-label">Total Overtime</div><div class="kpi-value">${otHrs.toFixed(1)} hrs</div></div>
        </div>
        <div id="attInner"></div>`;
    await renderWorkbookModule(document.getElementById('attInner'), 'Employee_Attendance', 'Daily & Monthly Attendance Register');
}

/* 5. PRODUCTION ORDERS (with Size-Wise Auto-Batching) */
async function renderOrders(mc) {
    const rows = await api('/api/data/Production_Orders');
    mc.innerHTML = `
        <div class="erp-card">
            <div class="erp-card-header">
                <h3 class="erp-card-title">Create Production Order (Auto-Generates Size Batches &amp; 19 Stages)</h3>
            </div>
            <form onsubmit="createNewOrder(event)" class="form-grid">
                <div class="form-field"><label>Customer Name</label><input name="Customer_Name" required value="Vanguard Menswear India Pvt Ltd"></div>
                <div class="form-field"><label>Customer Order #</label><input name="Customer_Order_Number" required placeholder="PO-REF-901"></div>
                <div class="form-field"><label>Product Category</label><select name="Product_Category"><option>Men's &amp; Women's Garments</option><option>Children's Garments</option><option>Export Textile Products</option></select></div>
                <div class="form-field"><label>Product Name</label><input name="Product_Name" required value="Classic Oxford Formal Shirt"></div>
                <div class="form-field"><label>Product Code</label><input name="Product_Code" required value="PRD-SH01"></div>
                <div class="form-field"><label>Fabric Type</label><input name="Fabric_Type" value="Cotton Oxford"></div>
                <div class="form-field"><label>Fabric Colour</label><input name="Fabric_Colour" value="Sky Blue"></div>
                <div class="form-field"><label>Size Breakdown (S:Qty,M:Qty...)</label><input name="Size_Breakdown" value="S:100,M:200,L:300,XL:250,XXL:150"></div>
                <div class="form-field"><label>Total Order Qty</label><input type="number" name="Total_Order_Qty" required value="1000"></div>
                <div class="form-field"><label>Expected Completion</label><input type="date" name="Expected_Completion_Date" required></div>
                <div class="form-field"><label>Market Type</label><select name="Order_Market_Type"><option>Domestic</option><option>Export</option></select></div>
                <div class="form-field" style="display:flex;align-items:flex-end;"><button type="submit" class="btn-erp btn-erp-amber" style="width:100%;">Create Order &amp; Batches</button></div>
            </form>
        </div>
        <div id="ordersTableWrap"></div>`;
    await renderWorkbookModule(document.getElementById('ordersTableWrap'), 'Production_Orders', 'Active & Historical Production Orders');
}

async function createNewOrder(e) {
    e.preventDefault();
    const payload = {};
    new FormData(e.target).forEach((v, k) => payload[k] = v);
    const saved = await api('/api/ops/orders', { method: 'POST', body: JSON.stringify(payload) });
    alert('Created ' + saved.Production_Order_ID + ' with size batches & 19 workflow stages!');
    loadModule('orders');
}

/* 6. PRODUCTION PLANNING (19-Stage Visual Tracker) */
async function renderPlanning(mc) {
    const [stages, batches] = await Promise.all([api('/api/data/Production_Stages'), api('/api/data/Production_Batches')]);
    mc.innerHTML = `
        <div class="erp-card">
            <div class="erp-card-header"><h3 class="erp-card-title">19-Stage Garment Manufacturing Pipeline (Bottleneck Highlighted)</h3></div>
            <div class="stage-grid">
                ${stages.slice(0, 19).map(s => {
                    const st = s.Stage_Status || '';
                    const cls = st.includes('Bottleneck') ? 'bottleneck' : (st === 'Completed' ? 'done' : 'pending');
                    return `<div class="stage-card ${cls}">
                        <div style="font-size:11px;color:var(--text-muted);font-weight:700;">STAGE ${esc(s.Stage_Sequence)} &bull; ${esc(s.Department)}</div>
                        <div style="font-weight:700;margin:4px 0;">${esc(s.Stage_Name)}</div>
                        <div style="font-size:12px;">Order: ${esc(s.Production_Order_ID)} | Qty: ${esc(s.Completed_Qty)}/${esc(s.Planned_Qty)}</div>
                        <div style="margin-top:6px;">${badge(st)}</div>
                        ${s.Delay_Reason ? `<div style="font-size:11px;color:var(--red-fail);margin-top:4px;">${esc(s.Delay_Reason)}</div>` : ''}
                    </div>`;
                }).join('')}
            </div>
        </div>
        <div id="batchesWrap"></div>`;
    await renderWorkbookModule(document.getElementById('batchesWrap'), 'Production_Batches', 'Production Batches');
}

/* 8. STITCHING MANAGEMENT */
async function renderStitching(mc) {
    const [perf, records] = await Promise.all([api('/api/ops/stitching/employee-performance'), api('/api/data/Stitching_Records')]);
    mc.innerHTML = `
        <div class="erp-card">
            <div class="erp-card-header"><h3 class="erp-card-title">Record Employee Stitching Activity</h3></div>
            <form onsubmit="submitStitching(event)" class="form-grid">
                <div class="form-field"><label>Employee ID</label><input name="Employee_ID" required value="EMP-014"></div>
                <div class="form-field"><label>Employee Name</label><input name="Employee_Name" required value="Arvind Rao [DEMO]"></div>
                <div class="form-field"><label>Order ID</label><input name="Production_Order_ID" required value="PO-2026-001"></div>
                <div class="form-field"><label>Batch ID</label><input name="Batch_ID" required value="BAT-001"></div>
                <div class="form-field"><label>Product Type</label><select name="Product_Type"><option>Formal Shirt</option><option>Trousers &amp; Jeans</option><option>T-Shirt</option><option>Children's Play Tent</option></select></div>
                <div class="form-field"><label>Stitching Operation</label><input name="Stitching_Operation" required value="Collar Attachment"></div>
                <div class="form-field"><label>Machine ID</label><input name="Machine_ID" required value="MC-001"></div>
                <div class="form-field"><label>Completed Qty</label><input type="number" name="Completed_Qty" required value="100"></div>
                <div class="form-field"><label>Accepted Qty</label><input type="number" name="Accepted_Qty" required value="96"></div>
                <div class="form-field"><label>Rejected Qty</label><input type="number" name="Rejected_Qty" required value="1"></div>
                <div class="form-field"><label>Rework Qty</label><input type="number" name="Rework_Qty" required value="3"></div>
                <div class="form-field"><label>Actual Time/Pc (min)</label><input type="number" step="0.1" name="Actual_Time_Per_Piece" required value="2.8"></div>
                <div class="form-field"><label>Actual Stitch Count</label><input type="number" name="Actual_Stitch_Count" value="182"></div>
                <div class="form-field" style="display:flex;align-items:flex-end;"><button type="submit" class="btn-erp btn-erp-amber" style="width:100%;">Save Stitching Record</button></div>
            </form>
        </div>
        <div class="erp-card">
            <div class="erp-card-header"><h3 class="erp-card-title">Employee-Level Stitching Performance &amp; Quality Score</h3></div>
            <div class="table-wrap"><table class="erp-table">
                <thead><tr><th>Employee</th><th>Total Stitched</th><th>Accepted</th><th>Rejected</th><th>Rework</th><th>Excess Stitch Incidents</th><th>Avg Time/Pc</th><th>Quality Score</th><th>Efficiency</th></tr></thead>
                <tbody>${perf.map(p => `<tr><td><strong>${esc(p.employeeId)}</strong> ${esc(p.employeeName)}</td><td>${p.totalStitched}</td><td>${p.accepted}</td><td>${p.rejected}</td><td>${p.rework}</td><td>${p.excessStitchIncidents > 0 ? badge('ALERT (' + p.excessStitchIncidents + ')') : badge('0')}</td><td>${p.avgProductionTimeMins} m</td><td><strong>${p.qualityScorePct}%</strong></td><td>${p.efficiencyPct}%</td></tr>`).join('')}</tbody>
            </table></div>
        </div>
        <div id="stitchTable"></div>`;
    await renderWorkbookModule(document.getElementById('stitchTable'), 'Stitching_Records', 'All Stitching Logs (' + records.length + ')');
}

async function submitStitching(e) {
    e.preventDefault();
    const payload = {};
    new FormData(e.target).forEach((v, k) => payload[k] = v);
    const saved = await api('/api/ops/stitching', { method: 'POST', body: JSON.stringify(payload) });
    alert('Saved ' + saved.Stitching_Record_ID + ' — Excess Stitch Status: ' + saved.Excess_Stitch_Flag);
    loadModule('stitching');
}

/* 9. EXCESS STITCHING MONITORING */
async function renderExcessStitching(mc) {
    const [specs, records] = await Promise.all([api('/api/ops/excess-stitching/specs'), api('/api/data/Stitching_Records')]);
    const flagged = records.filter(r => String(r.Excess_Stitch_Flag || '').includes('EXCESS'));
    mc.innerHTML = `
        <div class="erp-card">
            <div class="erp-card-header"><h3 class="erp-card-title">Excess Stitching Variance Calculator</h3></div>
            <div class="form-grid">
                <div class="form-field"><label>Product Type</label><select id="exProd"><option>Formal Shirt</option><option>Trousers &amp; Jeans</option><option>T-Shirt</option><option>Children's Play Tent</option></select></div>
                <div class="form-field"><label>Operation</label><input id="exOp" value="Collar Attachment"></div>
                <div class="form-field"><label>Measured Actual Stitch Count</label><input type="number" id="exActual" value="225"></div>
                <div class="form-field" style="display:flex;align-items:flex-end;"><button class="btn-erp btn-erp-navy" onclick="runExcessCheck()">Check Against Spec</button></div>
            </div>
            <div id="exResult" style="margin-top:12px;"></div>
        </div>
        <div class="erp-card">
            <div class="erp-card-header"><h3 class="erp-card-title">Flagged Excess Stitching Incidents (${flagged.length})</h3></div>
            <div class="table-wrap"><table class="erp-table">
                <thead><tr><th>ID</th><th>Employee</th><th>Operation</th><th>Std Stitch</th><th>Actual Stitch</th><th>Excess %</th><th>Status</th><th>Remarks</th></tr></thead>
                <tbody>${flagged.map(f => `<tr><td>${esc(f.Stitching_Record_ID)}</td><td>${esc(f.Employee_ID)} ${esc(f.Employee_Name)}</td><td>${esc(f.Stitching_Operation)}</td><td>${esc(f.Standard_Stitch_Count)}</td><td>${esc(f.Actual_Stitch_Count)}</td><td><strong>+${esc(f.Excess_Stitch_Pct)}%</strong></td><td>${badge(f.Excess_Stitch_Flag)}</td><td>${esc(f.Remarks)}</td></tr>`).join('')}</tbody>
            </table></div>
        </div>
        <div class="erp-card">
            <div class="erp-card-header"><h3 class="erp-card-title">Approved Garment Operation Stitch Specifications</h3></div>
            <div class="table-wrap"><table class="erp-table">
                <thead><tr><th>Product</th><th>Operation</th><th>Std Stitches</th><th>Permitted Range</th><th>Stitch Type</th><th>Density</th><th>Std Mins</th><th>Seam Spec</th></tr></thead>
                <tbody>${specs.map(s => `<tr><td>${esc(s.productType)}</td><td>${esc(s.operationName)}</td><td><strong>${s.standardStitchCount}</strong></td><td>${s.minPermittedStitch}-${s.maxPermittedStitch}</td><td>${esc(s.stitchType)}</td><td>${esc(s.stitchDensitySpi)}</td><td>${s.standardMinutes}</td><td>${esc(s.seamSpec)}</td></tr>`).join('')}</tbody>
            </table></div>
        </div>`;
}

async function runExcessCheck() {
    const p = encodeURIComponent(document.getElementById('exProd').value);
    const o = encodeURIComponent(document.getElementById('exOp').value);
    const a = document.getElementById('exActual').value;
    const res = await api(`/api/ops/excess-stitching/check?productType=${p}&operationName=${o}&actualStitchCount=${a}`);
    document.getElementById('exResult').innerHTML = `<div class="erp-card" style="background:#f8fafc;margin:0;">
        <strong>Status:</strong> ${badge(res.status)} | <strong>Standard:</strong> ${res.standardStitchCount || 'N/A'} | <strong>Permitted:</strong> ${res.permittedRange || 'N/A'} | <strong>Excess %:</strong> ${res.excessStitchPct ?? 'N/A'}%<br>
        <small>${esc(res.seamSpec || res.message || '')}</small></div>`;
}

/* 10. FABRIC INVENTORY & WASTAGE */
async function renderFabric(mc) {
    mc.innerHTML = `
        <div class="erp-card">
            <div class="erp-card-header"><h3 class="erp-card-title">Record Batch Fabric Consumption &amp; Wastage %</h3></div>
            <form onsubmit="submitFabricCons(event)" class="form-grid">
                <div class="form-field"><label>Order ID</label><input name="Production_Order_ID" required value="PO-2026-003"></div>
                <div class="form-field"><label>Batch ID</label><input name="Batch_ID" required value="BAT-003"></div>
                <div class="form-field"><label>Fabric ID</label><input name="Fabric_ID" required value="FAB-003"></div>
                <div class="form-field"><label>Fabric Name</label><input name="Fabric_Name" required value="Combed Cotton Jersey 180GSM"></div>
                <div class="form-field"><label>Issued Meters</label><input type="number" step="0.1" name="Issued_Meters" required value="500"></div>
                <div class="form-field"><label>Consumed Meters</label><input type="number" step="0.1" name="Consumed_Meters" required value="435"></div>
                <div class="form-field"><label>Wasted Meters</label><input type="number" step="0.1" name="Wasted_Meters" required value="65"></div>
                <div class="form-field"><label>Garments Produced</label><input type="number" name="Garments_Produced" required value="410"></div>
                <div class="form-field" style="display:flex;align-items:flex-end;"><button type="submit" class="btn-erp btn-erp-amber" style="width:100%;">Calculate &amp; Save</button></div>
            </form>
        </div>
        <div id="fabInvWrap"></div><div id="fabConsWrap"></div>`;
    await renderWorkbookModule(document.getElementById('fabInvWrap'), 'Fabric_Inventory', 'Fabric Stock Ledger');
    await renderWorkbookModule(document.getElementById('fabConsWrap'), 'Fabric_Consumption', 'Batch Fabric Consumption & Wastage Alerts');
}

async function submitFabricCons(e) {
    e.preventDefault();
    const payload = {};
    new FormData(e.target).forEach((v, k) => payload[k] = v);
    const saved = await api('/api/ops/fabric-consumption', { method: 'POST', body: JSON.stringify(payload) });
    alert(`Saved ${saved.Consumption_ID} — Wastage: ${saved.Wastage_Pct}% (${saved.Variance_Flag})`);
    loadModule('fabric');
}

/* 11. BOM & COSTING */
async function renderBom(mc) {
    mc.innerHTML = `<div id="bomWrap"></div><div id="costWrap"></div>`;
    await renderWorkbookModule(document.getElementById('bomWrap'), 'Product_BOM', 'Product Bill of Materials (BOM)');
    await renderWorkbookModule(document.getElementById('costWrap'), 'Production_Costs', 'Manufacturing Cost vs Selling Price');
}

/* 12. QUALITY CONTROL & PARETO */
async function renderQuality(mc) {
    const [qc, defs] = await Promise.all([api('/api/data/Quality_Inspection'), api('/api/data/Defect_Records')]);
    const paretoMap = {};
    defs.forEach(d => { paretoMap[d.Defect_Category] = (paretoMap[d.Defect_Category] || 0) + Number(d.Defect_Count || 0); });
    const sorted = Object.entries(paretoMap).sort((a, b) => b[1] - a[1]);

    mc.innerHTML = `
        <div class="charts-grid">
            <div class="erp-card"><div class="erp-card-header"><h3 class="erp-card-title">Defect Pareto Chart</h3></div><div class="chart-box"><canvas id="qcParetoChart"></canvas></div></div>
            <div class="erp-card">
                <div class="erp-card-header"><h3 class="erp-card-title">Log Quality Inspection</h3></div>
                <form onsubmit="submitQc(event)" class="form-grid">
                    <div class="form-field"><label>Stage</label><select name="Inspection_Stage"><option>Stitching Inspection</option><option>Cutting Inspection</option><option>In-Process Inspection</option><option>Final Garment Inspection</option><option>Pre-Dispatch Inspection</option></select></div>
                    <div class="form-field"><label>Order ID</label><input name="Production_Order_ID" required value="PO-2026-001"></div>
                    <div class="form-field"><label>Batch ID</label><input name="Batch_ID" required value="BAT-001"></div>
                    <div class="form-field"><label>Employee ID</label><input name="Employee_ID" required value="EMP-014"></div>
                    <div class="form-field"><label>Inspected Qty</label><input type="number" name="Inspected_Qty" required value="100"></div>
                    <div class="form-field"><label>Accepted Qty</label><input type="number" name="Accepted_Qty" required value="95"></div>
                    <div class="form-field"><label>Rejected Qty</label><input type="number" name="Rejected_Qty" required value="2"></div>
                    <div class="form-field"><label>Rework Qty</label><input type="number" name="Rework_Qty" required value="3"></div>
                    <div class="form-field"><label>Defect Type</label><input name="Defect_Type" value="Loose Stitching"></div>
                    <div class="form-field"><label>Upload Defect Photo</label><input type="file" onchange="uploadLocalFile('defect', this)"></div>
                    <div class="form-field" style="display:flex;align-items:flex-end;"><button type="submit" class="btn-erp btn-erp-amber" style="width:100%;">Save Inspection</button></div>
                </form>
            </div>
        </div>
        <div id="qcWrap"></div>`;
    makeChart('qcParetoChart', 'bar', sorted.map(x => x[0]), sorted.map(x => x[1]), 'Defect Count', '#dc2626');
    await renderWorkbookModule(document.getElementById('qcWrap'), 'Quality_Inspection', 'Quality Inspection Records (' + qc.length + ')');
}

async function submitQc(e) {
    e.preventDefault();
    const payload = {};
    new FormData(e.target).forEach((v, k) => payload[k] = v);
    const saved = await api('/api/ops/quality-inspection', { method: 'POST', body: JSON.stringify(payload) });
    alert(`Saved ${saved.Inspection_ID} — FPY: ${saved.FPY_Pct}% (${saved.Approval_Status})`);
    loadModule('quality');
}

/* 14. MACHINE MANAGEMENT */
async function renderMachines(mc) {
    mc.innerHTML = `<div id="macWrap"></div><div id="maintWrap"></div><div id="dtWrap"></div>`;
    await renderWorkbookModule(document.getElementById('macWrap'), 'Machine_Records', 'Machine Master & Daily Utilization');
    await renderWorkbookModule(document.getElementById('maintWrap'), 'Machine_Maintenance', 'Maintenance History');
    await renderWorkbookModule(document.getElementById('dtWrap'), 'Production_Downtime', 'Production Downtime Logs');
}

/* 18. SALARY & PAYROLL CALCULATOR */
async function renderPayroll(mc) {
    mc.innerHTML = `
        <div class="erp-card">
            <div class="erp-card-header">
                <h3 class="erp-card-title">Monthly Salary &amp; Quality-Linked Incentive Calculator (8 Methods)</h3>
            </div>
            <form id="payCalcForm" onsubmit="runPayrollCalc(event, false)" class="form-grid">
                <div class="form-field"><label>Employee ID</label><input name="employeeId" value="EMP-014" required></div>
                <div class="form-field"><label>Salary Method</label><select name="salaryMethod"><option>Hybrid</option><option>Fixed Monthly Salary</option><option>Daily Wage</option><option>Hourly Wage</option><option>Piece-Rate Salary</option><option>Production-Based Incentive</option><option>Quality-Based Incentive</option><option>Overtime-Based Payment</option></select></div>
                <div class="form-field"><label>Basic Salary (INR)</label><input type="number" name="basicSalary" value="11000"></div>
                <div class="form-field"><label>Working Days</label><input type="number" name="workingDays" value="26"></div>
                <div class="form-field"><label>Accepted Pieces</label><input type="number" name="acceptedPieces" value="640"></div>
                <div class="form-field"><label>Piece Rate (INR)</label><input type="number" name="pieceRate" value="20"></div>
                <div class="form-field"><label>Overtime Hours</label><input type="number" step="0.5" name="overtimeHours" value="16"></div>
                <div class="form-field"><label>FPY Quality (%)</label><input type="number" step="0.1" name="fpyPct" value="96.0"></div>
                <div class="form-field"><label>Advance / Loan Ded.</label><input type="number" name="advanceDeduction" value="0"></div>
                <div class="form-field" style="display:flex;gap:8px;align-items:flex-end;">
                    <button type="submit" class="btn-erp btn-erp-navy">Calculate</button>
                    <button type="button" class="btn-erp btn-erp-amber" onclick="runPayrollCalc(null, true)">Save to Register</button>
                </div>
            </form>
            <div id="payCalcOutput" style="margin-top:14px;"></div>
        </div>
        <div id="payRegWrap"></div>`;
    await renderWorkbookModule(document.getElementById('payRegWrap'), 'Employee_Salary', 'Monthly Payroll Register (100 Employees)');
}

async function runPayrollCalc(e, save) {
    if (e) e.preventDefault();
    const form = document.getElementById('payCalcForm');
    const payload = {};
    new FormData(form).forEach((v, k) => payload[k] = v);
    const res = await api(`/api/payroll/calculate?save=${save}`, { method: 'POST', body: JSON.stringify(payload) });
    document.getElementById('payCalcOutput').innerHTML = `
        <div class="erp-card" style="background:#f8fafc;margin:0;">
            <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
                <div><strong>Salary Slip Preview: ${esc(res.employeeId)} (${esc(res.employeeName)})</strong> &bull; Method: ${esc(res.salaryMethod)}</div>
                <button class="btn-erp btn-erp-outline" onclick="window.print()">Print Salary Slip</button>
            </div>
            <div class="kpi-grid" style="margin-top:10px;margin-bottom:6px;">
                <div class="kpi-card"><div class="kpi-label">Base + HRA + Allow</div><div class="kpi-value">&#8377;${res.baseEarnings + res.hra + res.allowances}</div></div>
                <div class="kpi-card"><div class="kpi-label">Piece Earnings</div><div class="kpi-value">&#8377;${res.pieceEarnings}</div></div>
                <div class="kpi-card"><div class="kpi-label">Overtime Pay</div><div class="kpi-value">&#8377;${res.overtimePay}</div></div>
                <div class="kpi-card ok"><div class="kpi-label">Quality &amp; Prod Incentives</div><div class="kpi-value">&#8377;${res.attendanceIncentive + res.productionIncentive + res.qualityIncentive}</div><div class="kpi-sub">${res.qualityQualified ? 'FPY Qualified' : 'FPY Below Threshold'}</div></div>
                <div class="kpi-card ok"><div class="kpi-label">Net Payable Salary</div><div class="kpi-value">&#8377;${Number(res.netSalary).toLocaleString()}</div><div class="kpi-sub">Gross: &#8377;${res.grossSalary}</div></div>
            </div>
            <small style="color:var(--text-muted);">${esc(res.policyNote)}</small>
        </div>`;
    if (save) loadModule('payroll');
}

/* 21. EXPORT MANAGEMENT */
async function renderExports(mc) {
    mc.innerHTML = `
        <div class="erp-card" style="border-left:4px solid var(--amber-500);">
            <strong>European Market Compliance Policy:</strong> Children's play tents and export textile products require verified EN-71 / REACH test report references and attachment evidence before compliance can be marked <em>Verified</em>.
            <div style="margin-top:8px;"><label style="font-size:12px;font-weight:600;">Upload Export / Lab Test Document: </label><input type="file" onchange="uploadLocalFile('export', this)"></div>
        </div>
        <div id="expOrdWrap"></div><div id="expDocWrap"></div>`;
    await renderWorkbookModule(document.getElementById('expOrdWrap'), 'Export_Orders', 'European & International Export Orders');
    await renderWorkbookModule(document.getElementById('expDocWrap'), 'Export_Documents', 'Export Shipping & Compliance Documents');
}

/* 22. FINANCE & EXPENSES */
async function renderFinance(mc) {
    const fin = await api('/api/finance/summary');
    mc.innerHTML = `
        <div class="kpi-grid">
            <div class="kpi-card"><div class="kpi-label">Total Expenses</div><div class="kpi-value">&#8377;${Number(fin.totalExpensesInr).toLocaleString()}</div></div>
            <div class="kpi-card"><div class="kpi-label">Monthly Payroll</div><div class="kpi-value">&#8377;${Number(fin.totalMonthlyPayrollInr).toLocaleString()}</div></div>
            <div class="kpi-card danger"><div class="kpi-label">Rework Cost</div><div class="kpi-value">&#8377;${Number(fin.totalReworkCostInr).toLocaleString()}</div></div>
            <div class="kpi-card danger"><div class="kpi-label">Fabric Wastage Loss</div><div class="kpi-value">&#8377;${Number(fin.totalWastageCostInr).toLocaleString()}</div></div>
            <div class="kpi-card"><div class="kpi-label">Avg Cost / Garment</div><div class="kpi-value">&#8377;${fin.avgCostPerGarmentInr}</div></div>
            <div class="kpi-card ok"><div class="kpi-label">Est. Net Profit</div><div class="kpi-value">&#8377;${Number(fin.netProfitEstimateInr).toLocaleString()}</div></div>
        </div>
        <div id="expFinWrap"></div>`;
    await renderWorkbookModule(document.getElementById('expFinWrap'), 'Expenses', 'Factory Expenses Ledger');
}

/* 23. REPORTS & ANALYTICS (21 Reports) */
async function renderReports(mc) {
    const reports = [
        ['Daily Production Report', 'Stitching_Records'], ['Monthly Production Report', 'Production_Orders'],
        ['Employee Performance Report', 'Employee_Production'], ['Employee Quality Report', 'Quality_Inspection'],
        ['Employee Attendance Report', 'Employee_Attendance'], ['Salary Register', 'Employee_Salary'],
        ['Overtime Report', 'Employee_Attendance'], ['Incentive Report', 'Employee_Incentives'],
        ['Stitching Defect Report', 'Defect_Records'], ['Excess Stitching Report', 'Stitching_Records'],
        ['Fabric Consumption Report', 'Fabric_Consumption'], ['Fabric Wastage Report', 'Wastage_Records'],
        ['Production Delay Report', 'Production_Orders'], ['Rework Report', 'Rework_Records'],
        ['Machine Utilization Report', 'Machine_Records'], ['Machine Maintenance Report', 'Machine_Maintenance'],
        ['Department Performance Report', 'Production_Stages'], ['Order Completion Report', 'Production_Orders'],
        ['Export Order Report', 'Export_Orders'], ['Manufacturing Cost Report', 'Production_Costs'],
        ['Profitability Report', 'Production_Costs']
    ];
    mc.innerHTML = `
        <div class="erp-card">
            <div class="erp-card-header">
                <h3 class="erp-card-title">21 Downloadable Industrial &amp; Financial Reports</h3>
                <button class="btn-erp btn-erp-navy" onclick="window.print()">Print / Save Current View as PDF</button>
            </div>
            <div class="table-wrap"><table class="erp-table">
                <thead><tr><th>#</th><th>Report Name</th><th>Source Workbook</th><th>Exports</th></tr></thead>
                <tbody>${reports.map((r, i) => `<tr><td>${i + 1}</td><td><strong>${r[0]}</strong></td><td>${r[1]}.xlsx</td>
                    <td style="display:flex;gap:6px;">
                        <a class="btn-erp btn-erp-outline" href="/api/excel/download/${r[1]}">Excel (.xlsx)</a>
                        <a class="btn-erp btn-erp-outline" href="/api/excel/export/csv/${r[1]}">CSV</a>
                        <a class="btn-erp btn-erp-outline" href="/api/excel/export/json/${r[1]}">JSON</a>
                    </td></tr>`).join('')}
                </tbody>
            </table></div>
        </div>`;
}

/* 24. AI INSIGHTS (10 Modules A-J) */
async function renderAiInsights(mc) {
    const ai = await api('/api/ai/insights');
    mc.innerHTML = `
        <div class="erp-card" style="border-left:4px solid var(--navy-900);">
            <div class="erp-card-header">
                <h3 class="erp-card-title">AI-Ready Manufacturing Intelligence Platform</h3>
                <a class="btn-erp btn-erp-amber" href="/api/excel/export/zip">Export Full ML Training Dataset (ZIP)</a>
            </div>
            <p style="margin:0 0 8px;"><strong>Engine Status:</strong> ${esc(ai.modelStatus)}</p>
            <p style="margin:0 0 8px;"><strong>Supported Python/ML Stack:</strong> ${ai.mlReadiness.supportedStacks.map(s => `<span class="status-pill pill-navy" style="margin-right:4px;">${esc(s)}</span>`).join('')}</p>
            <small style="color:var(--text-muted);">${esc(ai.mlReadiness.visionModuleNote)}</small>
        </div>
        <div class="kpi-grid" style="grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));">
            ${ai.alerts.map(a => `<div class="erp-card" style="margin:0;border-left:4px solid ${a.severity === 'CRITICAL' || a.severity === 'HIGH' ? 'var(--red-fail)' : 'var(--amber-500)'};">
                <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;">
                    <strong style="font-size:12px;color:var(--navy-900);">${esc(a.module)}</strong>
                    ${badge(a.severity)}
                </div>
                <div style="font-weight:700;margin-bottom:4px;">${esc(a.target)}</div>
                <p style="margin:0 0 6px;font-size:13px;">${esc(a.summary)}</p>
                <div style="font-size:11.5px;color:var(--text-muted);">
                    <div><strong>Model:</strong> ${esc(a.modelVersion)} &bull; <strong>Confidence:</strong> ${esc(a.confidence)}</div>
                    <div><strong>Factors:</strong> ${esc(a.supportingFactors)}</div>
                    <div style="color:var(--navy-900);margin-top:4px;"><strong>Action:</strong> ${esc(a.recommendedAction)}</div>
                </div>
            </div>`).join('')}
        </div>`;
}

/* 25. EXCEL DATA MANAGEMENT (All 40 Workbooks) */
async function renderExcelManager(mc) {
    const workbooks = await api('/api/excel/workbooks');
    mc.innerHTML = `
        <div class="erp-card">
            <div class="erp-card-header">
                <h3 class="erp-card-title">Permanent Local Excel Storage — All ${workbooks.length} Workbooks (STITCH_NEXUS_DATA/)</h3>
                <a class="btn-erp btn-erp-amber" href="/api/excel/export/zip">Download Complete STITCH_NEXUS_DATA.zip</a>
            </div>
            <div class="table-wrap"><table class="erp-table">
                <thead><tr><th>#</th><th>Workbook File</th><th>Folder</th><th>Rows</th><th>Primary Key</th><th>Downloads</th></tr></thead>
                <tbody>${workbooks.map((w, i) => `<tr>
                    <td>${i + 1}</td><td><strong>${esc(w.fileName)}</strong></td><td>${esc(w.subDir)}/</td><td>${w.rowCount}</td><td><code>${esc(w.idColumn)}</code></td>
                    <td style="display:flex;gap:6px;">
                        <button class="btn-erp btn-erp-navy" onclick="previewWorkbook('${w.key}')">View</button>
                        <a class="btn-erp btn-erp-outline" href="/api/excel/download/${w.key}">.xlsx</a>
                        <a class="btn-erp btn-erp-outline" href="/api/excel/export/csv/${w.key}">.csv</a>
                        <a class="btn-erp btn-erp-outline" href="/api/excel/export/json/${w.key}">.json</a>
                    </td></tr>`).join('')}
                </tbody>
            </table></div>
        </div>
        <div id="wbPreviewArea"></div>`;
}

async function previewWorkbook(key) {
    const area = document.getElementById('wbPreviewArea');
    await renderWorkbookModule(area, key, 'Workbook Preview: ' + key);
    area.scrollIntoView({ behavior: 'smooth' });
}

/* 26. BACKUP & RECOVERY */
async function renderBackups(mc) {
    const backups = await api('/api/backups');
    mc.innerHTML = `
        <div class="erp-card">
            <div class="erp-card-header">
                <h3 class="erp-card-title">Backup &amp; Recovery (Excel Workbooks + Uploaded Photos)</h3>
                <div style="display:flex;gap:8px;">
                    <button class="btn-erp btn-erp-amber" onclick="quickBackup()">Create Manual Backup Now</button>
                    <a class="btn-erp btn-erp-navy" href="/api/excel/export/zip">Download Full ZIP</a>
                </div>
            </div>
            <div class="table-wrap"><table class="erp-table">
                <thead><tr><th>Backup Archive</th><th>Size (Bytes)</th><th>Modified</th><th>Action</th></tr></thead>
                <tbody>${backups.length ? backups.map(b => `<tr><td><strong>${esc(b.fileName)}</strong></td><td>${Number(b.sizeBytes).toLocaleString()}</td><td>${esc(b.modifiedAt)}</td>
                    <td><button class="btn-erp btn-erp-red" onclick="restoreBackup('${esc(b.fileName)}')">Restore</button></td></tr>`).join('')
                    : '<tr><td colspan="4">No backups created yet. Click "Create Manual Backup Now".</td></tr>'}</tbody>
            </table></div>
        </div>`;
}

async function restoreBackup(fileName) {
    if (!confirm('Restore all Excel workbooks and uploaded photos from ' + fileName + '? A pre-restore snapshot will be saved automatically.')) return;
    const res = await api('/api/backups/restore', { method: 'POST', body: JSON.stringify({ fileName }) });
    alert('Restored ' + res.restoredFiles + ' files from ' + res.restoredFrom);
    loadModule('backup');
}

/* 27. SETTINGS & AUDIT LOGS */
async function renderSettings(mc) {
    const [cfg, logs] = await Promise.all([api('/api/settings'), api('/api/audit-logs')]);
    mc.innerHTML = `
        <div class="erp-card">
            <div class="erp-card-header"><h3 class="erp-card-title">Configurable Factory &amp; Payroll Policy Settings</h3></div>
            <form onsubmit="saveSettings(event)" class="form-grid">
                ${Object.entries(cfg).map(([k, v]) => `<div class="form-field"><label>${esc(k)}</label><input name="${esc(k)}" value="${esc(v)}"></div>`).join('')}
                <div class="form-field" style="display:flex;align-items:flex-end;"><button type="submit" class="btn-erp btn-erp-navy">Save Settings</button></div>
            </form>
        </div>
        <div class="erp-card">
            <div class="erp-card-header"><h3 class="erp-card-title">System Audit Logs (${logs.length})</h3></div>
            <div class="table-wrap"><table class="erp-table">
                <thead><tr><th>ID</th><th>Timestamp</th><th>Role</th><th>User</th><th>Module</th><th>Action</th><th>Target</th><th>Summary</th></tr></thead>
                <tbody>${logs.slice().reverse().slice(0, 40).map(l => `<tr><td>${esc(l.Audit_ID)}</td><td>${esc(l.Timestamp)}</td><td>${esc(l.User_Role)}</td><td>${esc(l.Username)}</td><td>${esc(l.Module)}</td><td>${badge(l.Action)}</td><td>${esc(l.Target_ID)}</td><td>${esc(l.Summary)}</td></tr>`).join('')}</tbody>
            </table></div>
        </div>`;
}

async function saveSettings(e) {
    e.preventDefault();
    const payload = {};
    new FormData(e.target).forEach((v, k) => payload[k] = isNaN(v) || v === '' ? v : Number(v));
    await api('/api/settings', { method: 'POST', body: JSON.stringify(payload) });
    alert('Settings saved.');
}

/* ROLE-BASED LOGIN MODAL */
async function openLoginModal() {
    const roles = await api('/api/auth/roles');
    openModal('Switch User Role / Sign In', `
        <p style="font-size:12.5px;color:var(--text-muted);margin-top:0;">Select a factory role (demo password shown for local testing) or enter credentials:</p>
        <div class="form-grid" style="margin-bottom:14px;">
            ${roles.map(r => `<button class="btn-erp btn-erp-outline" style="justify-content:flex-start;text-align:left;" onclick="quickLogin('${r.username}')">
                <div><strong>${esc(r.role)}</strong><br><small style="color:var(--text-muted);">${esc(r.displayName)}</small></div>
            </button>`).join('')}
        </div>`);
}

async function quickLogin(username) {
    const pwMap = { admin: 'admin123', factory: 'factory123', prod: 'prod123', supervisor: 'sup123', qc: 'qc123', hr: 'hr123', accounts: 'acc123', inventory: 'inv123', employee: 'emp123' };
    const session = await api('/api/auth/login', { method: 'POST', body: JSON.stringify({ username, password: pwMap[username] }) });
    authToken = session.token;
    currentUser = session;
    localStorage.setItem('sn_token', authToken);
    localStorage.setItem('sn_user', JSON.stringify(session));
    document.getElementById('currentUserLabel').textContent = session.role;
    closeModal();
    loadModule(activeTab);
}

window.addEventListener('DOMContentLoaded', () => {
    document.getElementById('currentUserLabel').textContent = currentUser.role || 'Super Administrator';
    renderSidebar();
    navigate('dashboard');
});
