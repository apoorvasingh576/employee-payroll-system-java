const state = {
  meta: null,
  employees: [],
  activeDept: 'ALL',
  searchQuery: '',
  editingId: null,
  activePayslipId: null,
  pendingDeleteId: null,
};

const el = (id) => document.getElementById(id);

function formatCurrency(amount) {
  const symbol = state.meta?.currencySymbol || 'INR';
  return `${symbol} ${Number(amount || 0).toLocaleString('en-IN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;
}

function showToast(message, isError = false) {
  const toast = el('toast');
  toast.textContent = message;
  toast.className = isError ? 'toast error' : 'toast';
  clearTimeout(showToast._timer);
  showToast._timer = setTimeout(() => toast.classList.add('hidden'), 3200);
}

async function api(url, options = {}) {
  const res = await fetch(url, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  });
  const data = await res.json();
  if (!res.ok) {
    throw new Error(data.error || 'Request failed');
  }
  return data;
}

// ---- Initialization ----

async function init() {
  state.meta = await api('/api/meta');

  populateDropdowns();
  bindEvents();
  await refreshEmployees();
}

function populateDropdowns() {
  const deptFilters = el('deptFilters');
  const empDept = el('empDept');
  const payrollDept = el('payrollDeptSelect');

  state.meta.departments.forEach((d) => {
    const pill = document.createElement('button');
    pill.type = 'button';
    pill.className = 'pill';
    pill.dataset.dept = d.code;
    pill.textContent = d.code;
    deptFilters.appendChild(pill);

    empDept.add(new Option(`${d.code} — ${d.displayName}`, d.code));
    payrollDept.add(new Option(`${d.code} — ${d.displayName}`, d.code));
  });

  const empDesig = el('empDesig');
  state.meta.designations.forEach((d) => {
    empDesig.add(new Option(d.title, d.code));
  });

  const empType = el('empType');
  state.meta.employeeTypes.forEach((t) => {
    empType.add(new Option(t.label, t.code));
  });
}

function bindEvents() {
  document.querySelectorAll('.seg-btn').forEach((btn) => {
    btn.addEventListener('click', () => switchView(btn.dataset.view));
  });

  el('deptFilters').addEventListener('click', (e) => {
    const pill = e.target.closest('.pill');
    if (!pill) return;
    document.querySelectorAll('#deptFilters .pill').forEach((p) => p.classList.remove('active'));
    pill.classList.add('active');
    state.activeDept = pill.dataset.dept;
    refreshEmployees();
  });

  el('searchInput').addEventListener('input', (e) => {
    state.searchQuery = e.target.value;
    refreshEmployees();
  });

  el('btnLoadDemo').addEventListener('click', handleLoadDemo);
  el('btnEmptyDemo').addEventListener('click', handleLoadDemo);
  el('btnClearFilters').addEventListener('click', () => {
    state.activeDept = 'ALL';
    state.searchQuery = '';
    el('searchInput').value = '';
    document.querySelectorAll('#deptFilters .pill').forEach((p) => {
      p.classList.toggle('active', p.dataset.dept === 'ALL');
    });
    refreshEmployees();
  });
  el('btnAddEmployee').addEventListener('click', () => openEmployeeModal());
  el('btnEmptyAdd').addEventListener('click', () => openEmployeeModal());

  el('btnCloseEmployeeModal').addEventListener('click', closeEmployeeModal);
  el('btnCancelEmployeeModal').addEventListener('click', closeEmployeeModal);
  el('empType').addEventListener('change', () => renderCategoryFields(el('empType').value));
  el('employeeForm').addEventListener('submit', handleEmployeeSubmit);

  el('btnClosePayslipModal').addEventListener('click', closePayslipModal);
  el('btnPrintPayslip').addEventListener('click', () => window.print());
  el('btnSavePayslipFile').addEventListener('click', handleSavePayslipFile);

  el('btnCloseDeleteModal').addEventListener('click', closeDeleteModal);
  el('btnCancelDeleteModal').addEventListener('click', closeDeleteModal);
  el('btnConfirmDelete').addEventListener('click', confirmDeleteEmployee);

  el('btnRunDeptPayroll').addEventListener('click', handleRunDeptPayroll);
}

function switchView(viewName) {
  document.querySelectorAll('.seg-btn').forEach((b) => {
    b.classList.toggle('active', b.dataset.view === viewName);
  });
  document.querySelectorAll('.view').forEach((v) => {
    v.classList.toggle('active', v.id === `view-${viewName}`);
  });
}

// ---- Employee Directory ----

async function refreshEmployees() {
  const params = new URLSearchParams();
  if (state.activeDept !== 'ALL') params.set('department', state.activeDept);
  if (state.searchQuery.trim()) params.set('q', state.searchQuery.trim());

  const query = params.toString() ? `?${params.toString()}` : '';
  const data = await api(`/api/employees${query}`);
  state.employees = data.employees;

  el('statTotalEmployees').textContent = data.count;
  el('statTotalGross').textContent = formatCurrency(data.filteredGrossPayroll);
  el('statTotalNet').textContent = formatCurrency(data.filteredNetPayroll);

  const emptyState = el('emptyState');
  const tableWrap = el('tableWrap');
  const tbody = el('employeeTableBody');

  if (data.employees.length === 0) {
    const isFiltered = data.totalCount > 0;
    el('emptyTitle').textContent = isFiltered
      ? 'No matching employees found'
      : 'No employee records yet';
    el('emptyDesc').textContent = isFiltered
      ? 'Try a different search term or reset the department filter.'
      : 'Add an employee manually or load the 6 sample records across all categories.';
    el('emptyActionsDefault').classList.toggle('hidden', isFiltered);
    el('emptyActionsFiltered').classList.toggle('hidden', !isFiltered);
    emptyState.classList.remove('hidden');
    tableWrap.classList.add('hidden');
    tbody.innerHTML = '';
    return;
  }

  emptyState.classList.add('hidden');
  tableWrap.classList.remove('hidden');

  tbody.innerHTML = data.employees
    .map(
      (emp) => `
      <tr>
        <td class="mono">#${emp.employeeId}</td>
        <td>
          <span class="emp-name">${escapeHtml(emp.name)}</span>
          <span class="emp-desig">${escapeHtml(emp.designationTitle)}</span>
        </td>
        <td><span class="badge badge-dept">${emp.department}</span></td>
        <td><span class="badge badge-${emp.employeeType}">${escapeHtml(emp.employeeTypeLabel)}</span></td>
        <td class="mono">${emp.joiningDate}</td>
        <td class="num">${formatCurrency(emp.grossSalary)}</td>
        <td class="num"><strong>${formatCurrency(emp.netSalary)}</strong></td>
        <td class="actions-col">
          <div class="row-actions">
            <button class="btn btn-soft btn-sm" type="button" onclick="viewPayslip(${emp.employeeId})">Payslip</button>
            <button class="btn btn-ghost btn-sm" type="button" onclick="editEmployee(${emp.employeeId})">Edit</button>
            <button class="btn btn-danger-ghost btn-sm" type="button" onclick="deleteEmployee(${emp.employeeId})">Delete</button>
          </div>
        </td>
      </tr>
    `
    )
    .join('');
}

async function handleLoadDemo() {
  try {
    const res = await api('/api/employees/demo', { method: 'POST' });
    await refreshEmployees();
    showToast(`Loaded ${res.added} sample employee(s). Total: ${res.totalCount}`);
  } catch (err) {
    showToast(err.message, true);
  }
}

// ---- Add / Edit Modal ----

function openEmployeeModal(emp = null) {
  state.editingId = emp ? emp.employeeId : null;
  el('modalTitle').textContent = emp ? `Edit Employee #${emp.employeeId}` : 'Add Employee';
  el('formError').classList.add('hidden');

  el('empId').value = emp ? emp.employeeId : '';
  el('empId').disabled = Boolean(emp);
  el('empName').value = emp ? emp.name : '';
  el('empDept').value = emp ? emp.department : state.meta.departments[0].code;
  el('empDesig').value = emp ? emp.designation : state.meta.designations[0].code;
  el('empJoinDate').value = emp ? emp.joiningDate : new Date().toISOString().slice(0, 10);
  el('empType').value = emp ? emp.employeeType : 'FULL_TIME';
  el('empType').disabled = Boolean(emp);

  renderCategoryFields(el('empType').value, emp);
  el('employeeModal').classList.remove('hidden');
}

