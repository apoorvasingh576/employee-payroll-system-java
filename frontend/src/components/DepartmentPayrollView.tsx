import { useState } from 'react';
import { Play, ChevronDown, ChevronUp, CheckCircle2 } from 'lucide-react';
import { apiFetch } from '../lib/api';
import {
  DEPARTMENT_LABELS,
  Department,
  DepartmentPayrollSummary,
} from '../payroll/types';

interface DepartmentPayrollViewProps {
  employeeCount: number;
  readOnly?: boolean;
  onAddEmployee: () => void;
  onLoadSampleData: () => void;
  onLoansPosted?: (message: string) => Promise<void> | void;
}

export function DepartmentPayrollView({
  employeeCount,
  readOnly = false,
  onAddEmployee,
  onLoadSampleData,
  onLoansPosted,
}: DepartmentPayrollViewProps) {
  const [selectedDept, setSelectedDept] = useState<string>('ALL');
  const [saveFiles, setSaveFiles] = useState(false);
  const [postLoans, setPostLoans] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [summary, setSummary] = useState<DepartmentPayrollSummary | null>(null);
  const [expandedEmployeeId, setExpandedEmployeeId] = useState<number | null>(null);

  async function handleRunPayroll() {
    setLoading(true);
    setError(null);
    setExpandedEmployeeId(null);
    try {
      const res = await apiFetch('/api/payroll/department', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          department: selectedDept === 'ALL' ? null : selectedDept,
          saveFiles: readOnly ? false : saveFiles,
          postLoans: readOnly ? false : postLoans,
        }),
      });
      const data: DepartmentPayrollSummary & { error?: string } = await res.json();
      if (!res.ok) {
        setError(data.error || 'Failed to process department payroll.');
        return;
      }
      setSummary(data);
      if (postLoans && (data.totalLoansPosted ?? 0) > 0 && onLoansPosted) {
        await onLoansPosted(
          `Posted ${data.totalLoansPosted} active loan EMI(s) totaling INR ${(data.totalLoanAmountPosted ?? 0).toFixed(2)}.`
        );
      }
    } catch {
      setError('Network error while running department payroll.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="rounded-xl border border-slate-200 bg-white overflow-hidden">
      <div className="border-b border-slate-200 bg-slate-50 px-4 sm:px-6 py-4">
        <h2 className="text-base sm:text-lg font-semibold text-slate-900">
          Department-wise Payroll
        </h2>
        <p className="text-xs text-slate-500 mt-0.5">
          Concurrent per-department aggregation and payslip generation
        </p>
      </div>

      <div className="border-b border-slate-200 bg-white px-4 sm:px-6 py-4 flex flex-col sm:flex-row sm:items-end gap-3 sm:gap-4">
        <div className="w-full sm:flex-1">
          <label className="block text-xs font-medium text-slate-700 mb-1">
            Target Scope
          </label>
          <select
            value={selectedDept}
            onChange={(e) => setSelectedDept(e.target.value)}
            className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 py-2 text-base sm:text-sm focus:border-indigo-500 focus:outline-none"
          >
            <option value="ALL">All Active Departments (Concurrent)</option>
            {Object.values(Department).map((dept) => (
              <option key={dept} value={dept}>
                {dept} — {DEPARTMENT_LABELS[dept]}
              </option>
            ))}
          </select>
        </div>

        {!readOnly && (
          <div className="flex flex-wrap items-center gap-x-4 gap-y-1 shrink-0">
            <label className="min-h-[44px] flex items-center gap-2 text-sm text-slate-700 cursor-pointer shrink-0">
              <input
                type="checkbox"
                checked={saveFiles}
                onChange={(e) => setSaveFiles(e.target.checked)}
                className="h-4 w-4 rounded border-slate-300 text-indigo-600 focus:ring-indigo-500"
              />
              <span>Save to payslips/</span>
            </label>

            <label className="min-h-[44px] flex items-center gap-2 text-sm text-slate-700 cursor-pointer shrink-0">
              <input
                type="checkbox"
                checked={postLoans}
                onChange={(e) => setPostLoans(e.target.checked)}
                className="h-4 w-4 rounded border-slate-300 text-indigo-600 focus:ring-indigo-500"
              />
              <span>Post active loan EMIs</span>
            </label>
          </div>
        )}

        <button
          type="button"
          onClick={handleRunPayroll}
          disabled={loading}
          className="w-full sm:w-auto min-h-[44px] inline-flex items-center justify-center gap-2 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-700 disabled:opacity-50 shrink-0"
        >
          <Play className="h-4 w-4" />
          {loading ? 'Processing...' : readOnly ? 'View Summary' : 'Run Payroll'}
        </button>
      </div>

      <div className="p-4 sm:p-6 space-y-4">
        {error && (
          <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
            {error}
          </div>
        )}

        {employeeCount === 0 && (
          <div className="text-center py-10 sm:py-12 space-y-3">
            <p className="text-sm text-slate-500">
              {readOnly
                ? 'No employees in the database yet. Sign in as an admin to add employees or load sample data.'
                : 'No employees in the database yet. Add an employee or load sample data before running department payroll.'}
            </p>
            {!readOnly && (
              <div className="flex flex-wrap items-center justify-center gap-2.5">
                <button
                  type="button"
                  onClick={onAddEmployee}
                  className="min-h-[42px] rounded-lg bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-700"
                >
                  Add Employee
                </button>
                <button
                  type="button"
                  onClick={onLoadSampleData}
                  className="min-h-[42px] rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
                >
                  Load Sample Data
                </button>
              </div>
            )}
          </div>
        )}

        {employeeCount > 0 && !summary && !error && (
          <div className="text-center py-10 sm:py-12 text-sm text-slate-500">
            Select a single department or all active departments, then click{' '}
            <span className="font-medium text-slate-700">Run Payroll</span> to compute totals and
            generate department payslips.
          </div>
        )}

        {employeeCount > 0 && summary && summary.departmentResults.length === 0 && (
          <div className="text-center py-10 text-sm text-slate-500">
            No employees found for the selected department.
          </div>
        )}

        {employeeCount > 0 && summary && summary.departmentResults.length > 0 && (
          <>
            <div className="rounded-xl bg-slate-900 text-white p-4 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 sm:gap-4">
              <div>
                <div className="text-xs font-medium text-slate-400">
                  Overall Payroll Summary
                </div>
                <div className="text-sm text-slate-200 mt-0.5">
                  Processed <span className="font-semibold">{summary.totalEmployeesProcessed}</span>{' '}
                  employee(s) across{' '}
                  <span className="font-semibold">{summary.departmentResults.length}</span>{' '}
                  department(s)
                </div>
              </div>
              <div className="grid grid-cols-2 sm:flex items-center gap-4 sm:gap-6 pt-2 sm:pt-0 border-t sm:border-t-0 border-slate-800">
                <div>
                  <div className="text-xs text-slate-400">Total Gross</div>
                  <div className="text-sm sm:text-base font-bold font-mono tabular-nums">
                    INR {summary.overallGrossExpenditure.toFixed(2)}
                  </div>
                </div>
                <div>
                  <div className="text-xs text-slate-400">Total Net</div>
                  <div className="text-sm sm:text-base font-bold font-mono tabular-nums text-emerald-400">
                    INR {summary.overallNetExpenditure.toFixed(2)}
                  </div>
                </div>
              </div>
            </div>

            {(summary.totalLoansPosted ?? 0) > 0 && (
              <div className="flex items-center gap-2 rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-2.5 text-xs text-emerald-800">
                <CheckCircle2 className="h-4 w-4 shrink-0" />
                <span>
                  Posted <span className="font-semibold">{summary.totalLoansPosted}</span> active
                  loan EMI(s) totaling{' '}
                  <span className="font-mono font-semibold tabular-nums">
                    INR {(summary.totalLoanAmountPosted ?? 0).toFixed(2)}
                  </span>{' '}
                  to employee balances.
                </span>
              </div>
            )}

            <div className="space-y-3">
              {summary.departmentResults.map((deptRes) => (
                <div
                  key={deptRes.department}
                  className="rounded-xl border border-slate-200 bg-white overflow-hidden"
                >
                  <div className="bg-slate-50 border-b border-slate-200 px-4 py-3 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2.5">
                    <div>
                      <div className="flex flex-wrap items-center gap-x-2 gap-y-0.5">
                        <span className="font-semibold text-slate-900">
                          {deptRes.department}
                        </span>
                        <span className="text-xs text-slate-500">
                          {deptRes.departmentDisplayName}
                        </span>
                      </div>
                      <div className="text-xs text-slate-500 mt-0.5">
                        Worker: <span className="font-mono">{deptRes.workerName}</span> · Employees:{' '}
                        <span className="tabular-nums">{deptRes.employeeCount}</span>
                      </div>
                    </div>
                    <div className="grid grid-cols-2 sm:flex items-center gap-4 sm:gap-5 text-sm">
                      <div>
                        <span className="text-xs text-slate-500 block">Dept Gross</span>
                        <span className="font-mono font-semibold tabular-nums text-slate-800">
                          INR {deptRes.totalGross.toFixed(2)}
                        </span>
                      </div>
                      <div>
                        <span className="text-xs text-slate-500 block">Dept Net</span>
                        <span className="font-mono font-semibold tabular-nums text-indigo-700">
                          INR {deptRes.totalNet.toFixed(2)}
                        </span>
                      </div>
                    </div>
                  </div>

                  {deptRes.savedFiles.length > 0 && (
                    <div className="flex items-center gap-2 bg-emerald-50 border-b border-emerald-200 px-4 py-2 text-xs text-emerald-800">
                      <CheckCircle2 className="h-3.5 w-3.5 shrink-0" />
                      <span>
                        Saved {deptRes.savedFiles.length} payslip file(s) in payslips/
                      </span>
                    </div>
                  )}

                  <div className="divide-y divide-slate-100">
                    {deptRes.payslips.map((ps) => {
                      const isExpanded = expandedEmployeeId === ps.employeeId;
                      return (
                        <div key={ps.employeeId} className="px-4 py-3">
                          <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2">
                            <div className="text-sm flex items-center gap-2">
                              <span className="font-mono text-xs text-slate-500 tabular-nums">
                                #{ps.employeeId}
                              </span>
                              <span className="font-medium text-slate-900">
                                {ps.employeeName}
                              </span>
                            </div>
                            <div className="flex flex-wrap items-center justify-between sm:justify-end gap-3 sm:gap-4">
                              <div className="flex items-center gap-3">
                                <span className="text-xs font-mono tabular-nums text-slate-600">
                                  Gross: {ps.breakdown.grossSalary.toFixed(2)}
                                </span>
                                <span className="text-xs font-mono font-semibold tabular-nums text-slate-900">
                                  Net: INR {ps.breakdown.netSalary.toFixed(2)}
                                </span>
                              </div>
                              <button
                                type="button"
                                onClick={() =>
                                  setExpandedEmployeeId(isExpanded ? null : ps.employeeId)
                                }
                                className="min-h-[36px] inline-flex items-center gap-1 text-xs font-medium text-indigo-600 hover:text-indigo-800 px-2 -mr-2"
                              >
                                {isExpanded ? (
                                  <>
                                    Hide Payslip <ChevronUp className="h-3.5 w-3.5" />
                                  </>
                                ) : (
                                  <>
                                    View Payslip <ChevronDown className="h-3.5 w-3.5" />
                                  </>
                                )}
                              </button>
                            </div>
                          </div>
                          {isExpanded && (
                            <pre className="mt-3 rounded-lg bg-slate-900 text-slate-100 p-3 text-[11px] sm:text-xs font-mono overflow-x-auto">
                              {ps.text}
                            </pre>
                          )}
                        </div>
                      );
                    })}
                  </div>
                </div>
              ))}
            </div>
          </>
        )}
      </div>
    </section>
  );
}
