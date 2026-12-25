import { useEffect, useState } from 'react';
import { X, AlertCircle } from 'lucide-react';
import { apiFetch } from '../lib/api';
import {
  DEPARTMENT_LABELS,
  DESIGNATION_LABELS,
  Department,
  Designation,
  EMPLOYEE_TYPE_LABELS,
  EmployeeRecord,
  EmployeeType,
  getDefaultLeaveDetails,
} from '../payroll/types';

interface EmployeeFormModalProps {
  isOpen: boolean;
  mode: 'add' | 'edit';
  initialEmployee?: EmployeeRecord | null;
  existingOrganizations: string[];
  onClose: () => void;
  onSuccess: (message: string) => void;
}

function getTodayIso(): string {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(
    now.getDate()
  ).padStart(2, '0')}`;
}

export function EmployeeFormModal({
  isOpen,
  mode,
  initialEmployee,
  existingOrganizations,
  onClose,
  onSuccess,
}: EmployeeFormModalProps) {
  const [organization, setOrganization] = useState('');
  const [employeeId, setEmployeeId] = useState('');
  const [name, setName] = useState('');
  const [department, setDepartment] = useState<Department>(Department.CSE);
  const [designation, setDesignation] = useState<Designation>(Designation.SOFTWARE_ENGINEER);
  const [joiningDate, setJoiningDate] = useState(getTodayIso());
  const [employeeType, setEmployeeType] = useState<EmployeeType>(EmployeeType.FULL_TIME);

  const [basicSalary, setBasicSalary] = useState('');
  const [managementAllowance, setManagementAllowance] = useState('0');
  const [performanceBonus, setPerformanceBonus] = useState('0');
  const [hourlyRate, setHourlyRate] = useState('');
  const [hoursWorked, setHoursWorked] = useState('');
  const [monthlyStipend, setMonthlyStipend] = useState('');

  const [paidLeaveAllowance, setPaidLeaveAllowance] = useState('2');
  const [sickLeaveAllowance, setSickLeaveAllowance] = useState('1');
  const [paidLeaveTaken, setPaidLeaveTaken] = useState('0');
  const [sickLeaveTaken, setSickLeaveTaken] = useState('0');
  const [unpaidLeaveTaken, setUnpaidLeaveTaken] = useState('0');

  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!isOpen) return;
    setError(null);
    if (mode === 'edit' && initialEmployee) {
      setOrganization(initialEmployee.organization ?? '');
      setEmployeeId(String(initialEmployee.employeeId));
      setName(initialEmployee.name);
      setDepartment(initialEmployee.department);
      setDesignation(initialEmployee.designation);
      setJoiningDate(initialEmployee.joiningDate);
      setEmployeeType(initialEmployee.employeeType);

      if (initialEmployee.employeeType === EmployeeType.FULL_TIME) {
        setBasicSalary(String(initialEmployee.basicSalary));
      } else if (initialEmployee.employeeType === EmployeeType.MANAGER) {
        setBasicSalary(String(initialEmployee.basicSalary));
        setManagementAllowance(String(initialEmployee.managementAllowance));
        setPerformanceBonus(String(initialEmployee.performanceBonus));
      } else if (initialEmployee.employeeType === EmployeeType.PART_TIME) {
        setHourlyRate(String(initialEmployee.hourlyRate));
        setHoursWorked(String(initialEmployee.hoursWorked));
      } else if (initialEmployee.employeeType === EmployeeType.INTERN) {
        setMonthlyStipend(String(initialEmployee.monthlyStipend));
      }

      const leave = initialEmployee.leave ?? getDefaultLeaveDetails(initialEmployee.employeeType);
      setPaidLeaveAllowance(String(leave.paidLeaveAllowance));
      setSickLeaveAllowance(String(leave.sickLeaveAllowance));
      setPaidLeaveTaken(String(leave.paidLeaveTaken));
      setSickLeaveTaken(String(leave.sickLeaveTaken));
      setUnpaidLeaveTaken(String(leave.unpaidLeaveTaken));
    } else {
      setOrganization(existingOrganizations.length === 1 ? existingOrganizations[0] : '');
      setEmployeeId('');
      setName('');
      setDepartment(Department.CSE);
      setDesignation(Designation.SOFTWARE_ENGINEER);
      setJoiningDate(getTodayIso());
      setEmployeeType(EmployeeType.FULL_TIME);
      setBasicSalary('');
      setManagementAllowance('0');
      setPerformanceBonus('0');
      setHourlyRate('');
      setHoursWorked('');
      setMonthlyStipend('');

      const defaults = getDefaultLeaveDetails(EmployeeType.FULL_TIME);
      setPaidLeaveAllowance(String(defaults.paidLeaveAllowance));
      setSickLeaveAllowance(String(defaults.sickLeaveAllowance));
      setPaidLeaveTaken('0');
      setSickLeaveTaken('0');
      setUnpaidLeaveTaken('0');
    }
  }, [isOpen, mode, initialEmployee]);

  if (!isOpen) return null;

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setSubmitting(true);

    const payload: Record<string, unknown> = {
      organization: organization.trim(),
      employeeId: employeeId.trim(),
      name: name.trim(),
      department,
      designation,
      joiningDate,
      employeeType,
      leave: {
        paidLeaveAllowance: Number(paidLeaveAllowance || 0),
        sickLeaveAllowance: Number(sickLeaveAllowance || 0),
        paidLeaveTaken: Number(paidLeaveTaken || 0),
        sickLeaveTaken: Number(sickLeaveTaken || 0),
        unpaidLeaveTaken: Number(unpaidLeaveTaken || 0),
      },
    };

    if (employeeType === EmployeeType.FULL_TIME) {
      payload.basicSalary = Number(basicSalary);
    } else if (employeeType === EmployeeType.MANAGER) {
      payload.basicSalary = Number(basicSalary);
      payload.managementAllowance = Number(managementAllowance || 0);
      payload.performanceBonus = Number(performanceBonus || 0);
    } else if (employeeType === EmployeeType.PART_TIME) {
      payload.hourlyRate = Number(hourlyRate);
      payload.hoursWorked = Number(hoursWorked);
    } else if (employeeType === EmployeeType.INTERN) {
      payload.monthlyStipend = Number(monthlyStipend);
    }

    try {
      const url = mode === 'add' ? '/api/employees' : `/api/employees/${employeeId.trim()}`;
      const method = mode === 'add' ? 'POST' : 'PUT';
      const response = await apiFetch(url, {
        method,
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload),
      });
      const data = await response.json();

      if (!response.ok) {
        setError(data.error || 'Failed to save employee record.');
        return;
      }

      const net = data.breakdown?.netSalary?.toFixed(2) ?? '0.00';
      const actionLabel = mode === 'add' ? 'Added' : 'Updated';
      onSuccess(
        `${actionLabel} ${EMPLOYEE_TYPE_LABELS[data.employee.employeeType as EmployeeType]} (ID: ${
          data.employee.employeeId
        }, Name: ${data.employee.name}, Net Salary: INR ${net})`
      );
      onClose();
    } catch {
      setError('Network error while saving employee record.');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-slate-900/50 p-0 sm:p-4">
      <div className="w-full sm:max-w-xl rounded-t-2xl sm:rounded-xl bg-white shadow-xl border border-slate-200 overflow-hidden flex flex-col max-h-[92vh] sm:max-h-[90vh]">
        <div className="sm:hidden pt-2.5 pb-1 flex justify-center bg-slate-50">
          <div className="w-10 h-1 rounded-full bg-slate-300" />
        </div>
        <div className="flex items-center justify-between border-b border-slate-200 px-4 sm:px-6 py-3.5 sm:py-4 bg-slate-50">
          <div>
            <h2 className="text-base sm:text-lg font-semibold text-slate-900">
              {mode === 'add' ? 'Add New Employee' : `Update Employee #${employeeId}`}
            </h2>
            <p className="text-xs text-slate-500 mt-0.5">
              {mode === 'add'
                ? 'Validated against PayrollConfig and Validator rules'
                : 'Employee ID and category remain fixed for existing records'}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-lg text-slate-400 hover:bg-slate-200/60 hover:text-slate-600"
            aria-label="Close modal"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-4 sm:p-6 space-y-4 overflow-y-auto flex-1">
          {error && (
            <div className="flex items-start gap-2.5 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
              <AlertCircle className="h-4 w-4 mt-0.5 shrink-0" />
              <span>{error}</span>
            </div>
          )}

          <div>
            <label
              htmlFor="employee-organization"
              className="block text-xs font-medium text-slate-700 mb-1"
            >
              Organization
            </label>
            <input
              id="employee-organization"
              type="text"
              list="organization-options"
              value={organization}
              onChange={(e) => setOrganization(e.target.value)}
              placeholder="e.g. Vertex Labs"
              required
              autoFocus={mode === 'add'}
              className="w-full min-h-[44px] rounded-lg border border-slate-300 px-3 py-2 text-base sm:text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
            />
            {existingOrganizations.length > 0 && (
              <datalist id="organization-options">
                {existingOrganizations.map((org) => (
                  <option key={org} value={org} />
                ))}
              </datalist>
            )}
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">
                Employee ID (positive integer)
              </label>
              <input
                type="text"
                inputMode="numeric"
                value={employeeId}
                onChange={(e) => setEmployeeId(e.target.value)}
                disabled={mode === 'edit'}
                placeholder="e.g. 107"
                required
                className="w-full min-h-[44px] rounded-lg border border-slate-300 px-3 py-2 text-base sm:text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20 disabled:bg-slate-100 disabled:text-slate-500"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">
                Employee Category
              </label>
              <select
                value={employeeType}
                onChange={(e) => {
                  const nextType = e.target.value as EmployeeType;
                  setEmployeeType(nextType);
                  if (mode === 'add') {
                    const defaults = getDefaultLeaveDetails(nextType);
                    setPaidLeaveAllowance(String(defaults.paidLeaveAllowance));
                    setSickLeaveAllowance(String(defaults.sickLeaveAllowance));
                  }
                }}
                disabled={mode === 'edit'}
                className="w-full min-h-[44px] rounded-lg border border-slate-300 px-3 py-2 text-base sm:text-sm bg-white focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20 disabled:bg-slate-100 disabled:text-slate-500"
              >
                {Object.values(EmployeeType).map((type) => (
                  <option key={type} value={type}>
                    {EMPLOYEE_TYPE_LABELS[type]}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">
                Employee Name
              </label>
              <input
                type="text"
                value={name}
                onChange={(e) => setName(e.target.value)}
                placeholder="e.g. Ananya Deshmukh"
                required
                className="w-full min-h-[44px] rounded-lg border border-slate-300 px-3 py-2 text-base sm:text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">
                Joining Date (YYYY-MM-DD)
              </label>
              <input
                type="date"
                value={joiningDate}
                max={getTodayIso()}
                min="1970-01-01"
                onChange={(e) => setJoiningDate(e.target.value)}
                required
                className="w-full min-h-[44px] rounded-lg border border-slate-300 px-3 py-2 text-base sm:text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
              />
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">
                Department
              </label>
              <select
                value={department}
                onChange={(e) => setDepartment(e.target.value as Department)}
                className="w-full min-h-[44px] rounded-lg border border-slate-300 px-3 py-2 text-base sm:text-sm bg-white focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
              >
                {Object.values(Department).map((dept) => (
                  <option key={dept} value={dept}>
                    {dept} — {DEPARTMENT_LABELS[dept]}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">
                Designation
              </label>
              <select
                value={designation}
                onChange={(e) => setDesignation(e.target.value as Designation)}
                className="w-full min-h-[44px] rounded-lg border border-slate-300 px-3 py-2 text-base sm:text-sm bg-white focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
              >
                {Object.values(Designation).map((desig) => (
                  <option key={desig} value={desig}>
                    {DESIGNATION_LABELS[desig]}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="rounded-lg border border-slate-200 bg-slate-50 p-4 space-y-3">
            <h3 className="text-xs font-semibold text-slate-600">
              Compensation Inputs ({EMPLOYEE_TYPE_LABELS[employeeType]})
            </h3>

            {(employeeType === EmployeeType.FULL_TIME ||
              employeeType === EmployeeType.MANAGER) && (
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                <div className={employeeType === EmployeeType.FULL_TIME ? 'sm:col-span-3' : ''}>
                  <label className="block text-xs font-medium text-slate-700 mb-1">
                    Monthly Basic Salary (INR)
                  </label>
                  <input
                    type="number"
                    inputMode="decimal"
                    step="0.01"
                    min="0.01"
                    value={basicSalary}
                    onChange={(e) => setBasicSalary(e.target.value)}
                    placeholder="e.g. 40000"
                    required
                    className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 py-2 text-base sm:text-sm focus:border-indigo-500 focus:outline-none"
                  />
                </div>

                {employeeType === EmployeeType.MANAGER && (
                  <>
                    <div>
                      <label className="block text-xs font-medium text-slate-700 mb-1">
                        Management Allowance
                      </label>
                      <input
                        type="number"
                        inputMode="decimal"
                        step="0.01"
                        min="0"
                        value={managementAllowance}
                        onChange={(e) => setManagementAllowance(e.target.value)}
                        required
                        className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 py-2 text-base sm:text-sm focus:border-indigo-500 focus:outline-none"
                      />
                    </div>
                    <div>
                      <label className="block text-xs font-medium text-slate-700 mb-1">
                        Performance Bonus
                      </label>
                      <input
                        type="number"
                        inputMode="decimal"
                        step="0.01"
                        min="0"
                        value={performanceBonus}
                        onChange={(e) => setPerformanceBonus(e.target.value)}
                        required
                        className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 py-2 text-base sm:text-sm focus:border-indigo-500 focus:outline-none"
                      />
                    </div>
                  </>
                )}
              </div>
            )}

            {employeeType === EmployeeType.PART_TIME && (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-medium text-slate-700 mb-1">
                    Hourly Rate (INR)
                  </label>
                  <input
                    type="number"
                    inputMode="decimal"
                    step="0.01"
                    min="0.01"
                    value={hourlyRate}
                    onChange={(e) => setHourlyRate(e.target.value)}
                    placeholder="e.g. 300"
                    required
                    className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 py-2 text-base sm:text-sm focus:border-indigo-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-700 mb-1">
                    Hours Worked (1–744)
                  </label>
                  <input
                    type="number"
                    inputMode="decimal"
                    step="0.01"
                    min="1"
                    max="744"
                    value={hoursWorked}
                    onChange={(e) => setHoursWorked(e.target.value)}
                    placeholder="e.g. 80"
                    required
                    className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 py-2 text-base sm:text-sm focus:border-indigo-500 focus:outline-none"
                  />
                </div>
              </div>
            )}

            {employeeType === EmployeeType.INTERN && (
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">
                  Fixed Monthly Stipend (INR)
                </label>
                <input
                  type="number"
                  inputMode="decimal"
                  step="0.01"
                  min="0.01"
                  value={monthlyStipend}
                  onChange={(e) => setMonthlyStipend(e.target.value)}
                  placeholder="e.g. 15000"
                  required
                  className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 py-2 text-base sm:text-sm focus:border-indigo-500 focus:outline-none"
                />
              </div>
            )}

            <p className="text-xs text-slate-500">
              {employeeType === EmployeeType.FULL_TIME || employeeType === EmployeeType.MANAGER
                ? 'Includes HRA (20%), DA (10%), PF deduction (12%), Professional Tax, and Income Tax.'
                : 'No HRA, DA, or PF deduction applies. Professional Tax & Income Tax apply if slabs are crossed.'}
            </p>
          </div>

          <div className="rounded-lg border border-slate-200 bg-slate-50 p-4 space-y-3">
            <div>
              <h3 className="text-xs font-semibold text-slate-600">
                Leave Settings (Optional)
              </h3>
              <p className="text-xs text-slate-500 mt-1">
                Paid Leave and Sick Leave carry full pay up to their monthly allowance. Unpaid
                Leave (or days beyond allowance) deducts <span className="font-mono">Gross ÷ 30</span>{' '}
                per day.
              </p>
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-5 gap-2.5">
              <div>
                <label className="block text-[11px] font-medium text-slate-700 mb-1">
                  Paid Limit
                </label>
                <input
                  type="number"
                  inputMode="decimal"
                  step="0.5"
                  min="0"
                  max="31"
                  value={paidLeaveAllowance}
                  onChange={(e) => setPaidLeaveAllowance(e.target.value)}
                  className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-2.5 py-2 text-base sm:text-sm font-mono tabular-nums focus:border-indigo-500 focus:outline-none"
                />
              </div>
              <div>
                <label className="block text-[11px] font-medium text-slate-700 mb-1">
                  Sick Limit
                </label>
                <input
                  type="number"
                  inputMode="decimal"
                  step="0.5"
                  min="0"
                  max="31"
                  value={sickLeaveAllowance}
                  onChange={(e) => setSickLeaveAllowance(e.target.value)}
                  className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-2.5 py-2 text-base sm:text-sm font-mono tabular-nums focus:border-indigo-500 focus:outline-none"
                />
              </div>
              <div>
                <label className="block text-[11px] font-medium text-slate-700 mb-1">
                  Paid Taken
                </label>
                <input
                  type="number"
                  inputMode="decimal"
                  step="0.5"
                  min="0"
                  max="31"
                  value={paidLeaveTaken}
                  onChange={(e) => setPaidLeaveTaken(e.target.value)}
                  className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-2.5 py-2 text-base sm:text-sm font-mono tabular-nums focus:border-indigo-500 focus:outline-none"
                />
              </div>
              <div>
                <label className="block text-[11px] font-medium text-slate-700 mb-1">
                  Sick Taken
                </label>
                <input
                  type="number"
                  inputMode="decimal"
                  step="0.5"
                  min="0"
                  max="31"
                  value={sickLeaveTaken}
                  onChange={(e) => setSickLeaveTaken(e.target.value)}
                  className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-2.5 py-2 text-base sm:text-sm font-mono tabular-nums focus:border-indigo-500 focus:outline-none"
                />
              </div>
              <div className="col-span-2 sm:col-span-1">
                <label className="block text-[11px] font-medium text-slate-700 mb-1">
                  Unpaid Taken
                </label>
                <input
                  type="number"
                  inputMode="decimal"
                  step="0.5"
                  min="0"
                  max="31"
                  value={unpaidLeaveTaken}
                  onChange={(e) => setUnpaidLeaveTaken(e.target.value)}
                  className="w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-2.5 py-2 text-base sm:text-sm font-mono tabular-nums focus:border-indigo-500 focus:outline-none"
                />
              </div>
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
              {submitting
                ? 'Saving...'
                : mode === 'add'
                ? 'Add Employee'
                : 'Save Changes'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
