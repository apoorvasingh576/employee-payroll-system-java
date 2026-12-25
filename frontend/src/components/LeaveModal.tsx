import { useEffect, useMemo, useState } from 'react';
import { AlertCircle, CalendarDays, ChevronDown, ChevronUp, Info, X } from 'lucide-react';
import { apiFetch } from '../lib/api';
import { calculateSalaryBreakdown } from '../payroll/config';
import { EmployeeRecord, getDefaultLeaveDetails } from '../payroll/types';

interface LeaveModalProps {
  employee: EmployeeRecord | null;
  onClose: () => void;
  onSuccess: (message: string) => void;
}

function toSafeDays(value: string): number {
  const num = Number(value);
  return Number.isFinite(num) && num >= 0 ? num : 0;
}

export function LeaveModal({ employee, onClose, onSuccess }: LeaveModalProps) {
  const [paidLeaveTaken, setPaidLeaveTaken] = useState('0');
  const [sickLeaveTaken, setSickLeaveTaken] = useState('0');
  const [unpaidLeaveTaken, setUnpaidLeaveTaken] = useState('0');
  const [paidLeaveAllowance, setPaidLeaveAllowance] = useState('2');
  const [sickLeaveAllowance, setSickLeaveAllowance] = useState('1');
  const [showAllowances, setShowAllowances] = useState(false);

  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!employee) return;
    const defaults = getDefaultLeaveDetails(employee.employeeType);
    const leave = employee.leave ?? defaults;
    setPaidLeaveTaken(String(leave.paidLeaveTaken));
    setSickLeaveTaken(String(leave.sickLeaveTaken));
    setUnpaidLeaveTaken(String(leave.unpaidLeaveTaken));
    setPaidLeaveAllowance(String(leave.paidLeaveAllowance));
    setSickLeaveAllowance(String(leave.sickLeaveAllowance));
    setShowAllowances(false);
    setError(null);
  }, [employee]);

  const preview = useMemo(() => {
    if (!employee) return null;
    const previewEmployee: EmployeeRecord = {
      ...employee,
      leave: {
        paidLeaveAllowance: toSafeDays(paidLeaveAllowance),
        sickLeaveAllowance: toSafeDays(sickLeaveAllowance),
        paidLeaveTaken: toSafeDays(paidLeaveTaken),
        sickLeaveTaken: toSafeDays(sickLeaveTaken),
        unpaidLeaveTaken: toSafeDays(unpaidLeaveTaken),
      },
    };
    return calculateSalaryBreakdown(previewEmployee);
  }, [
    employee,
    paidLeaveAllowance,
    sickLeaveAllowance,
    paidLeaveTaken,
    sickLeaveTaken,
    unpaidLeaveTaken,
  ]);

  if (!employee || !preview) return null;

  const totalTaken =
    toSafeDays(paidLeaveTaken) + toSafeDays(sickLeaveTaken) + toSafeDays(unpaidLeaveTaken);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!employee) return;
    setError(null);

    const payload = {
      paidLeaveAllowance: Number(paidLeaveAllowance),
      sickLeaveAllowance: Number(sickLeaveAllowance),
      paidLeaveTaken: Number(paidLeaveTaken),
      sickLeaveTaken: Number(sickLeaveTaken),
      unpaidLeaveTaken: Number(unpaidLeaveTaken),
    };

    if (totalTaken > 31) {
      setError(`Total leave taken (${totalTaken} days) cannot exceed 31 days in a month.`);
      return;
    }

    setSubmitting(true);
    try {
      const res = await apiFetch(`/api/employees/${employee.employeeId}/leave`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload),
      });
      const data = await res.json();
      if (!res.ok) {
        setError(data.error || 'Could not update leave details.');
        return;
      }
      const revisedNet = data.breakdown?.netSalary?.toFixed(2) ?? '0.00';
      const unpaid = data.breakdown?.totalUnpaidLeaveDays ?? 0;
      onSuccess(
        `Updated leave for ${employee.name} (ID: ${employee.employeeId}, Unpaid: ${unpaid}d, Revised Net Salary: INR ${revisedNet}).`
      );
      onClose();
    } catch {
      setError('Network error while saving leave details.');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-slate-900/50 p-0 sm:p-4">
      <div className="w-full sm:max-w-lg rounded-t-2xl sm:rounded-xl bg-white shadow-xl border border-slate-200 overflow-hidden flex flex-col max-h-[92vh] sm:max-h-[90vh]">
        <div className="sm:hidden pt-2.5 pb-1 flex justify-center bg-slate-50">
          <div className="w-10 h-1 rounded-full bg-slate-300" />
        </div>
        <div className="flex items-center justify-between border-b border-slate-200 px-4 sm:px-6 py-3.5 sm:py-4 bg-slate-50">
          <div className="flex items-center gap-2.5 min-w-0">
            <CalendarDays className="h-5 w-5 text-indigo-600 shrink-0" />
            <div className="min-w-0">
              <h2 className="text-base sm:text-lg font-semibold text-slate-900 truncate">
                Add / Update Leave — {employee.name}
              </h2>
              <p className="text-xs text-slate-500 truncate">
                Employee #{employee.employeeId} · Monthly leave &amp; payroll impact
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-lg text-slate-400 hover:bg-slate-200/60 hover:text-slate-600 shrink-0"
            aria-label="Close leave modal"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-4 sm:p-6 space-y-4 overflow-y-auto flex-1">
          <div className="rounded-lg border border-slate-200 bg-slate-50 px-3.5 py-3 text-xs text-slate-600 space-y-1.5">
            <div className="flex items-center gap-1.5 font-semibold text-slate-800">
              <Info className="h-3.5 w-3.5 text-indigo-600 shrink-0" />
              <span>Leave types you can add</span>
            </div>
            <p>
              <span className="font-medium text-slate-800">Paid Leave:</span> Full pay up to
              allowance ({paidLeaveAllowance || 0}d/month).
            </p>
            <p>
              <span className="font-medium text-slate-800">Sick Leave:</span> Medical time off
              with full pay up to allowance ({sickLeaveAllowance || 0}d/month).
            </p>
            <p>
              <span className="font-medium text-slate-800">Unpaid Leave:</span> Loss of pay at{' '}
              <span className="font-mono tabular-nums">Gross ÷ 30</span> per day. Days over
              Paid or Sick allowance automatically count as unpaid.
            </p>
          </div>

          {error && (
            <div className="flex items-start gap-2.5 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
              <AlertCircle className="h-4 w-4 mt-0.5 shrink-0" />
              <span>{error}</span>
            </div>
          )}

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div>
              <label
                htmlFor="paid-leave-taken"
                className="block text-xs font-medium text-slate-700 mb-1"
              >
                Paid Leave Taken
              </label>
              <input
                id="paid-leave-taken"
                type="number"
                inputMode="decimal"
                step="0.5"
                min="0"
                max="31"
                value={paidLeaveTaken}
                onChange={(e) => setPaidLeaveTaken(e.target.value)}
                required
                className="w-full min-h-[44px] rounded-lg border border-slate-300 px-3 py-2 text-base sm:text-sm font-mono tabular-nums focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
              />
              <span className="block text-[11px] text-slate-500 mt-1 font-mono tabular-nums">
                Limit: {paidLeaveAllowance || 0}d
              </span>
            </div>

            <div>
              <label
                htmlFor="sick-leave-taken"
                className="block text-xs font-medium text-slate-700 mb-1"
              >
                Sick Leave Taken
              </label>
              <input
                id="sick-leave-taken"
                type="number"
                inputMode="decimal"
                step="0.5"
                min="0"
                max="31"
                value={sickLeaveTaken}
                onChange={(e) => setSickLeaveTaken(e.target.value)}
                required
                className="w-full min-h-[44px] rounded-lg border border-slate-300 px-3 py-2 text-base sm:text-sm font-mono tabular-nums focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
              />
              <span className="block text-[11px] text-slate-500 mt-1 font-mono tabular-nums">
                Limit: {sickLeaveAllowance || 0}d
              </span>
            </div>

            <div>
              <label
                htmlFor="unpaid-leave-taken"
                className="block text-xs font-medium text-slate-700 mb-1"
              >
                Unpaid Leave Taken
              </label>
              <input
                id="unpaid-leave-taken"
                type="number"
                inputMode="decimal"
                step="0.5"
                min="0"
                max="31"
                value={unpaidLeaveTaken}
                onChange={(e) => setUnpaidLeaveTaken(e.target.value)}
                required
                className="w-full min-h-[44px] rounded-lg border border-slate-300 px-3 py-2 text-base sm:text-sm font-mono tabular-nums focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
              />
              <span className="block text-[11px] text-slate-500 mt-1 font-mono tabular-nums">
                Direct loss of pay
              </span>
            </div>
          </div>

          <div>
            <button
              type="button"
              onClick={() => setShowAllowances((prev) => !prev)}
              className="min-h-[36px] inline-flex items-center gap-1.5 text-xs font-medium text-indigo-600 hover:text-indigo-800"
            >
              {showAllowances ? (
                <>
                  Hide monthly leave allowances <ChevronUp className="h-3.5 w-3.5" />
                </>
              ) : (
                <>
                  Edit monthly leave allowances <ChevronDown className="h-3.5 w-3.5" />
                </>
              )}
            </button>

            {showAllowances && (
              <div className="mt-2 grid grid-cols-2 gap-3 rounded-lg border border-slate-200 bg-slate-50 p-3">
                <div>
                  <label
                    htmlFor="paid-leave-allowance"
                    className="block text-xs font-medium text-slate-700 mb-1"
                  >
                    Paid Allowance (days)
                  </label>
                  <input
                    id="paid-leave-allowance"
                    type="number"
                    inputMode="decimal"
                    step="0.5"
                    min="0"
                    max="31"
                    value={paidLeaveAllowance}
                    onChange={(e) => setPaidLeaveAllowance(e.target.value)}
                    required
                    className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 py-2 text-base sm:text-sm font-mono tabular-nums focus:border-indigo-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label
                    htmlFor="sick-leave-allowance"
                    className="block text-xs font-medium text-slate-700 mb-1"
                  >
                    Sick Allowance (days)
                  </label>
                  <input
                    id="sick-leave-allowance"
                    type="number"
                    inputMode="decimal"
                    step="0.5"
                    min="0"
                    max="31"
                    value={sickLeaveAllowance}
                    onChange={(e) => setSickLeaveAllowance(e.target.value)}
                    required
                    className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 py-2 text-base sm:text-sm font-mono tabular-nums focus:border-indigo-500 focus:outline-none"
                  />
                </div>
              </div>
            )}
          </div>

          <div className="rounded-lg border border-slate-200 bg-slate-50 p-4 space-y-2 text-xs">
            <div className="font-semibold text-slate-800">Live Payroll Impact</div>
            <div className="flex justify-between gap-2 text-slate-600">
              <span>Total Unpaid Days</span>
              <span className="font-mono tabular-nums font-medium text-slate-900">
                {preview.totalUnpaidLeaveDays} day(s)
                {preview.excessUnpaidDays > 0
                  ? ` (${preview.excessUnpaidDays} overflow)`
                  : ''}
              </span>
            </div>
            <div className="flex justify-between gap-2 text-slate-600">
              <span>Daily Rate (Gross ÷ 30)</span>
              <span className="font-mono tabular-nums font-medium text-slate-900">
                INR {preview.dailyRate.toFixed(2)}
              </span>
            </div>
            <div className="flex justify-between gap-2 text-slate-600">
              <span>Leave Deduction</span>
              <span
                className={`font-mono tabular-nums font-semibold ${
                  preview.leaveDeduction > 0 ? 'text-rose-700' : 'text-slate-900'
                }`}
              >
                INR {preview.leaveDeduction.toFixed(2)}
              </span>
            </div>
            <div className="flex justify-between gap-2 border-t border-slate-200 pt-2 text-sm font-semibold text-slate-900">
              <span>Revised Net Salary</span>
              <span className="font-mono tabular-nums text-indigo-700">
                INR {preview.netSalary.toFixed(2)}
              </span>
            </div>
          </div>

          <div className="grid grid-cols-2 sm:flex sm:items-center sm:justify-end gap-3 pt-2 border-t border-slate-200">
            <button
              type="button"
              onClick={onClose}
              className="min-h-[44px] rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="min-h-[44px] rounded-lg bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-700 disabled:opacity-50"
            >
              {submitting ? 'Saving...' : 'Save Leave'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
