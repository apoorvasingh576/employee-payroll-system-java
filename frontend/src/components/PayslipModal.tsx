import { useState } from 'react';
import { Download, FileText, Save, X, CheckCircle2 } from 'lucide-react';
import { apiFetch } from '../lib/api';
import {
  DEPARTMENT_LABELS,
  DESIGNATION_LABELS,
  EMPLOYEE_TYPE_LABELS,
  EmployeeRecord,
  EmployeeType,
  SalaryBreakdown,
} from '../payroll/types';

export interface PayslipData {
  employee: EmployeeRecord;
  fileName: string;
  text: string;
  breakdown: SalaryBreakdown;
}

interface PayslipModalProps {
  payslip: PayslipData | null;
  readOnly?: boolean;
  onClose: () => void;
}

export function PayslipModal({ payslip, readOnly = false, onClose }: PayslipModalProps) {
  const [viewMode, setViewMode] = useState<'formatted' | 'raw'>('formatted');
  const [saveMessage, setSaveMessage] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  if (!payslip) return null;

  const { employee, breakdown, text, fileName } = payslip;

  async function handleSaveToDisk() {
    setSaving(true);
    setSaveMessage(null);
    try {
      const res = await apiFetch(`/api/employees/${employee.employeeId}/payslip/save`, {
        method: 'POST',
      });
      const data = await res.json();
      if (res.ok) {
        setSaveMessage(`Saved to ${data.savedPath}`);
      } else {
        setSaveMessage(data.error || 'Could not save payslip.');
      }
    } catch {
      setSaveMessage('Network error while saving payslip.');
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-slate-900/50 p-0 sm:p-4">
      <div className="w-full sm:max-w-2xl rounded-t-2xl sm:rounded-xl bg-white shadow-xl border border-slate-200 overflow-hidden flex flex-col max-h-[92vh] sm:max-h-[90vh]">
        <div className="sm:hidden pt-2.5 pb-1 flex justify-center bg-slate-50">
          <div className="w-10 h-1 rounded-full bg-slate-300" />
        </div>
        <div className="flex items-center justify-between border-b border-slate-200 px-4 sm:px-6 py-3.5 sm:py-4 bg-slate-50">
          <div className="flex items-center gap-2.5 min-w-0">
            <FileText className="h-5 w-5 text-indigo-600 shrink-0" />
            <div className="min-w-0">
              <h2 className="text-base sm:text-lg font-semibold text-slate-900 truncate">
                Monthly Salary Payslip — #{employee.employeeId}
              </h2>
              <p className="text-xs text-slate-500 truncate">{fileName}</p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-lg text-slate-400 hover:bg-slate-200/60 hover:text-slate-600 shrink-0"
            aria-label="Close payslip modal"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="border-b border-slate-200 px-4 sm:px-6 py-3 bg-white flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2.5">
          <div className="grid grid-cols-2 sm:inline-flex rounded-lg border border-slate-200 p-0.5 bg-slate-100">
            <button
              type="button"
              onClick={() => setViewMode('formatted')}
              className={`min-h-[40px] sm:min-h-[32px] px-3 py-1 text-xs font-medium rounded-md transition whitespace-nowrap ${
                viewMode === 'formatted'
                  ? 'bg-white text-slate-900 shadow-sm'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              Structured View
            </button>
            <button
              type="button"
              onClick={() => setViewMode('raw')}
              className={`min-h-[40px] sm:min-h-[32px] px-3 py-1 text-xs font-medium rounded-md transition whitespace-nowrap ${
                viewMode === 'raw'
                  ? 'bg-white text-slate-900 shadow-sm'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              Console / .txt
            </button>
          </div>

          <div className={readOnly ? 'flex items-center gap-2' : 'grid grid-cols-2 sm:flex items-center gap-2'}>
            {!readOnly && (
              <button
                type="button"
                onClick={handleSaveToDisk}
                disabled={saving}
                className="min-h-[44px] sm:min-h-[34px] inline-flex items-center justify-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50 whitespace-nowrap"
              >
                <Save className="h-3.5 w-3.5 shrink-0" />
                {saving ? 'Saving...' : 'Save to payslips/'}
              </button>
            )}
            <a
              href={`/api/employees/${employee.employeeId}/payslip/download`}
              download={fileName}
              className="w-full sm:w-auto min-h-[44px] sm:min-h-[34px] inline-flex items-center justify-center gap-1.5 rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-indigo-700 whitespace-nowrap"
            >
              <Download className="h-3.5 w-3.5 shrink-0" />
              Download .txt
            </a>
          </div>
        </div>

        {saveMessage && (
          <div className="flex items-center gap-2 bg-emerald-50 border-b border-emerald-200 px-4 sm:px-6 py-2 text-xs text-emerald-800">
            <CheckCircle2 className="h-4 w-4 shrink-0" />
            <span className="break-words">{saveMessage}</span>
          </div>
        )}

        <div className="p-4 sm:p-6 overflow-y-auto flex-1">
          {viewMode === 'raw' ? (
            <pre className="rounded-lg bg-slate-900 text-slate-100 p-3 sm:p-4 text-[11px] sm:text-xs leading-relaxed font-mono overflow-x-auto">
              {text}
            </pre>
          ) : (
            <div className="space-y-4 sm:space-y-5">
              <div className="rounded-lg border border-slate-200 bg-slate-50 p-4">
                <div className="text-center border-b border-slate-200 pb-3 mb-3">
                  <div className="text-sm font-bold text-slate-900">
                    {employee.organization}
                  </div>
                  <div className="text-xs text-slate-500">
                    Employee Payroll System · Monthly Salary Payslip
                  </div>
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-y-2 gap-x-4 text-xs">
                  <div>
                    <span className="text-slate-500">Organization:</span>{' '}
                    <span className="font-semibold text-slate-900">{employee.organization}</span>
                  </div>
                  <div>
                    <span className="text-slate-500">Employee ID:</span>{' '}
                    <span className="font-semibold font-mono tabular-nums text-slate-900">
                      {employee.employeeId}
                    </span>
                  </div>
                  <div>
                    <span className="text-slate-500">Name:</span>{' '}
                    <span className="font-semibold text-slate-900">{employee.name}</span>
                  </div>
                  <div>
                    <span className="text-slate-500">Department:</span>{' '}
                    <span className="font-medium text-slate-800">
                      {employee.department} ({DEPARTMENT_LABELS[employee.department]})
                    </span>
                  </div>
                  <div>
                    <span className="text-slate-500">Designation:</span>{' '}
                    <span className="font-medium text-slate-800">
                      {DESIGNATION_LABELS[employee.designation]}
                    </span>
                  </div>
                  <div>
                    <span className="text-slate-500">Category:</span>{' '}
                    <span className="font-medium text-slate-800">
                      {EMPLOYEE_TYPE_LABELS[employee.employeeType]}
                    </span>
                  </div>
                  <div>
                    <span className="text-slate-500">Joining Date:</span>{' '}
                    <span className="font-medium font-mono tabular-nums text-slate-800">
                      {employee.joiningDate}
                    </span>
                  </div>
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div className="rounded-lg border border-slate-200 overflow-hidden">
                  <div className="bg-emerald-50 border-b border-slate-200 px-4 py-2 text-xs font-semibold text-emerald-900">
                    Earnings (INR)
                  </div>
                  <div className="p-4 space-y-2 text-sm">
                    <div className="flex justify-between gap-2">
                      <span className="text-slate-600">Basic Salary / Stipend</span>
                      <span className="font-mono font-medium tabular-nums shrink-0">
                        {breakdown.basicPay.toFixed(2)}
                      </span>
                    </div>
                    <div className="flex justify-between gap-2">
                      <span className="text-slate-600">HRA (20%)</span>
                      <span className="font-mono font-medium tabular-nums shrink-0">
                        {breakdown.hra.toFixed(2)}
                      </span>
                    </div>
                    <div className="flex justify-between gap-2">
                      <span className="text-slate-600">DA (10%)</span>
                      <span className="font-mono font-medium tabular-nums shrink-0">
                        {breakdown.da.toFixed(2)}
                      </span>
                    </div>
                    {employee.employeeType === EmployeeType.MANAGER && (
                      <>
                        <div className="flex justify-between gap-2">
                          <span className="text-slate-600">Management Allowance</span>
                          <span className="font-mono font-medium tabular-nums shrink-0">
                            {breakdown.managementAllowance.toFixed(2)}
                          </span>
                        </div>
                        <div className="flex justify-between gap-2">
                          <span className="text-slate-600">Performance Bonus</span>
                          <span className="font-mono font-medium tabular-nums shrink-0">
                            {breakdown.performanceBonus.toFixed(2)}
                          </span>
                        </div>
                      </>
                    )}
                    <div className="flex justify-between gap-2 border-t border-slate-200 pt-2 font-semibold text-slate-900">
                      <span>Gross Salary</span>
                      <span className="font-mono tabular-nums shrink-0">
                        {breakdown.grossSalary.toFixed(2)}
                      </span>
                    </div>
                  </div>
                </div>

                <div className="rounded-lg border border-slate-200 overflow-hidden">
                  <div className="bg-rose-50 border-b border-slate-200 px-4 py-2 text-xs font-semibold text-rose-900">
                    Deductions (INR)
                  </div>
                  <div className="p-4 space-y-2 text-sm">
                    <div className="flex justify-between gap-2">
                      <span className="text-slate-600">Provident Fund (12%)</span>
                      <span className="font-mono font-medium tabular-nums shrink-0">
                        {breakdown.pfDeduction.toFixed(2)}
                      </span>
                    </div>
                    <div className="flex justify-between gap-2">
                      <span className="text-slate-600">Professional Tax (Flat Slab)</span>
                      <span className="font-mono font-medium tabular-nums shrink-0">
                        {breakdown.professionalTax.toFixed(2)}
                      </span>
                    </div>
                    <div className="flex justify-between gap-2">
                      <span className="text-slate-600">Income Tax (Monthly Slab)</span>
                      <span className="font-mono font-medium tabular-nums shrink-0">
                        {breakdown.incomeTax.toFixed(2)}
                      </span>
                    </div>
                    {breakdown.totalUnpaidLeaveDays > 0 && (
                      <div className="flex justify-between gap-2 text-rose-700">
                        <span>
                          Unpaid Leave ({breakdown.totalUnpaidLeaveDays}d ×{' '}
                          {breakdown.dailyRate.toFixed(2)})
                        </span>
                        <span className="font-mono font-medium tabular-nums shrink-0">
                          {breakdown.leaveDeduction.toFixed(2)}
                        </span>
                      </div>
                    )}
                    {breakdown.loanDeductions.map((item) => (
                      <div key={item.loanId} className="flex justify-between gap-2 text-rose-700">
                        <span className="truncate">
                          Loan: {item.label}
                          {item.annualInterestRate > 0 ? ` (${item.annualInterestRate}%)` : ''}
                          {item.capped ? ' · Capped' : ''}
                        </span>
                        <span className="font-mono font-medium tabular-nums shrink-0">
                          {item.appliedAmount.toFixed(2)}
                        </span>
                      </div>
                    ))}
                    <div className="flex justify-between gap-2 border-t border-slate-200 pt-2 font-semibold text-slate-900">
                      <span>Total Deductions</span>
                      <span className="font-mono tabular-nums shrink-0">
                        {breakdown.totalDeductions.toFixed(2)}
                      </span>
                    </div>
                  </div>
                </div>
              </div>

              <div className="rounded-lg border border-slate-200 bg-slate-50 px-4 py-3 flex flex-wrap items-center justify-between gap-2 text-xs text-slate-700">
                <span className="font-semibold text-slate-800">Leave Summary</span>
                <div className="flex flex-wrap items-center gap-x-2 gap-y-1 font-mono tabular-nums">
                  <span>
                    Paid {breakdown.paidLeaveTaken}/{breakdown.paidLeaveAllowance}
                  </span>
                  <span aria-hidden="true" className="text-slate-400">·</span>
                  <span>
                    Sick {breakdown.sickLeaveTaken}/{breakdown.sickLeaveAllowance}
                  </span>
                  <span aria-hidden="true" className="text-slate-400">·</span>
                  <span className={breakdown.totalUnpaidLeaveDays > 0 ? 'text-rose-700 font-semibold' : ''}>
                    Unpaid {breakdown.totalUnpaidLeaveDays}
                    {breakdown.excessUnpaidDays > 0 ? ` (${breakdown.excessUnpaidDays} overflow)` : ''}
                  </span>
                </div>
              </div>

              {breakdown.activeLoanCount > 0 && (
                <div className="rounded-lg border border-slate-200 bg-slate-50 px-4 py-3 space-y-1 text-xs text-slate-700">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="font-semibold text-slate-800">Loan Summary</span>
                    <div className="flex flex-wrap items-center gap-x-2 gap-y-1 font-mono tabular-nums">
                      <span>{breakdown.activeLoanCount} active</span>
                      <span aria-hidden="true" className="text-slate-400">·</span>
                      <span className="text-rose-700 font-semibold">
                        EMI INR {breakdown.loanDeduction.toFixed(2)}
                      </span>
                      <span aria-hidden="true" className="text-slate-400">·</span>
                      <span>
                        Bal. After INR {breakdown.projectedRemainingLoanBalance.toFixed(2)}
                      </span>
                    </div>
                  </div>
                  {breakdown.loanCapped && (
                    <div className="text-rose-700 font-medium">
                      Capped at remaining net pay — shortfall of INR{' '}
                      {breakdown.loanShortfall.toFixed(2)} deferred.
                    </div>
                  )}
                </div>
              )}

              <div className="rounded-lg bg-indigo-600 text-white px-4 sm:px-5 py-3.5 flex flex-wrap items-center justify-between gap-2">
                <div>
                  <div className="text-xs font-medium text-indigo-100">
                    Net Payable Salary
                  </div>
                  <div className="text-[11px] text-indigo-200">
                    Academic demonstration calculation using simplified rates
                  </div>
                </div>
                <div className="text-lg sm:text-xl font-bold font-mono tabular-nums">
                  INR {breakdown.netSalary.toFixed(2)}
                </div>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