function closeEmployeeModal() {
  el('employeeModal').classList.add('hidden');
  state.editingId = null;
}

function renderCategoryFields(type, emp = null) {
  const container = el('categoryFields');
  if (type === 'FULL_TIME') {
    container.innerHTML = `
      <div class="field field-full">
        <label for="basicSalary">Monthly Basic Salary (INR)</label>
        <input id="basicSalary" name="basicSalary" type="number" step="0.01" min="1" required value="${emp?.basicSalary ?? ''}" placeholder="e.g. 40000">
      </div>`;
  } else if (type === 'MANAGER') {
    container.innerHTML = `
      <div class="field field-full">
        <label for="basicSalary">Monthly Basic Salary (INR)</label>
        <input id="basicSalary" name="basicSalary" type="number" step="0.01" min="1" required value="${emp?.basicSalary ?? ''}" placeholder="e.g. 60000">
      </div>
      <div class="field">
        <label for="managementAllowance">Management Allowance (INR)</label>
        <input id="managementAllowance" name="managementAllowance" type="number" step="0.01" min="0" value="${emp?.managementAllowance ?? 0}" placeholder="e.g. 10000">
      </div>
      <div class="field">
        <label for="performanceBonus">Performance Bonus (INR)</label>
        <input id="performanceBonus" name="performanceBonus" type="number" step="0.01" min="0" value="${emp?.performanceBonus ?? 0}" placeholder="e.g. 5000">
      </div>`;
  } else if (type === 'PART_TIME') {
    container.innerHTML = `
      <div class="field">
        <label for="hourlyRate">Hourly Rate (INR)</label>
        <input id="hourlyRate" name="hourlyRate" type="number" step="0.01" min="1" required value="${emp?.hourlyRate ?? ''}" placeholder="e.g. 300">
      </div>
      <div class="field">
        <label for="hoursWorked">Hours Worked (1-${state.meta.maxMonthlyHours})</label>
        <input id="hoursWorked" name="hoursWorked" type="number" step="0.5" min="1" max="${state.meta.maxMonthlyHours}" required value="${emp?.hoursWorked ?? ''}" placeholder="e.g. 80">
      </div>`;
  } else if (type === 'INTERN') {
    container.innerHTML = `
      <div class="field field-full">
        <label for="monthlyStipend">Fixed Monthly Stipend (INR)</label>
        <input id="monthlyStipend" name="monthlyStipend" type="number" step="0.01" min="1" required value="${emp?.monthlyStipend ?? ''}" placeholder="e.g. 15000">
      </div>`;
  }
}

