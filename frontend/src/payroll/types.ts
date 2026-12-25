export enum Department {
  CSE = 'CSE',
  ISE = 'ISE',
  ECE = 'ECE',
  MECH = 'MECH',
  ADMIN = 'ADMIN',
}

export const DEPARTMENT_LABELS: Record<Department, string> = {
  [Department.CSE]: 'Computer Science and Engineering',
  [Department.ISE]: 'Information Science and Engineering',
  [Department.ECE]: 'Electronics and Communication Engineering',
  [Department.MECH]: 'Mechanical Engineering',
  [Department.ADMIN]: 'Administration and Accounts',
};

export enum Designation {
  SOFTWARE_ENGINEER = 'SOFTWARE_ENGINEER',
  SENIOR_ENGINEER = 'SENIOR_ENGINEER',
  TECH_LEAD = 'TECH_LEAD',
  PROJECT_MANAGER = 'PROJECT_MANAGER',
  ENGINEERING_MANAGER = 'ENGINEERING_MANAGER',
  LAB_INSTRUCTOR = 'LAB_INSTRUCTOR',
  SYSTEM_ADMINISTRATOR = 'SYSTEM_ADMINISTRATOR',
  HR_EXECUTIVE = 'HR_EXECUTIVE',
  INTERN_TRAINEE = 'INTERN_TRAINEE',
}

export const DESIGNATION_LABELS: Record<Designation, string> = {
  [Designation.SOFTWARE_ENGINEER]: 'Software Engineer',
  [Designation.SENIOR_ENGINEER]: 'Senior Engineer',
  [Designation.TECH_LEAD]: 'Technical Lead',
  [Designation.PROJECT_MANAGER]: 'Project Manager',
  [Designation.ENGINEERING_MANAGER]: 'Engineering Manager',
  [Designation.LAB_INSTRUCTOR]: 'Lab Instructor',
  [Designation.SYSTEM_ADMINISTRATOR]: 'System Administrator',
  [Designation.HR_EXECUTIVE]: 'HR Executive',
  [Designation.INTERN_TRAINEE]: 'Intern / Trainee',
};

export enum EmployeeType {
  FULL_TIME = 'FULL_TIME',
  PART_TIME = 'PART_TIME',
  MANAGER = 'MANAGER',
  INTERN = 'INTERN',
}

export const EMPLOYEE_TYPE_LABELS: Record<EmployeeType, string> = {
  [EmployeeType.FULL_TIME]: 'Full-Time Employee',
  [EmployeeType.PART_TIME]: 'Part-Time Employee',
  [EmployeeType.MANAGER]: 'Manager',
  [EmployeeType.INTERN]: 'Intern',
};

export interface LeaveDetails {
  paidLeaveAllowance: number;
  sickLeaveAllowance: number;
  paidLeaveTaken: number;
  sickLeaveTaken: number;
  unpaidLeaveTaken: number;
}

export function getDefaultLeaveDetails(employeeType: EmployeeType): LeaveDetails {
  const isRegular =
    employeeType === EmployeeType.FULL_TIME || employeeType === EmployeeType.MANAGER;
  return {
    paidLeaveAllowance: isRegular ? 2 : 0,
    sickLeaveAllowance: isRegular ? 1 : 0,
    paidLeaveTaken: 0,
    sickLeaveTaken: 0,
    unpaidLeaveTaken: 0,
  };
}

export enum LoanStatus {
  ACTIVE = 'ACTIVE',
  PAUSED = 'PAUSED',
  PAID_OFF = 'PAID_OFF',
}

export const LOAN_STATUS_LABELS: Record<LoanStatus, string> = {
  [LoanStatus.ACTIVE]: 'Active',
  [LoanStatus.PAUSED]: 'Paused',
  [LoanStatus.PAID_OFF]: 'Paid Off',
};

export interface LoanRecord {
  id: string;
  label: string;
  principal: number;
  annualInterestRate: number; // % per year (0 - 60)
  monthlyEmi: number;
  remainingBalance: number;
  startDate: string; // YYYY-MM-DD
  status: LoanStatus;
  paymentsCount: number;
  lastPaymentDate?: string;
}

export interface LoanDeductionItem {
  loanId: string;
  label: string;
  annualInterestRate: number;
  remainingBalanceBefore: number;
  interestPortion: number;
  principalPortion: number;
  scheduledAmount: number;
  appliedAmount: number;
  shortfallAmount: number;
  projectedBalance: number;
  capped: boolean;
}

export interface BaseEmployeeInput {
  employeeId: number;
  organization: string;
  name: string;
  department: Department;
  designation: Designation;
  joiningDate: string; // YYYY-MM-DD
  leave?: LeaveDetails;
  loans?: LoanRecord[];
}

export interface FullTimeEmployeeData extends BaseEmployeeInput {
  employeeType: EmployeeType.FULL_TIME;
  basicSalary: number;
}

export interface ManagerEmployeeData extends BaseEmployeeInput {
  employeeType: EmployeeType.MANAGER;
  basicSalary: number;
  managementAllowance: number;
  performanceBonus: number;
}

export interface PartTimeEmployeeData extends BaseEmployeeInput {
  employeeType: EmployeeType.PART_TIME;
  hourlyRate: number;
  hoursWorked: number;
}

export interface InternEmployeeData extends BaseEmployeeInput {
  employeeType: EmployeeType.INTERN;
  monthlyStipend: number;
}

export type EmployeeRecord =
  | FullTimeEmployeeData
  | ManagerEmployeeData
  | PartTimeEmployeeData
  | InternEmployeeData;

export interface SalaryBreakdown {
  basicPay: number;
  hra: number;
  da: number;
  managementAllowance: number;
  performanceBonus: number;
  grossSalary: number;
  pfDeduction: number;
  professionalTax: number;
  incomeTax: number;
  paidLeaveAllowance: number;
  sickLeaveAllowance: number;
  paidLeaveTaken: number;
  sickLeaveTaken: number;
  unpaidLeaveTaken: number;
  excessUnpaidDays: number;
  totalUnpaidLeaveDays: number;
  dailyRate: number;
  leaveDeduction: number;
  activeLoanCount: number;
  scheduledLoanDeduction: number;
  loanDeduction: number;
  loanShortfall: number;
  totalRemainingLoanBalance: number;
  projectedRemainingLoanBalance: number;
  loanCapped: boolean;
  loanDeductions: LoanDeductionItem[];
  totalDeductions: number;
  netSalary: number;
}

export interface EmployeeWithSalary {
  employee: EmployeeRecord;
  breakdown: SalaryBreakdown;
}

export interface DepartmentPayrollResult {
  department: Department;
  departmentDisplayName: string;
  workerName: string;
  employeeCount: number;
  totalGross: number;
  totalNet: number;
  payslips: Array<{
    employeeId: number;
    employeeName: string;
    fileName: string;
    text: string;
    breakdown: SalaryBreakdown;
  }>;
  savedFiles: string[];
  fileSaveError?: string;
}

export interface DepartmentPayrollSummary {
  departmentResults: DepartmentPayrollResult[];
  totalEmployeesProcessed: number;
  overallGrossExpenditure: number;
  overallNetExpenditure: number;
  totalLoansPosted?: number;
  totalLoanAmountPosted?: number;
}
