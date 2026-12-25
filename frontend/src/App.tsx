import { useCallback, useEffect, useState } from 'react';
import {
  Banknote,
  CalendarDays,
  Database,
  FileText,
  LogOut,
  Pencil,
  Plus,
  Search,
  Trash2,
  Users,
  Wallet,
  AlertCircle,
  CheckCircle2,
} from 'lucide-react';
import { apiFetch } from './lib/api';
import { DepartmentPayrollView } from './components/DepartmentPayrollView';
import { EmployeeFormModal } from './components/EmployeeFormModal';
import { LeaveModal } from './components/LeaveModal';
import { LoansModal } from './components/LoansModal';
import { PayslipData, PayslipModal } from './components/PayslipModal';
import {
  DESIGNATION_LABELS,
  Department,
  EMPLOYEE_TYPE_LABELS,
  EmployeeRecord,
  EmployeeType,
  EmployeeWithSalary,
} from './payroll/types';

export default function App() {
  const [employees, setEmployees] = useState<EmployeeWithSalary[]>([]);
  const [totalGrossPayroll, setTotalGrossPayroll] = useState(0);
  const [totalNetPayroll, setTotalNetPayroll] = useState(0);
  const [loading, setLoading] = useState(true);

  const [searchId, setSearchId] = useState('');
  const [organizationFilter, setOrganizationFilter] = useState<string>('ALL');
  const [departmentFilter, setDepartmentFilter] = useState<string>('ALL');
  const [typeFilter, setTypeFilter] = useState<string>('ALL');
  const [searchResult, setSearchResult] = useState<EmployeeWithSalary | null>(null);

  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(
    null
  );

  const [formModal, setFormModal] = useState<{
    open: boolean;
    mode: 'add' | 'edit';
    employee: EmployeeRecord | null;
  }>({ open: false, mode: 'add', employee: null });

  const [activePayslip, setActivePayslip] = useState<PayslipData | null>(null);
  const [leaveEmployee, setLeaveEmployee] = useState<EmployeeRecord | null>(null);
  const [loansEmployee, setLoansEmployee] = useState<EmployeeRecord | null>(null);
  const [activeTab, setActiveTab] = useState<'directory' | 'department-payroll'>('directory');
  const [confirmDeleteId, setConfirmDeleteId] = useState<number | null>(null);
  const [currentUser, setCurrentUser] = useState<string | null>(null);
  const [isAdmin, setIsAdmin] = useState(false);

  const fetchEmployees = useCallback(async () => {
    setLoading(true);
    try {
      const res = await apiFetch('/api/employees');
      const data = await res.json();
      if (res.ok) {
        setEmployees(data.employees ?? []);
        setTotalGrossPayroll(data.totalGrossPayroll ?? 0);
        setTotalNetPayroll(data.totalNetPayroll ?? 0);
      }
    } catch {
      setFeedback({ type: 'error', text: 'Failed to load employee records.' });
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchEmployees();
    apiFetch('/api/auth/me')
      .then((res) => (res.ok ? res.json() : null))
      .then((data) => {
        if (data?.username) setCurrentUser(String(data.username));
        const roles: string[] = Array.isArray(data?.roles) ? data.roles : [];
        setIsAdmin(roles.includes('ROLE_ADMIN'));
      })
      .catch(() => {
        // Ignore non-fatal auth metadata fetch failure.
      });
  }, [fetchEmployees]);

  async function handleSignOut() {
    try {
      await apiFetch('/logout', { method: 'POST' });
    } finally {
      window.location.assign('/login?logout=true');
    }
  }

  async function handleSearchById(e: React.FormEvent) {
    e.preventDefault();
    setFeedback(null);
    const trimmed = searchId.trim();
    if (!trimmed) {
      setSearchResult(null);
      return;
    }

    try {
      const res = await apiFetch(`/api/employees/${encodeURIComponent(trimmed)}`);
      const data = await res.json();
      if (!res.ok) {
        setSearchResult(null);
        setFeedback({ type: 'error', text: data.error || 'Employee not found.' });
        return;
      }
      setSearchResult(data);
    } catch {
      setFeedback({ type: 'error', text: 'Network error while searching employee.' });
    }
  }

  function clearSearch() {
    setSearchId('');
    setSearchResult(null);
    setFeedback(null);
  }

  async function handleLoadSampleData() {
    setFeedback(null);
    try {
      const res = await apiFetch('/api/employees/load-samples', { method: 'POST' });
      const data = await res.json();
      if (res.ok) {
        setEmployees(data.employees ?? []);
        setTotalGrossPayroll(data.totalGrossPayroll ?? 0);
        setTotalNetPayroll(data.totalNetPayroll ?? 0);
        setSearchResult(null);
        setFeedback({
          type: 'success',
          text: `Loaded ${data.added} sample employee record(s). Total records: ${data.totalCount}.`,
        });
      }
    } catch {
      setFeedback({ type: 'error', text: 'Failed to load sample demo employees.' });
    }
  }

  async function handleOpenPayslip(employeeId: number) {
    setFeedback(null);
    try {
      const res = await apiFetch(`/api/employees/${employeeId}/payslip`);
      const data = await res.json();
      if (!res.ok) {
        setFeedback({ type: 'error', text: data.error || 'Could not generate payslip.' });
        return;
      }
      setActivePayslip(data);
    } catch {
      setFeedback({ type: 'error', text: 'Network error while generating payslip.' });
    }
  }

  async function handleDeleteEmployee(employeeId: number) {
    setFeedback(null);
    try {
      const res = await apiFetch(`/api/employees/${employeeId}`, { method: 'DELETE' });
      const data = await res.json();
      if (!res.ok) {
        setFeedback({ type: 'error', text: data.error || 'Could not delete employee.' });
        return;
      }
      setConfirmDeleteId(null);
      if (searchResult?.employee.employeeId === employeeId) {
        setSearchResult(null);
        setSearchId('');
      }
      setFeedback({
        type: 'success',
        text: `Deleted employee ID ${data.deleted.employeeId} (${data.deleted.name}).`,
      });
      await fetchEmployees();
    } catch {
      setFeedback({ type: 'error', text: 'Network error while deleting employee.' });
    }
  }

  const uniqueOrganizations = Array.from(
    new Set(
      employees
        .map(({ employee }) => employee.organization?.trim())
        .filter((org): org is string => Boolean(org))
    )
  ).sort((a, b) => a.localeCompare(b));

  const displayedList = searchResult
    ? [searchResult]
    : employees.filter(({ employee }) => {
        if (organizationFilter !== 'ALL' && employee.organization !== organizationFilter) {
          return false;
        }
        if (departmentFilter !== 'ALL' && employee.department !== departmentFilter) {
          return false;
        }
        if (typeFilter !== 'ALL' && employee.employeeType !== typeFilter) {
          return false;
        }
        return true;
      });

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900 overflow-x-hidden">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 py-3.5 sm:py-4 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3 min-w-0">
            <div
              className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-indigo-600 text-white text-lg font-bold select-none"
              aria-hidden="true"
            >
              P
            </div>
            <h1 className="text-base sm:text-lg font-bold tracking-tight text-slate-900 truncate">
              Employee Payroll System
            </h1>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            {isAdmin && (
              <div className="hidden md:flex items-center gap-2.5">
                <button
                  type="button"
                  onClick={handleLoadSampleData}
                  className="inline-flex items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 whitespace-nowrap shrink-0"
                >
                  <Database className="h-4 w-4 text-slate-500" />
                  Load Sample Data
                </button>
                <button
                  type="button"
                  onClick={() => setFormModal({ open: true, mode: 'add', employee: null })}
                  className="inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 px-3.5 py-2 text-sm font-medium text-white hover:bg-indigo-700 whitespace-nowrap shrink-0"
                >
                  <Plus className="h-4 w-4" />
                  Add Employee
                </button>
              </div>
            )}
            {currentUser && (
              <span className="hidden sm:inline-block text-xs font-mono text-slate-500 px-2 whitespace-nowrap">
                {currentUser}
                {!isAdmin ? ' (read-only)' : ''}
              </span>
            )}
            <button
              type="button"
              onClick={handleSignOut}
              title="Sign out"
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs sm:text-sm font-medium text-slate-600 hover:bg-slate-50 hover:text-slate-900 whitespace-nowrap shrink-0 min-h-[38px]"
            >
              <LogOut className="h-4 w-4" />
              <span className="hidden sm:inline">Sign Out</span>
            </button>
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 pt-4 pb-24 md:py-6 space-y-4 sm:space-y-6">
        <div className="flex items-center justify-start">
          <div
            role="tablist"
            aria-label="Payroll views"
            className="inline-flex items-center rounded-full bg-[#e4e2d8] p-1"
          >
            <button
              type="button"
              role="tab"
              aria-selected={activeTab === 'directory'}
              onClick={() => setActiveTab('directory')}
              className={`rounded-full px-5 py-2 text-sm font-medium transition-all whitespace-nowrap shrink-0 min-h-[40px] sm:min-h-[38px] ${
                activeTab === 'directory'
                  ? 'bg-white text-slate-900 shadow-sm'
                  : 'text-[#3c4a42] hover:text-slate-900'
              }`}
            >
              Directory
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={activeTab === 'department-payroll'}
              onClick={() => setActiveTab('department-payroll')}
              className={`rounded-full px-5 py-2 text-sm font-medium transition-all whitespace-nowrap shrink-0 min-h-[40px] sm:min-h-[38px] ${
                activeTab === 'department-payroll'
                  ? 'bg-white text-slate-900 shadow-sm'
                  : 'text-[#3c4a42] hover:text-slate-900'
              }`}
            >
              Department Payroll
            </button>
          </div>
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-3 gap-3 sm:gap-4">
          <div className="rounded-xl border border-slate-200 bg-white p-3.5 sm:p-4 flex items-center gap-3">
            <div className="flex h-9 w-9 sm:h-10 sm:w-10 shrink-0 items-center justify-center rounded-lg bg-slate-100 text-slate-700">
              <Users className="h-4 w-4 sm:h-5 sm:w-5" />
            </div>
            <div className="min-w-0">
              <div className="text-xs font-medium text-slate-500">Employees</div>
              <div className="text-lg sm:text-xl font-bold tabular-nums text-slate-900">
                {employees.length}
              </div>
            </div>
          </div>

          <div className="rounded-xl border border-slate-200 bg-white p-3.5 sm:p-4 flex items-center gap-3">
            <div className="flex h-9 w-9 sm:h-10 sm:w-10 shrink-0 items-center justify-center rounded-lg bg-indigo-50 text-indigo-700">
              <Wallet className="h-4 w-4 sm:h-5 sm:w-5" />
            </div>
            <div className="min-w-0">
              <div className="text-xs font-medium text-slate-500">Monthly Net</div>
              <div className="text-base sm:text-xl font-bold font-mono tabular-nums text-indigo-700 truncate">
                INR {totalNetPayroll.toFixed(2)}
              </div>
            </div>
          </div>

          <div className="col-span-2 sm:col-span-1 rounded-xl border border-slate-200 bg-white p-3.5 sm:p-4 flex items-center gap-3">
            <div className="flex h-9 w-9 sm:h-10 sm:w-10 shrink-0 items-center justify-center rounded-lg bg-emerald-50 text-emerald-700">
              <Wallet className="h-4 w-4 sm:h-5 sm:w-5" />
            </div>
            <div className="min-w-0">
              <div className="text-xs font-medium text-slate-500">Monthly Gross</div>
              <div className="text-base sm:text-xl font-bold font-mono tabular-nums text-slate-900 truncate">
                INR {totalGrossPayroll.toFixed(2)}
              </div>
            </div>
          </div>
        </div>

        {feedback && (
          <div
            className={`flex items-start sm:items-center justify-between gap-3 rounded-xl border px-4 py-3 text-sm ${
              feedback.type === 'success'
                ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
                : 'border-red-200 bg-red-50 text-red-700'
            }`}
          >
            <div className="flex items-start sm:items-center gap-2 min-w-0">
              {feedback.type === 'success' ? (
                <CheckCircle2 className="h-4 w-4 mt-0.5 sm:mt-0 shrink-0" />
              ) : (
                <AlertCircle className="h-4 w-4 mt-0.5 sm:mt-0 shrink-0" />
              )}
              <span className="break-words">{feedback.text}</span>
            </div>
            <button
              type="button"
              onClick={() => setFeedback(null)}
              className="min-h-[36px] px-2 text-xs font-medium underline opacity-75 hover:opacity-100 shrink-0"
            >
              Dismiss
            </button>
          </div>
        )}

        {activeTab === 'department-payroll' ? (
          <DepartmentPayrollView
            employeeCount={employees.length}
            readOnly={!isAdmin}
            onAddEmployee={() => setFormModal({ open: true, mode: 'add', employee: null })}
            onLoadSampleData={handleLoadSampleData}
            onLoansPosted={async (message) => {
              setFeedback({ type: 'success', text: message });
              await fetchEmployees();
            }}
          />
        ) : (
        <section className="rounded-xl border border-slate-200 bg-white overflow-hidden">
          <div className="border-b border-slate-200 p-4 sm:px-5 sm:py-4 flex flex-col lg:flex-row lg:items-center lg:justify-between gap-3">
            <form onSubmit={handleSearchById} className="flex items-center gap-2 w-full lg:w-auto">
              <div className="relative flex-1 sm:flex-initial">
                <Search className="h-4 w-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                <input
                  type="text"
                  inputMode="numeric"
                  value={searchId}
                  onChange={(e) => setSearchId(e.target.value)}
                  placeholder="Search Employee ID..."
                  className="w-full sm:w-52 min-h-[44px] sm:min-h-[38px] rounded-lg border border-slate-300 pl-9 pr-3 py-2 sm:py-1.5 text-base sm:text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
                />
              </div>
              <button
                type="submit"
                className="min-h-[44px] sm:min-h-[38px] rounded-lg bg-slate-900 px-4 sm:px-3 py-2 sm:py-1.5 text-sm font-medium text-white hover:bg-slate-800 whitespace-nowrap shrink-0"
              >
                Search
              </button>
              {(searchResult || searchId) && (
                <button
                  type="button"
                  onClick={clearSearch}
                  className="min-h-[44px] sm:min-h-[38px] rounded-lg border border-slate-300 bg-white px-3 py-2 sm:py-1.5 text-sm text-slate-600 hover:bg-slate-50 whitespace-nowrap shrink-0"
                >
                  Clear
                </button>
              )}
            </form>

            {!searchResult && (
              <div className="grid grid-cols-2 sm:flex sm:flex-wrap sm:items-center gap-2.5 w-full lg:w-auto">
                <select
                  value={organizationFilter}
                  onChange={(e) => setOrganizationFilter(e.target.value)}
                  aria-label="Filter by organization"
                  className="col-span-2 sm:col-span-1 w-full sm:w-auto min-h-[44px] sm:min-h-[38px] rounded-lg border border-slate-300 bg-white px-3 py-2 sm:py-1.5 text-base sm:text-sm text-slate-700 focus:border-indigo-500 focus:outline-none"
                >
                  <option value="ALL">All Organizations</option>
                  {uniqueOrganizations.map((org) => (
                    <option key={org} value={org}>
                      {org}
                    </option>
                  ))}
                </select>

                <select
                  value={departmentFilter}
                  onChange={(e) => setDepartmentFilter(e.target.value)}
                  aria-label="Filter by department"
                  className="w-full sm:w-auto min-h-[44px] sm:min-h-[38px] rounded-lg border border-slate-300 bg-white px-3 py-2 sm:py-1.5 text-base sm:text-sm text-slate-700 focus:border-indigo-500 focus:outline-none"
                >
                  <option value="ALL">All Departments</option>
                  {Object.values(Department).map((dept) => (
                    <option key={dept} value={dept}>
                      {dept}
                    </option>
                  ))}
                </select>

                <select
                  value={typeFilter}
                  onChange={(e) => setTypeFilter(e.target.value)}
                  aria-label="Filter by employee category"
                  className="w-full sm:w-auto min-h-[44px] sm:min-h-[38px] rounded-lg border border-slate-300 bg-white px-3 py-2 sm:py-1.5 text-base sm:text-sm text-slate-700 focus:border-indigo-500 focus:outline-none"
                >
                  <option value="ALL">All Categories</option>
                  {Object.values(EmployeeType).map((type) => (
                    <option key={type} value={type}>
                      {EMPLOYEE_TYPE_LABELS[type]}
                    </option>
                  ))}
                </select>
              </div>
            )}
          </div>

          {/* Mobile Card List (< md) */}
          <div className="md:hidden divide-y divide-slate-200">
            {loading ? (
              <div className="px-4 py-10 text-center text-sm text-slate-500">
                Loading employee directory...
              </div>
            ) : displayedList.length === 0 ? (
              <div className="px-4 py-10 text-center text-sm text-slate-500">
                {isAdmin ? (
                  <>
                    No employee records found. Tap{' '}
                    <span className="font-medium text-slate-700">Add</span> or{' '}
                    <span className="font-medium text-slate-700">Demo</span> below.
                  </>
                ) : (
                  'No employee records yet. Sign in as an admin to add employees.'
                )}
              </div>
            ) : (
              displayedList.map(({ employee, breakdown }) => (
                <div key={employee.employeeId} className="p-4 space-y-3">
                  <div className="flex items-start justify-between gap-3">
                    <div className="min-w-0">
                      <div className="font-semibold text-base text-slate-900 truncate">
                        {employee.name}
                      </div>
                      <div className="text-xs font-medium text-slate-700 truncate mt-0.5">
                        {employee.organization}
                      </div>
                      <div className="flex flex-wrap items-center gap-x-1.5 gap-y-0.5 text-xs text-slate-500 mt-0.5">
                        <span className="font-mono font-medium text-slate-700 tabular-nums">
                          #{employee.employeeId}
                        </span>
                        <span aria-hidden="true">·</span>
                        <span>{employee.department}</span>
                        <span aria-hidden="true">·</span>
                        <span>{EMPLOYEE_TYPE_LABELS[employee.employeeType]}</span>
                      </div>
                    </div>

                    <div className="text-right shrink-0">
                      <div className="text-[11px] text-slate-500">Net Salary</div>
                      <div className="text-sm font-bold font-mono tabular-nums text-indigo-700">
                        INR {breakdown.netSalary.toFixed(2)}
                      </div>
                    </div>
                  </div>

                  <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-slate-600">
                    <span>
                      {DESIGNATION_LABELS[employee.designation]} · Joined{' '}
                      <span className="font-mono tabular-nums">{employee.joiningDate}</span>
                    </span>
                    <span className="font-mono tabular-nums text-slate-500">
                      Gross: INR {breakdown.grossSalary.toFixed(2)}
                    </span>
                  </div>

                  {(breakdown.paidLeaveTaken > 0 ||
                    breakdown.sickLeaveTaken > 0 ||
                    breakdown.totalUnpaidLeaveDays > 0 ||
                    breakdown.activeLoanCount > 0) && (
                    <div className="space-y-1">
                      {(breakdown.paidLeaveTaken > 0 ||
                        breakdown.sickLeaveTaken > 0 ||
                        breakdown.totalUnpaidLeaveDays > 0) && (
                        <div className="flex flex-wrap items-center gap-x-2 gap-y-0.5 text-xs text-slate-500 font-mono tabular-nums">
                          <span>{breakdown.paidLeaveTaken} Paid</span>
                          <span aria-hidden="true">·</span>
                          <span>{breakdown.sickLeaveTaken} Sick</span>
                          <span aria-hidden="true">·</span>
                          <span
                            className={
                              breakdown.totalUnpaidLeaveDays > 0
                                ? 'text-rose-700 font-medium'
                                : ''
                            }
                          >
                            {breakdown.totalUnpaidLeaveDays} Unpaid
                          </span>
                        </div>
                      )}
                      {breakdown.activeLoanCount > 0 && (
                        <div className="text-xs font-mono tabular-nums text-rose-700">
                          {breakdown.activeLoanCount} Loan{breakdown.activeLoanCount > 1 ? 's' : ''}{' '}
                          · EMI INR {breakdown.loanDeduction.toFixed(2)}/mo
                          {breakdown.loanCapped ? ' (capped)' : ''}
                        </div>
                      )}
                    </div>
                  )}

                  {isAdmin && confirmDeleteId === employee.employeeId ? (
                    <div className="grid grid-cols-2 gap-2 pt-1">
                      <button
                        type="button"
                        onClick={() => handleDeleteEmployee(employee.employeeId)}
                        className="min-h-[44px] rounded-lg bg-red-600 px-3 py-2 text-sm font-medium text-white active:bg-red-700"
                      >
                        Confirm Delete
                      </button>
                      <button
                        type="button"
                        onClick={() => setConfirmDeleteId(null)}
                        className="min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-700 active:bg-slate-50"
                      >
                        Cancel
                      </button>
                    </div>
                  ) : (
                    <div className="grid grid-cols-2 gap-2 pt-1">
                      <button
                        type="button"
                        onClick={() => setLoansEmployee(employee)}
                        className="min-h-[44px] inline-flex items-center justify-center gap-1.5 rounded-lg border border-slate-200 bg-white px-2.5 py-2 text-xs font-medium text-slate-700 active:bg-slate-50"
                      >
                        <Banknote className="h-4 w-4 text-slate-500" />
                        Loans
                      </button>
                      {isAdmin && (
                        <button
                          type="button"
                          onClick={() => setLeaveEmployee(employee)}
                          className="min-h-[44px] inline-flex items-center justify-center gap-1.5 rounded-lg border border-slate-200 bg-white px-2.5 py-2 text-xs font-medium text-slate-700 active:bg-slate-50"
                        >
                          <CalendarDays className="h-4 w-4 text-slate-500" />
                          Leave
                        </button>
                      )}
                      <button
                        type="button"
                        onClick={() => handleOpenPayslip(employee.employeeId)}
                        className="min-h-[44px] inline-flex items-center justify-center gap-1.5 rounded-lg border border-indigo-200 bg-indigo-50 px-2.5 py-2 text-xs font-medium text-indigo-700 active:bg-indigo-100"
                      >
                        <FileText className="h-4 w-4" />
                        Payslip
                      </button>
                      {isAdmin && (
                        <>
                          <button
                            type="button"
                            onClick={() => setFormModal({ open: true, mode: 'edit', employee })}
                            className="min-h-[44px] inline-flex items-center justify-center gap-1.5 rounded-lg border border-slate-200 bg-white px-2.5 py-2 text-xs font-medium text-slate-700 active:bg-slate-50"
                          >
                            <Pencil className="h-4 w-4" />
                            Edit
                          </button>
                          <button
                            type="button"
                            onClick={() => setConfirmDeleteId(employee.employeeId)}
                            className="col-span-2 min-h-[44px] inline-flex items-center justify-center gap-1.5 rounded-lg border border-rose-200 bg-rose-50/70 px-2.5 py-2 text-xs font-medium text-rose-700 active:bg-rose-100"
                          >
                            <Trash2 className="h-4 w-4" />
                            Delete
                          </button>
                        </>
                      )}
                    </div>
                  )}
                </div>
              ))
            )}
          </div>

          {/* Desktop Table (>= md) */}
          <div className="hidden md:block overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase tracking-wider text-slate-500">
                  <th className="px-3 py-3 whitespace-nowrap">ID</th>
                  <th className="px-3 py-3">Name</th>
                  <th className="px-2.5 py-3 whitespace-nowrap">Dept</th>
                  <th className="px-3 py-3">Designation</th>
                  <th className="px-3 py-3">Category</th>
                  <th className="px-2.5 py-3 whitespace-nowrap">Joined</th>
                  <th className="px-3 py-3 text-right whitespace-nowrap">Gross (INR)</th>
                  <th className="px-3 py-3 text-right whitespace-nowrap">Net (INR)</th>
                  <th className="px-3 py-3 text-right whitespace-nowrap">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-200 text-sm">
                {loading ? (
                  <tr>
                    <td colSpan={9} className="px-4 py-10 text-center text-slate-500">
                      Loading employee directory...
                    </td>
                  </tr>
                ) : displayedList.length === 0 ? (
                  <tr>
                    <td colSpan={9} className="px-4 py-10 text-center text-slate-500">
                      {isAdmin ? (
                        <>
                          No employee records found. Click{' '}
                          <span className="font-medium text-slate-700">Add Employee</span> or{' '}
                          <span className="font-medium text-slate-700">Load Sample Data</span>.
                        </>
                      ) : (
                        'No employee records yet. Sign in as an admin to add employees.'
                      )}
                    </td>
                  </tr>
                ) : (
                  displayedList.map(({ employee, breakdown }) => (
                    <tr key={employee.employeeId} className="hover:bg-slate-50/80">
                      <td className="px-3 py-3 font-mono font-medium tabular-nums text-slate-900 whitespace-nowrap">
                        {employee.employeeId}
                      </td>
                      <td className="px-3 py-3">
                        <div className="font-medium text-slate-900 whitespace-nowrap">{employee.name}</div>
                        <div className="text-xs text-slate-500 mt-0.5 whitespace-nowrap">
                          {employee.organization}
                        </div>
                      </td>
                      <td className="px-2.5 py-3 text-slate-700 whitespace-nowrap">{employee.department}</td>
                      <td className="px-3 py-3 text-slate-600 text-xs">
                        {DESIGNATION_LABELS[employee.designation]}
                      </td>
                      <td className="px-3 py-3 text-slate-600 text-xs">
                        <div className="whitespace-nowrap">{EMPLOYEE_TYPE_LABELS[employee.employeeType]}</div>
                        {(breakdown.paidLeaveTaken > 0 ||
                          breakdown.sickLeaveTaken > 0 ||
                          breakdown.totalUnpaidLeaveDays > 0) && (
                          <div className="text-[11px] font-mono tabular-nums text-slate-500 mt-0.5 whitespace-nowrap">
                            {breakdown.paidLeaveTaken}P · {breakdown.sickLeaveTaken}S ·{' '}
                            <span
                              className={
                                breakdown.totalUnpaidLeaveDays > 0
                                  ? 'text-rose-700 font-medium'
                                  : ''
                              }
                            >
                              {breakdown.totalUnpaidLeaveDays}U
                            </span>
                          </div>
                        )}
                        {breakdown.activeLoanCount > 0 && (
                          <div className="text-[11px] font-mono tabular-nums text-rose-700 mt-0.5 whitespace-nowrap">
                            {breakdown.activeLoanCount} Loan{breakdown.activeLoanCount > 1 ? 's' : ''} ·{' '}
                            INR {breakdown.loanDeduction.toFixed(2)}/mo
                            {breakdown.loanCapped ? ' (cap)' : ''}
                          </div>
                        )}
                      </td>
                      <td className="px-2.5 py-3 font-mono text-xs tabular-nums text-slate-600 whitespace-nowrap">
                        {employee.joiningDate}
                      </td>
                      <td className="px-3 py-3 text-right font-mono tabular-nums text-slate-700 whitespace-nowrap">
                        {breakdown.grossSalary.toFixed(2)}
                      </td>
                      <td className="px-3 py-3 text-right font-mono font-semibold tabular-nums text-slate-900 whitespace-nowrap">
                        {breakdown.netSalary.toFixed(2)}
                      </td>
                      <td className="px-3 py-3 text-right whitespace-nowrap">
                        {isAdmin && confirmDeleteId === employee.employeeId ? (
                          <div className="inline-flex items-center gap-1.5">
                            <button
                              type="button"
                              onClick={() => handleDeleteEmployee(employee.employeeId)}
                              className="rounded bg-red-600 px-2.5 py-1 text-xs font-medium text-white hover:bg-red-700"
                            >
                              Confirm
                            </button>
                            <button
                              type="button"
                              onClick={() => setConfirmDeleteId(null)}
                              className="rounded border border-slate-300 bg-white px-2 py-1 text-xs text-slate-600 hover:bg-slate-50"
                            >
                              Cancel
                            </button>
                          </div>
                        ) : (
                          <div className="inline-flex items-center gap-0.5">
                            <button
                              type="button"
                              onClick={() => setLoansEmployee(employee)}
                              title={isAdmin ? 'Manage Loans & EMI Deductions' : 'View Loans'}
                              aria-label={`Loans for ${employee.name}`}
                              className="inline-flex items-center gap-1 rounded-md px-1.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100 whitespace-nowrap"
                            >
                              <Banknote className="h-3.5 w-3.5 text-slate-500" />
                              <span className="hidden xl:inline">Loans</span>
                            </button>
                            {isAdmin && (
                              <button
                                type="button"
                                onClick={() => setLeaveEmployee(employee)}
                                title="Add or Update Leave"
                                aria-label={`Leave for ${employee.name}`}
                                className="inline-flex items-center gap-1 rounded-md px-1.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100 whitespace-nowrap"
                              >
                                <CalendarDays className="h-3.5 w-3.5 text-slate-500" />
                                <span className="hidden xl:inline">Leave</span>
                              </button>
                            )}
                            <button
                              type="button"
                              onClick={() => handleOpenPayslip(employee.employeeId)}
                              title="View Individual Payslip"
                              aria-label={`Payslip for ${employee.name}`}
                              className="inline-flex items-center gap-1 rounded-md px-1.5 py-1 text-xs font-medium text-indigo-600 hover:bg-indigo-50 whitespace-nowrap"
                            >
                              <FileText className="h-3.5 w-3.5" />
                              <span className="hidden xl:inline">Payslip</span>
                            </button>
                            {isAdmin && (
                              <>
                                <button
                                  type="button"
                                  onClick={() =>
                                    setFormModal({ open: true, mode: 'edit', employee })
                                  }
                                  title="Update Employee Details"
                                  aria-label={`Edit ${employee.name}`}
                                  className="inline-flex items-center gap-1 rounded-md px-1.5 py-1 text-xs font-medium text-slate-600 hover:bg-slate-100 whitespace-nowrap"
                                >
                                  <Pencil className="h-3.5 w-3.5" />
                                  <span className="hidden xl:inline">Edit</span>
                                </button>
                                <button
                                  type="button"
                                  onClick={() => setConfirmDeleteId(employee.employeeId)}
                                  title="Delete Employee"
                                  aria-label={`Delete ${employee.name}`}
                                  className="inline-flex items-center gap-1 rounded-md px-1.5 py-1 text-xs font-medium text-rose-600 hover:bg-rose-50 whitespace-nowrap"
                                >
                                  <Trash2 className="h-3.5 w-3.5" />
                                  <span className="hidden xl:inline">Delete</span>
                                </button>
                              </>
                            )}
                          </div>
                        )}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </section>
        )}
      </main>

      {/* Mobile Sticky Bottom Action Bar (< md) */}
      {isAdmin && (
        <nav
          aria-label="Primary actions"
          className="md:hidden fixed bottom-0 left-0 right-0 z-40 border-t border-slate-200 bg-white/95 backdrop-blur-md px-3 py-2"
        >
          <div className="grid grid-cols-2 gap-2.5">
            <button
              type="button"
              onClick={handleLoadSampleData}
              className="min-h-[44px] inline-flex items-center justify-center gap-1.5 rounded-lg border border-slate-300 bg-white text-slate-700 font-medium text-sm active:bg-slate-100 px-3"
            >
              <Database className="h-4 w-4 text-slate-600 shrink-0" />
              <span className="whitespace-nowrap">Load Demo</span>
            </button>

            <button
              type="button"
              onClick={() => setFormModal({ open: true, mode: 'add', employee: null })}
              className="min-h-[44px] inline-flex items-center justify-center gap-1.5 rounded-lg bg-indigo-600 text-white font-medium text-sm active:bg-indigo-700 px-3"
            >
              <Plus className="h-4 w-4 shrink-0" />
              <span className="whitespace-nowrap">Add Employee</span>
            </button>
          </div>
        </nav>
      )}

      <EmployeeFormModal
        isOpen={formModal.open}
        mode={formModal.mode}
        initialEmployee={formModal.employee}
        existingOrganizations={uniqueOrganizations}
        onClose={() => setFormModal({ open: false, mode: 'add', employee: null })}
        onSuccess={async (message) => {
          setFeedback({ type: 'success', text: message });
          setSearchResult(null);
          await fetchEmployees();
        }}
      />

      <PayslipModal payslip={activePayslip} readOnly={!isAdmin} onClose={() => setActivePayslip(null)} />

      <LeaveModal
        employee={leaveEmployee}
        onClose={() => setLeaveEmployee(null)}
        onSuccess={async (message) => {
          setFeedback({ type: 'success', text: message });
          setSearchResult(null);
          await fetchEmployees();
        }}
      />

      <LoansModal
        employee={loansEmployee}
        readOnly={!isAdmin}
        onClose={() => setLoansEmployee(null)}
        onEmployeeUpdated={async (updated, message) => {
          setLoansEmployee(updated);
          setFeedback({ type: 'success', text: message });
          setSearchResult(null);
          await fetchEmployees();
        }}
      />
    </div>
  );
}