async function handleEmployeeSubmit(e) {
  e.preventDefault();
  const formError = el('formError');
  formError.classList.add('hidden');

  const formData = new FormData(e.target);
  const payload = Object.fromEntries(formData.entries());
  if (state.editingId) {
    payload.employeeId = String(state.editingId);
    payload.employeeType = el('empType').value;
  }

  try {
    if (state.editingId) {
      await api(`/api/employees/${state.editingId}`, {
        method: 'PUT',
        body: JSON.stringify(payload),
      });
      showToast(`Updated employee #${state.editingId}`);
    } else {
      const created = await api('/api/employees', {
        method: 'POST',
        body: JSON.stringify(payload),
      });
      showToast(`Added ${created.name} (#${created.employeeId})`);
    }
    closeEmployeeModal();
    await refreshEmployees();
  } catch (err) {
    formError.textContent = err.message;
    formError.classList.remove('hidden');
  }
}

window.editEmployee = async (id) => {
  try {
    const emp = await api(`/api/employees/${id}`);
    openEmployeeModal(emp);
  } catch (err) {
    showToast(err.message, true);
  }
};

window.deleteEmployee = (id) => {
  const emp = state.employees.find((e) => e.employeeId === id);
  state.pendingDeleteId = id;
  el('deleteConfirmText').textContent = emp
    ? `Are you sure you want to delete #${emp.employeeId} (${emp.name})?`
    : `Are you sure you want to delete employee #${id}?`;
  el('deleteModal').classList.remove('hidden');
};

function closeDeleteModal() {
  el('deleteModal').classList.add('hidden');
  state.pendingDeleteId = null;
}

async function confirmDeleteEmployee() {
  if (!state.pendingDeleteId) return;
  const id = state.pendingDeleteId;
  try {
    const res = await api(`/api/employees/${id}`, { method: 'DELETE' });
    closeDeleteModal();
    await refreshEmployees();
    showToast(`Deleted #${res.deletedId} (${res.name})`);
  } catch (err) {
    closeDeleteModal();
    showToast(err.message, true);
  }
}

// ---- Payslip Modal ----

