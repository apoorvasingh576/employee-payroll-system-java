import { useEffect, useMemo, useState } from 'react';
import {
  AlertCircle,
  Banknote,
  CheckCircle2,
  Pause,
  Pencil,
  Play,
  Plus,
  Trash2,
  X,
} from 'lucide-react';
import { apiFetch } from '../lib/api';
import {
  calculateSalaryBreakdown,
  estimateLoanPayoffMonths,
  roundCurrency,
} from '../payroll/config';
import {
  EmployeeRecord,
  LOAN_STATUS_LABELS,
  LoanRecord,
  LoanStatus,
} from '../payroll/types';

interface LoansModalProps {
  employee: EmployeeRecord | null;
  readOnly?: boolean;
  onClose: () => void;
  onEmployeeUpdated: (updated: EmployeeRecord, message: string) => void;
}

function getTodayIso(): string {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(
    now.getDate()
  ).padStart(2, '0')}`;
}

export function LoansModal({ employee, readOnly = false, onClose, onEmployeeUpdated }: LoansModalProps) {
  const [showForm, setShowForm] = useState(false);
  const [editingLoanId, setEditingLoanId] = useState<string | null>(null);

  const [label, setLabel] = useState('');
  const [principal, setPrincipal] = useState('');
  const [annualInterestRate, setAnnualInterestRate] = useState('0');
  const [monthlyEmi, setMonthlyEmi] = useState('');
  const [remainingBalance, setRemainingBalance] = useState('');
  const [startDate, setStartDate] = useState(getTodayIso());

  const [confirmDeleteLoanId, setConfirmDeleteLoanId] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [localSuccess, setLocalSuccess] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!employee) return;
    const hasLoans = (employee.loans?.length ?? 0) > 0;
    setShowForm(!readOnly && !hasLoans);
    setEditingLoanId(null);
    setLabel('');
    setPrincipal('');
    setAnnualInterestRate('0');
    setMonthlyEmi('');
    setRemainingBalance('');
    setStartDate(getTodayIso());
    setConfirmDeleteLoanId(null);
    setLocalSuccess(null);
    setError(null);
  }, [employee?.employeeId]);

  const breakdown = useMemo(() => {
    if (!employee) return null;
    return calculateSalaryBreakdown(employee);
  }, [employee]);

  const draftPreview = useMemo(() => {
    const p = Number(principal);
    const bal = remainingBalance.trim() === '' ? p : Number(remainingBalance);
    const r = annualInterestRate.trim() === '' ? 0 : Number(annualInterestRate);
    const emi = Number(monthlyEmi);
    if (!Number.isFinite(bal) || bal <= 0 || !Number.isFinite(emi) || emi <= 0 || !Number.isFinite(r) || r < 0) {
      return null;
    }
    const monthlyInterest = roundCurrency((bal * (r / 100)) / 12);
    const coversInterest = r === 0 || emi > monthlyInterest;
    const principalFirst = coversInterest
      ? roundCurrency(Math.min(bal, emi - monthlyInterest))
      : 0;
    const payoffMonths = estimateLoanPayoffMonths(bal, r, emi);
    return {
      monthlyInterest,
      principalFirst,
      coversInterest,
      payoffMonths,
    };
  }, [principal, remainingBalance, annualInterestRate, monthlyEmi]);

  if (!employee || !breakdown) return null;

  const loans = employee.loans ?? [];
  const activeLoans = loans.filter(
    (l) => l.status === LoanStatus.ACTIVE && l.remainingBalance > 0
  );
  const preLoanNet = roundCurrency(breakdown.netSalary + breakdown.loanDeduction);
  const canPostAll = breakdown.loanDeductions.some((d) => d.appliedAmount > 0);

  function openAddForm() {
    setEditingLoanId(null);
    setLabel('');
    setPrincipal('');
    setAnnualInterestRate('0');
    setMonthlyEmi('');
    setRemainingBalance('');
    setStartDate(getTodayIso());
    setError(null);
    setLocalSuccess(null);
    setShowForm(true);
  }

  function openEditForm(loan: LoanRecord) {
    setEditingLoanId(loan.id);
    setLabel(loan.label);
    setPrincipal(String(loan.principal));
    setAnnualInterestRate(String(loan.annualInterestRate));
    setMonthlyEmi(String(loan.monthlyEmi));
    setRemainingBalance(String(loan.remainingBalance));
    setStartDate(loan.startDate);
    setError(null);
    setLocalSuccess(null);
    setShowForm(true);
  }

  function cancelForm() {
    setShowForm(false);
    setEditingLoanId(null);
    setError(null);
  }

  async function handleSaveLoan(e: React.FormEvent) {
    e.preventDefault();
    if (!employee) return;
    setError(null);
    setLocalSuccess(null);
    setSubmitting(true);

    try {
      const payload = {
        label: label.trim(),
        principal: Number(principal),
        annualInterestRate: annualInterestRate.trim() === '' ? 0 : Number(annualInterestRate),
        monthlyEmi: Number(monthlyEmi),
        remainingBalance:
          remainingBalance.trim() === '' ? Number(principal) : Number(remainingBalance),
        startDate,
      };

      const url = editingLoanId
        ? `/api/employees/${employee.employeeId}/loans/${encodeURIComponent(editingLoanId)}`
        : `/api/employees/${employee.employeeId}/loans`;
      const method = editingLoanId ? 'PATCH' : 'POST';

      const res = await apiFetch(url, {
        method,
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload),
      });
      const data = await res.json();
      if (!res.ok) {
        setError(data.error || 'Could not save loan.');
        return;
      }

      const msg = editingLoanId
        ? `Updated loan "${payload.label}" for ${employee.name}.`
        : `Added loan "${payload.label}" (EMI: INR ${payload.monthlyEmi.toFixed(2)}/mo) for ${employee.name}.`;

      setLocalSuccess(msg);
      setShowForm(false);
      setEditingLoanId(null);
      onEmployeeUpdated(data.employee, msg);
    } catch {
      setError('Network error while saving loan.');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleToggleStatus(loan: LoanRecord) {
    if (!employee || loan.status === LoanStatus.PAID_OFF) return;
    setError(null);
    setLocalSuccess(null);
    setSubmitting(true);
    const nextStatus = loan.status === LoanStatus.ACTIVE ? LoanStatus.PAUSED : LoanStatus.ACTIVE;

    try {
      const res = await apiFetch(
        `/api/employees/${employee.employeeId}/loans/${encodeURIComponent(loan.id)}`,
        {
          method: 'PATCH',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ status: nextStatus }),
        }
      );
      const data = await res.json();
      if (!res.ok) {
        setError(data.error || 'Could not update loan status.');
        return;
      }
      const msg =
        nextStatus === LoanStatus.PAUSED
          ? `Paused loan "${loan.label}" for ${employee.name}.`
          : `Resumed loan "${loan.label}" for ${employee.name}.`;
      setLocalSuccess(msg);
      onEmployeeUpdated(data.employee, msg);
    } catch {
      setError('Network error while updating loan status.');
    } finally {
      setSubmitting(false);
    }
  }

  async function handlePostSingleEmi(loan: LoanRecord) {
    if (!employee) return;
    setError(null);
    setLocalSuccess(null);
    setSubmitting(true);
    try {
      const res = await apiFetch(
        `/api/employees/${employee.employeeId}/loans/${encodeURIComponent(loan.id)}/post`,
        { method: 'POST' }
      );
      const data = await res.json();
      if (!res.ok) {
        setError(data.error || 'Could not post monthly EMI.');
        return;
      }
      const msg = data.paidOff
        ? `Posted final EMI of INR ${data.postedAmount.toFixed(2)} — "${data.loanLabel}" is now Paid Off.`
        : `Posted EMI of INR ${data.postedAmount.toFixed(2)} for "${data.loanLabel}".`;
      setLocalSuccess(msg);
      onEmployeeUpdated(data.employee, msg);
    } catch {
      setError('Network error while posting EMI.');
    } finally {
      setSubmitting(false);
    }
  }

  async function handlePostAllEmis() {
    if (!employee) return;
    setError(null);
    setLocalSuccess(null);
    setSubmitting(true);
    try {
      const res = await apiFetch(`/api/employees/${employee.employeeId}/loans/post-all`, {
        method: 'POST',
      });
      const data = await res.json();
      if (!res.ok) {
        setError(data.error || 'Could not post active loan EMIs.');
        return;
      }
      const msg = `Posted ${data.postedCount} active loan EMI(s) totaling INR ${data.postedTotal.toFixed(2)} for ${employee.name}.`;
      setLocalSuccess(msg);
      onEmployeeUpdated(data.employee, msg);
    } catch {
      setError('Network error while posting active loan EMIs.');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDeleteLoan(loan: LoanRecord) {
    if (!employee) return;
    setError(null);
    setLocalSuccess(null);
    setSubmitting(true);
    try {
      const res = await apiFetch(
        `/api/employees/${employee.employeeId}/loans/${encodeURIComponent(loan.id)}`,
        { method: 'DELETE' }
      );
      const data = await res.json();
      if (!res.ok) {
        setError(data.error || 'Could not delete loan.');
        return;
      }
      setConfirmDeleteLoanId(null);
      const msg = `Deleted loan "${loan.label}" from ${employee.name}.`;
      setLocalSuccess(msg);
      onEmployeeUpdated(data.employee, msg);
    } catch {
      setError('Network error while deleting loan.');
    } finally {
      setSubmitting(false);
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
            <Banknote className="h-5 w-5 text-indigo-600 shrink-0" />
            <div className="min-w-0">
              <h2 className="text-base sm:text-lg font-semibold text-slate-900 truncate">
                Loans &amp; EMI Deductions — {employee.name}
              </h2>
              <p className="text-xs text-slate-500 truncate">
                Employee #{employee.employeeId} · {activeLoans.length} active · Active Bal. INR{' '}
                {breakdown.totalRemainingLoanBalance.toFixed(2)}
                {(() => {
                  const paused = loans.filter((l) => l.status === LoanStatus.PAUSED && l.remainingBalance > 0);
                  if (paused.length === 0) return '';
                  const pausedBal = paused.reduce((sum, l) => sum + l.remainingBalance, 0);
                  return ` · ${paused.length} paused (INR ${pausedBal.toFixed(2)})`;
                })()}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-lg text-slate-400 hover:bg-slate-200/60 hover:text-slate-600 shrink-0"
            aria-label="Close loans modal"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="p-4 sm:p-6 space-y-4 overflow-y-auto flex-1">
          {error && (
            <div className="flex items-start gap-2.5 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
              <AlertCircle className="h-4 w-4 mt-0.5 shrink-0" />
              <span>{error}</span>
            </div>
          )}

          {localSuccess && (
            <div className="flex items-start gap-2.5 rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">
              <CheckCircle2 className="h-4 w-4 mt-0.5 shrink-0" />
              <span>{localSuccess}</span>
            </div>
          )}

          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="text-xs text-slate-500">
              {readOnly
                ? 'Read-only view — only admins can modify loans or post EMIs.'
                : 'Payslip deductions preview automatically. Post EMI to reduce loan balances.'}
            </div>
            {!readOnly && (
              <div className="flex items-center gap-2">
                {activeLoans.length > 1 && canPostAll && (
                  <button
                    type="button"
                    onClick={handlePostAllEmis}
                    disabled={submitting}
                    className="min-h-[40px] sm:min-h-[36px] inline-flex items-center gap-1.5 rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-1.5 text-xs font-medium text-emerald-800 hover:bg-emerald-100 disabled:opacity-50 whitespace-nowrap"
                  >
                    <CheckCircle2 className="h-3.5 w-3.5" />
                    Post All EMIs
                  </button>
                )}
                {!showForm && (
                  <button
                    type="button"
                    onClick={openAddForm}
                    className="min-h-[40px] sm:min-h-[36px] inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-indigo-700 whitespace-nowrap"
                  >
                    <Plus className="h-3.5 w-3.5" />
                    Add Loan
                  </button>
                )}
              </div>
            )}
          </div>

          {!readOnly && showForm && (
            <form
              onSubmit={handleSaveLoan}
              className="rounded-xl border border-indigo-200 bg-slate-50/70 p-4 space-y-3.5"
            >
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-semibold text-slate-900">
                  {editingLoanId ? 'Edit Loan' : 'Add New Loan'}
                </h3>
                {loans.length > 0 && (
                  <button
                    type="button"
                    onClick={cancelForm}
                    className="text-xs font-medium text-slate-500 hover:text-slate-700"
                  >
                    Cancel
                  </button>
                )}
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div className="sm:col-span-2">
                  <label
                    htmlFor="loan-label"
                    className="block text-xs font-medium text-slate-700 mb-1"
                  >
                    Loan Purpose / Name *
                  </label>
                  <input
                    id="loan-label"
                    type="text"
                    value={label}
                    onChange={(e) => setLabel(e.target.value)}
                    placeholder="e.g., Vehicle Loan, Salary Advance, Laptop Loan"
                    required
                    className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 py-2 text-base sm:text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
                  />
                </div>

                <div>
                  <label
                    htmlFor="loan-principal"
                    className="block text-xs font-medium text-slate-700 mb-1"
                  >
                    Loan Amount / Principal (INR) *
                  </label>
                  <input
                    id="loan-principal"
                    type="number"
                    inputMode="decimal"
                    step="0.01"
                    min="1"
                    value={principal}
                    onChange={(e) => {
                      setPrincipal(e.target.value);
                      if (!editingLoanId) {
                        setRemainingBalance(e.target.value);
                      }
                    }}
                    placeholder="e.g., 50000"
                    required
                    className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 py-2 text-base sm:text-sm font-mono tabular-nums focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
                  />
                </div>

                <div>
                  <label
                    htmlFor="loan-emi"
                    className="block text-xs font-medium text-slate-700 mb-1"
                  >
                    Fixed Monthly EMI (INR) *
                  </label>
                  <input
                    id="loan-emi"
                    type="number"
                    inputMode="decimal"
                    step="0.01"
                    min="1"
                    value={monthlyEmi}
                    onChange={(e) => setMonthlyEmi(e.target.value)}
                    placeholder="e.g., 5000"
                    required
                    className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 py-2 text-base sm:text-sm font-mono tabular-nums focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
                  />
                </div>

                <div>
                  <label
                    htmlFor="loan-interest"
                    className="block text-xs font-medium text-slate-700 mb-1"
                  >
                    Annual Interest Rate (%) — Optional
                  </label>
                  <input
                    id="loan-interest"
                    type="number"
                    inputMode="decimal"
                    step="0.1"
                    min="0"
                    max="60"
                    value={annualInterestRate}
                    onChange={(e) => setAnnualInterestRate(e.target.value)}
                    placeholder="0"
                    className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 py-2 text-base sm:text-sm font-mono tabular-nums focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
                  />
                  <span className="block text-[11px] text-slate-500 mt-1">
                    Leave at 0 for interest-free loan
                  </span>
                </div>

                <div>
                  <label
                    htmlFor="loan-start-date"
                    className="block text-xs font-medium text-slate-700 mb-1"
                  >
                    Start Date
                  </label>
                  <input
                    id="loan-start-date"
                    type="date"
                    value={startDate}
                    onChange={(e) => setStartDate(e.target.value)}
                    className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 py-2 text-base sm:text-sm font-mono tabular-nums focus:border-indigo-500 focus:outline-none"
                  />
                </div>

                {editingLoanId && (
                  <div className="sm:col-span-2">
                    <label
                      htmlFor="loan-balance"
                      className="block text-xs font-medium text-slate-700 mb-1"
                    >
                      Remaining Balance (INR)
                    </label>
                    <input
                      id="loan-balance"
                      type="number"
                      inputMode="decimal"
                      step="0.01"
                      min="0"
                      value={remainingBalance}
                      onChange={(e) => setRemainingBalance(e.target.value)}
                      required
                      className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 py-2 text-base sm:text-sm font-mono tabular-nums focus:border-indigo-500 focus:outline-none"
                    />
                  </div>
                )}
              </div>

              {draftPreview && (
                <div
                  className={`rounded-lg border px-3.5 py-2.5 text-xs space-y-1 ${
                    draftPreview.coversInterest
                      ? 'border-slate-200 bg-white text-slate-600'
                      : 'border-rose-200 bg-rose-50 text-rose-700'
                  }`}
                >
                  <div className="flex flex-wrap items-center justify-between gap-2 font-mono tabular-nums">
                    <span>
                      1st month interest: INR {draftPreview.monthlyInterest.toFixed(2)}
                    </span>
                    <span>
                      Principal paid: INR {draftPreview.principalFirst.toFixed(2)}
                    </span>
                  </div>
                  {draftPreview.coversInterest ? (
                    <div className="text-slate-500">
                      Estimated payoff:{' '}
                      <span className="font-mono font-medium text-slate-800 tabular-nums">
                        {draftPreview.payoffMonths !== null
                          ? `${draftPreview.payoffMonths} month(s)`
                          : '600+ months'}
                      </span>
                    </div>
                  ) : (
                    <div className="font-medium">
                      Warning: Monthly EMI does not cover this month&apos;s interest — balance will
                      not decrease.
                    </div>
                  )}
                </div>
              )}

              <div className="flex items-center justify-end gap-2 pt-1">
                {loans.length > 0 && (
                  <button
                    type="button"
                    onClick={cancelForm}
                    className="min-h-[40px] rounded-lg border border-slate-300 bg-white px-3.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
                  >
                    Cancel
                  </button>
                )}
                <button
                  type="submit"
                  disabled={submitting}
                  className="min-h-[40px] rounded-lg bg-indigo-600 px-4 py-1.5 text-xs font-medium text-white hover:bg-indigo-700 disabled:opacity-50"
                >
                  {submitting
                    ? 'Saving...'
                    : editingLoanId
                      ? 'Save Changes'
                      : 'Add Loan'}
                </button>
              </div>
            </form>
          )}

          {loans.length === 0 ? (
            <div className="rounded-xl border border-dashed border-slate-200 bg-slate-50 px-4 py-6 text-center text-sm text-slate-500">
              No loans recorded for {employee.name} yet.
            </div>
          ) : (
            <div className="space-y-3">
              {loans.map((loan) => {
                const paidAmount = Math.max(0, roundCurrency(loan.principal - loan.remainingBalance));
                const progressPct =
                  loan.principal > 0 ? Math.min(100, Math.round((paidAmount / loan.principal) * 100)) : 100;
                const dedItem = breakdown.loanDeductions.find((d) => d.loanId === loan.id);
                const payoffMonths =
                  loan.status === LoanStatus.ACTIVE && loan.remainingBalance > 0
                    ? estimateLoanPayoffMonths(
                        loan.remainingBalance,
                        loan.annualInterestRate,
                        loan.monthlyEmi
                      )
                    : null;

                return (
                  <div
                    key={loan.id}
                    className={`rounded-xl border p-4 space-y-3 ${
                      loan.status === LoanStatus.PAID_OFF
                        ? 'border-emerald-200 bg-emerald-50/30'
                        : loan.status === LoanStatus.PAUSED
                          ? 'border-slate-200 bg-slate-50/70'
                          : 'border-slate-200 bg-white'
                    }`}
                  >
                    <div className="flex items-start justify-between gap-3">
                      <div className="min-w-0">
                        <div className="flex flex-wrap items-center gap-x-2 gap-y-0.5">
                          <span className="font-semibold text-sm text-slate-900">
                            {loan.label}
                          </span>
                          <span
                            className={`text-xs font-medium ${
                              loan.status === LoanStatus.ACTIVE
                                ? 'text-indigo-700'
                                : loan.status === LoanStatus.PAID_OFF
                                  ? 'text-emerald-700'
                                  : 'text-slate-500'
                            }`}
                          >
                            {LOAN_STATUS_LABELS[loan.status]}
                          </span>
                        </div>
                        <div className="flex flex-wrap items-center gap-x-1.5 gap-y-0.5 text-xs text-slate-500 mt-0.5 font-mono tabular-nums">
                          <span>{loan.id}</span>
                          <span aria-hidden="true">·</span>
                          <span>
                            {loan.annualInterestRate > 0
                              ? `${loan.annualInterestRate}% p.a.`
                              : '0% interest-free'}
                          </span>
                          <span aria-hidden="true">·</span>
                          <span>Started {loan.startDate}</span>
                          {loan.paymentsCount > 0 && (
                            <>
                              <span aria-hidden="true">·</span>
                              <span>{loan.paymentsCount} paid</span>
                            </>
                          )}
                        </div>
                      </div>

                      <div className="text-right shrink-0">
                        <div className="text-[11px] text-slate-500">Remaining</div>
                        <div className="text-sm font-bold font-mono tabular-nums text-slate-900">
                          INR {loan.remainingBalance.toFixed(2)}
                        </div>
                      </div>
                    </div>

                    <div className="space-y-1">
                      <div className="h-1.5 w-full rounded-full bg-slate-200 overflow-hidden">
                        <div
                          className={`h-full transition-all ${
                            loan.status === LoanStatus.PAID_OFF
                              ? 'bg-emerald-500'
                              : 'bg-indigo-600'
                          }`}
                          style={{ width: `${progressPct}%` }}
                        />
                      </div>
                      <div className="flex flex-wrap items-center justify-between gap-2 text-[11px] font-mono tabular-nums text-slate-500">
                        <span>
                          Paid INR {paidAmount.toFixed(2)} of {loan.principal.toFixed(2)} ({progressPct}%)
                        </span>
                        <span>
                          EMI: INR {loan.monthlyEmi.toFixed(2)}/mo
                          {payoffMonths !== null ? ` · ~${payoffMonths} mo left` : ''}
                        </span>
                      </div>
                    </div>

                    {dedItem && (
                      <div
                        className={`rounded-lg px-3 py-2 text-xs flex flex-wrap items-center justify-between gap-2 font-mono tabular-nums ${
                          dedItem.capped
                            ? 'bg-rose-50 text-rose-700 border border-rose-200'
                            : 'bg-slate-50 text-slate-600'
                        }`}
                      >
                        <span>
                          This month: INR {dedItem.appliedAmount.toFixed(2)} (Int{' '}
                          {dedItem.interestPortion.toFixed(2)} + Prin{' '}
                          {dedItem.principalPortion.toFixed(2)})
                        </span>
                        <span>
                          {dedItem.capped
                            ? `Capped · Shortfall INR ${dedItem.shortfallAmount.toFixed(2)}`
                            : `After: INR ${dedItem.projectedBalance.toFixed(2)}`}
                        </span>
                      </div>
                    )}

                    {!readOnly && (confirmDeleteLoanId === loan.id ? (
                      <div className="flex items-center justify-end gap-2 pt-1">
                        <button
                          type="button"
                          onClick={() => handleDeleteLoan(loan)}
                          disabled={submitting}
                          className="min-h-[38px] rounded-lg bg-red-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-red-700 disabled:opacity-50"
                        >
                          Confirm Delete
                        </button>
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteLoanId(null)}
                          className="min-h-[38px] rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
                        >
                          Cancel
                        </button>
                      </div>
                    ) : (
                      <div className="flex flex-wrap items-center gap-2 pt-0.5">
                        {loan.status === LoanStatus.ACTIVE && dedItem && (
                          <button
                            type="button"
                            onClick={() => handlePostSingleEmi(loan)}
                            disabled={submitting || dedItem.appliedAmount <= 0}
                            className="min-h-[38px] sm:min-h-[34px] inline-flex items-center gap-1.5 rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-1.5 text-xs font-medium text-emerald-800 hover:bg-emerald-100 disabled:opacity-50"
                          >
                            <CheckCircle2 className="h-3.5 w-3.5" />
                            Post EMI
                          </button>
                        )}
                        {loan.status !== LoanStatus.PAID_OFF && (
                          <button
                            type="button"
                            onClick={() => handleToggleStatus(loan)}
                            disabled={submitting}
                            className="min-h-[38px] sm:min-h-[34px] inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
                          >
                            {loan.status === LoanStatus.ACTIVE ? (
                              <>
                                <Pause className="h-3.5 w-3.5" />
                                Pause
                              </>
                            ) : (
                              <>
                                <Play className="h-3.5 w-3.5" />
                                Resume
                              </>
                            )}
                          </button>
                        )}
                        <button
                          type="button"
                          onClick={() => openEditForm(loan)}
                          disabled={submitting}
                          className="min-h-[38px] sm:min-h-[34px] inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
                        >
                          <Pencil className="h-3.5 w-3.5" />
                          Edit
                        </button>
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteLoanId(loan.id)}
                          disabled={submitting}
                          className="min-h-[38px] sm:min-h-[34px] inline-flex items-center gap-1.5 rounded-lg border border-rose-200 bg-rose-50/70 px-3 py-1.5 text-xs font-medium text-rose-700 hover:bg-rose-100 disabled:opacity-50"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                          Delete
                        </button>
                      </div>
                    ))}
                  </div>
                );
              })}
            </div>
          )}

          <div className="rounded-lg border border-slate-200 bg-slate-50 p-4 space-y-2 text-xs">
            <div className="font-semibold text-slate-800">Live Payroll Impact</div>
            <div className="flex justify-between gap-2 text-slate-600">
              <span>Pre-Loan Net Salary</span>
              <span className="font-mono tabular-nums font-medium text-slate-900">
                INR {preLoanNet.toFixed(2)}
              </span>
            </div>
            <div className="flex justify-between gap-2 text-slate-600">
              <span>Scheduled Monthly EMI ({breakdown.activeLoanCount} active)</span>
              <span className="font-mono tabular-nums font-medium text-slate-900">
                INR {breakdown.scheduledLoanDeduction.toFixed(2)}
              </span>
            </div>
            <div className="flex justify-between gap-2 text-slate-600">
              <span>Actual Loan Deduction</span>
              <span
                className={`font-mono tabular-nums font-semibold ${
                  breakdown.loanDeduction > 0 ? 'text-rose-700' : 'text-slate-900'
                }`}
              >
                INR {breakdown.loanDeduction.toFixed(2)}
              </span>
            </div>
            {breakdown.loanCapped && (
              <div className="rounded border border-rose-200 bg-rose-50 px-2.5 py-1.5 text-rose-700 font-medium">
                Capped at available net pay — INR {breakdown.loanShortfall.toFixed(2)} deferred so
                net salary does not go negative.
              </div>
            )}
            <div className="flex justify-between gap-2 border-t border-slate-200 pt-2 text-sm font-semibold text-slate-900">
              <span>Revised Net Salary</span>
              <span className="font-mono tabular-nums text-indigo-700">
                INR {breakdown.netSalary.toFixed(2)}
              </span>
            </div>
          </div>
        </div>

        <div className="border-t border-slate-200 px-4 sm:px-6 py-3 bg-slate-50 flex justify-end">
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] sm:min-h-[38px] rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-100"
          >
            Done
          </button>
        </div>
      </div>
    </div>
  );
}