window.viewPayslip = async (id) => {
  try {
    const data = await api(`/api/payslips/${id}`);
    const emp = data.employee;
    state.activePayslipId = id;

    const managerExtras =
      emp.employeeType === 'MANAGER'
        ? `<div class="payslip-row"><span>Management Allowance</span><span>${formatCurrency(emp.managementAllowance)}</span></div>
           <div class="payslip-row"><span>Performance Bonus</span><span>${formatCurrency(emp.performanceBonus)}</span></div>`
        : '';

    el('payslipBody').innerHTML = `
      <div class="payslip-meta">
        <div><strong>Employee ID:</strong> #${emp.employeeId}</div>
        <div><strong>Generated On:</strong> ${data.generatedOn}</div>
        <div><strong>Name:</strong> ${escapeHtml(emp.name)}</div>
        <div><strong>Designation:</strong> ${escapeHtml(emp.designationTitle)}</div>
        <div><strong>Category:</strong> ${escapeHtml(emp.employeeTypeLabel)}</div>
        <div class="field-full"><strong>Department:</strong> ${emp.department} (${escapeHtml(emp.departmentName)})</div>
      </div>
      <div class="payslip-columns">
        <div class="payslip-box">
          <h4>Earnings</h4>
          <div class="payslip-row"><span>Basic / Stipend</span><span>${formatCurrency(emp.basicPay)}</span></div>
          <div class="payslip-row"><span>HRA (20%)</span><span>${formatCurrency(emp.hra)}</span></div>
          <div class="payslip-row"><span>DA (10%)</span><span>${formatCurrency(emp.da)}</span></div>
          ${managerExtras}
          <div class="payslip-row total"><span>Gross Salary</span><span>${formatCurrency(emp.grossSalary)}</span></div>
        </div>
        <div class="payslip-box">
          <h4>Deductions</h4>
          <div class="payslip-row"><span>Provident Fund (12%)</span><span>${formatCurrency(emp.pfDeduction)}</span></div>
          <div class="payslip-row"><span>Professional Tax</span><span>${formatCurrency(emp.professionalTax)}</span></div>
          <div class="payslip-row"><span>Income Tax (Slab)</span><span>${formatCurrency(emp.incomeTax)}</span></div>
          <div class="payslip-row total"><span>Total Deductions</span><span>${formatCurrency(emp.totalDeductions)}</span></div>
        </div>
      </div>
      <div class="payslip-net">
        <span>NET PAYABLE SALARY</span>
        <span>${formatCurrency(emp.netSalary)}</span>
      </div>
    `;
    el('payslipModal').classList.remove('hidden');
  } catch (err) {
    showToast(err.message, true);
  }
};

function closePayslipModal() {
  el('payslipModal').classList.add('hidden');
  state.activePayslipId = null;
}

async function handleSavePayslipFile() {
  if (!state.activePayslipId) return;
  try {
    const res = await api(`/api/payslips/${state.activePayslipId}/save`, { method: 'POST' });
    showToast(`Saved ${res.fileName} to payslips/`);
  } catch (err) {
    showToast(err.message, true);
  }
}

// ---- Multithreaded Department Payroll ----

async function handleRunDeptPayroll() {
  const department = el('payrollDeptSelect').value;
  const saveToFiles = el('saveFilesCheckbox').checked;

  try {
    const summary = await api('/api/payroll/department', {
      method: 'POST',
      body: JSON.stringify({ department, saveToFiles: String(saveToFiles) }),
    });

    const container = el('deptPayrollResults');
    if (summary.departmentResults.length === 0) {
      container.innerHTML = `
        <div class="surface empty-state">
          <p class="empty-title">No employees found for this department</p>
          <p class="empty-desc">Add employees or load demo data first.</p>
        </div>`;
      return;
    }

    const overallHtml = `
      <div class="dept-card" style="border-color: #c8e0dd; background: #f1f8f7;">
        <div class="dept-card-header">
          <strong>OVERALL PAYROLL SUMMARY (After join())</strong>
          <span class="thread-tag">${summary.departmentResults.length} Thread(s) Joined</span>
        </div>
        <div class="dept-metrics">
          <div><strong>Employees:</strong> ${summary.totalEmployeesProcessed}</div>
          <div><strong>Overall Gross:</strong> ${formatCurrency(summary.overallGrossExpenditure)}</div>
          <div><strong>Overall Net:</strong> ${formatCurrency(summary.overallNetExpenditure)}</div>
        </div>
      </div>`;

    const deptCards = summary.departmentResults
      .map(
        (d) => `
        <div class="dept-card">
          <div class="dept-card-header">
            <div>
              <strong>${d.department}</strong> — ${escapeHtml(d.displayName)}
            </div>
            <span class="thread-tag">${escapeHtml(d.threadName)}</span>
          </div>
          <div class="dept-metrics">
            <div><strong>Employees:</strong> ${d.employeeCount}</div>
            <div><strong>Total Gross:</strong> ${formatCurrency(d.totalGross)}</div>
            <div><strong>Total Net:</strong> ${formatCurrency(d.totalNet)}</div>
            ${d.savedFiles.length ? `<div><strong>Saved Files:</strong> ${d.savedFiles.length}</div>` : ''}
          </div>
          <details style="margin-top: 10px;">
            <summary style="cursor:pointer; font-size:0.84rem; color: var(--primary); font-weight:600;">
              View ${d.payslips.length} generated payslip(s)
            </summary>
            ${d.payslips.map((p) => `<pre class="payslip-pre">${escapeHtml(p)}</pre>`).join('')}
          </details>
        </div>`
      )
      .join('');

    container.innerHTML = overallHtml + deptCards;
    showToast(`Processed ${summary.totalEmployeesProcessed} employee(s) across ${summary.departmentResults.length} thread(s)`);
  } catch (err) {
    showToast(err.message, true);
  }
}

function escapeHtml(str) {
  return String(str ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

init().catch((err) => showToast(err.message, true));
