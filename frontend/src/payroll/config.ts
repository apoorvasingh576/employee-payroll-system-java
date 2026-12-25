import {
  EmployeeRecord,
  EmployeeType,
  getDefaultLeaveDetails,
  LoanDeductionItem,
  LoanStatus,
  SalaryBreakdown,
} from './types';

export const PayrollConfig = {
  COMPANY_NAME: 'Employee Payroll System',
  SYSTEM_SUBTITLE: 'MONTHLY SALARY PAYSLIP',
  CURRENCY_SYMBOL: 'INR',

  HRA_RATE: 0.2,
  DA_RATE: 0.1,
  PF_RATE: 0.12,

  PROFESSIONAL_TAX_THRESHOLD: 15000.0,
  PROFESSIONAL_TAX_AMOUNT: 200.0,

  TAX_SLAB_1_LIMIT: 300000.0,
  TAX_SLAB_2_LIMIT: 600000.0,
  TAX_SLAB_3_LIMIT: 1000000.0,

  TAX_RATE_SLAB_2: 0.05,
  TAX_RATE_SLAB_3: 0.1,
  TAX_RATE_SLAB_4: 0.15,

  MAX_MONTHLY_HOURS: 744.0,
  MONTHS_IN_YEAR: 12,
  DAYS_IN_MONTH: 30,
  MAX_LEAVE_DAYS_PER_MONTH: 31,
  MAX_LOAN_INTEREST_RATE: 60,
} as const;

export function roundCurrency(amount: number): number {
  return Math.round((amount + Number.EPSILON) * 100) / 100;
}

export function calculateProfessionalTax(monthlyGross: number): number {
  if (monthlyGross > PayrollConfig.PROFESSIONAL_TAX_THRESHOLD) {
    return roundCurrency(PayrollConfig.PROFESSIONAL_TAX_AMOUNT);
  }
  return 0.0;
}

export function calculateMonthlyIncomeTax(monthlyGross: number): number {
  const annualGross = monthlyGross * PayrollConfig.MONTHS_IN_YEAR;
  let annualTax: number;

  if (annualGross <= PayrollConfig.TAX_SLAB_1_LIMIT) {
    annualTax = 0.0;
  } else if (annualGross <= PayrollConfig.TAX_SLAB_2_LIMIT) {
    annualTax = (annualGross - PayrollConfig.TAX_SLAB_1_LIMIT) * PayrollConfig.TAX_RATE_SLAB_2;
  } else if (annualGross <= PayrollConfig.TAX_SLAB_3_LIMIT) {
    const slab2Tax =
      (PayrollConfig.TAX_SLAB_2_LIMIT - PayrollConfig.TAX_SLAB_1_LIMIT) *
      PayrollConfig.TAX_RATE_SLAB_2;
    annualTax =
      slab2Tax + (annualGross - PayrollConfig.TAX_SLAB_2_LIMIT) * PayrollConfig.TAX_RATE_SLAB_3;
  } else {
    const slab2Tax =
      (PayrollConfig.TAX_SLAB_2_LIMIT - PayrollConfig.TAX_SLAB_1_LIMIT) *
      PayrollConfig.TAX_RATE_SLAB_2;
    const slab3Tax =
      (PayrollConfig.TAX_SLAB_3_LIMIT - PayrollConfig.TAX_SLAB_2_LIMIT) *
      PayrollConfig.TAX_RATE_SLAB_3;
    annualTax =
      slab2Tax +
      slab3Tax +
      (annualGross - PayrollConfig.TAX_SLAB_3_LIMIT) * PayrollConfig.TAX_RATE_SLAB_4;
  }

  return roundCurrency(annualTax / PayrollConfig.MONTHS_IN_YEAR);
}

export function calculateSalaryBreakdown(employee: EmployeeRecord): SalaryBreakdown {
  let basicPay = 0;
  let hra = 0;
  let da = 0;
  let managementAllowance = 0;
  let performanceBonus = 0;
  let pfDeduction = 0;

  switch (employee.employeeType) {
    case EmployeeType.FULL_TIME: {
      basicPay = roundCurrency(employee.basicSalary);
      hra = roundCurrency(employee.basicSalary * PayrollConfig.HRA_RATE);
      da = roundCurrency(employee.basicSalary * PayrollConfig.DA_RATE);
      pfDeduction = roundCurrency(employee.basicSalary * PayrollConfig.PF_RATE);
      break;
    }
    case EmployeeType.MANAGER: {
      basicPay = roundCurrency(employee.basicSalary);
      hra = roundCurrency(employee.basicSalary * PayrollConfig.HRA_RATE);
      da = roundCurrency(employee.basicSalary * PayrollConfig.DA_RATE);
      managementAllowance = roundCurrency(employee.managementAllowance);
      performanceBonus = roundCurrency(employee.performanceBonus);
      pfDeduction = roundCurrency(employee.basicSalary * PayrollConfig.PF_RATE);
      break;
    }
    case EmployeeType.PART_TIME: {
      basicPay = roundCurrency(employee.hourlyRate * employee.hoursWorked);
      break;
    }
    case EmployeeType.INTERN: {
      basicPay = roundCurrency(employee.monthlyStipend);
      break;
    }
  }

  const baseGross = roundCurrency(basicPay + hra + da);
  const grossSalary =
    employee.employeeType === EmployeeType.MANAGER
      ? roundCurrency(baseGross + managementAllowance + performanceBonus)
      : baseGross;

  const defaults = getDefaultLeaveDetails(employee.employeeType);
  const leave = employee.leave ?? defaults;
  const paidLeaveAllowance = leave.paidLeaveAllowance;
  const sickLeaveAllowance = leave.sickLeaveAllowance;
  const paidLeaveTaken = leave.paidLeaveTaken;
  const sickLeaveTaken = leave.sickLeaveTaken;
  const unpaidLeaveTaken = leave.unpaidLeaveTaken;

  const excessPaid = Math.max(0, paidLeaveTaken - paidLeaveAllowance);
  const excessSick = Math.max(0, sickLeaveTaken - sickLeaveAllowance);
  const excessUnpaidDays = roundCurrency(excessPaid + excessSick);
  const totalUnpaidLeaveDays = roundCurrency(unpaidLeaveTaken + excessUnpaidDays);

  const dailyRate = roundCurrency(grossSalary / PayrollConfig.DAYS_IN_MONTH);
  const leaveDeduction = roundCurrency(dailyRate * totalUnpaidLeaveDays);

  const professionalTax = calculateProfessionalTax(grossSalary);
  const incomeTax = calculateMonthlyIncomeTax(grossSalary);
  const preLoanDeductions = roundCurrency(
    pfDeduction + professionalTax + incomeTax + leaveDeduction
  );
  const preLoanNet = Math.max(0, roundCurrency(grossSalary - preLoanDeductions));

  const loans = employee.loans ?? [];
  const activeLoans = loans.filter(
    (loan) => loan.status === LoanStatus.ACTIVE && loan.remainingBalance > 0
  );

  let remainingAvailableNet = preLoanNet;
  let scheduledLoanDeduction = 0;
  let loanDeduction = 0;
  let loanShortfall = 0;
  let totalRemainingLoanBalance = 0;
  let projectedRemainingLoanBalance = 0;
  let loanCapped = false;
  const loanDeductions: LoanDeductionItem[] = [];

  for (const loan of activeLoans) {
    const balance = roundCurrency(loan.remainingBalance);
    const monthlyInterest = roundCurrency(
      balance * (loan.annualInterestRate / 100) / PayrollConfig.MONTHS_IN_YEAR
    );
    const amountDue = roundCurrency(balance + monthlyInterest);
    const scheduledAmount = roundCurrency(Math.min(loan.monthlyEmi, amountDue));
    const appliedAmount = roundCurrency(Math.min(scheduledAmount, remainingAvailableNet));
    const shortfallAmount = roundCurrency(Math.max(0, scheduledAmount - appliedAmount));
    const capped = shortfallAmount > 0;

    let interestPortion = 0;
    let principalPortion = 0;
    let projectedBalance = balance;

    if (appliedAmount >= monthlyInterest) {
      interestPortion = monthlyInterest;
      principalPortion = roundCurrency(appliedAmount - monthlyInterest);
      projectedBalance = roundCurrency(Math.max(0, balance - principalPortion));
      if (projectedBalance < 0.01) {
        projectedBalance = 0;
      }
    } else {
      interestPortion = appliedAmount;
      principalPortion = 0;
      projectedBalance = balance;
    }

    remainingAvailableNet = roundCurrency(Math.max(0, remainingAvailableNet - appliedAmount));
    scheduledLoanDeduction = roundCurrency(scheduledLoanDeduction + scheduledAmount);
    loanDeduction = roundCurrency(loanDeduction + appliedAmount);
    loanShortfall = roundCurrency(loanShortfall + shortfallAmount);
    totalRemainingLoanBalance = roundCurrency(totalRemainingLoanBalance + balance);
    projectedRemainingLoanBalance = roundCurrency(
      projectedRemainingLoanBalance + projectedBalance
    );
    if (capped) {
      loanCapped = true;
    }

    loanDeductions.push({
      loanId: loan.id,
      label: loan.label,
      annualInterestRate: loan.annualInterestRate,
      remainingBalanceBefore: balance,
      interestPortion,
      principalPortion,
      scheduledAmount,
      appliedAmount,
      shortfallAmount,
      projectedBalance,
      capped,
    });
  }

  const totalDeductions = roundCurrency(preLoanDeductions + loanDeduction);
  const netSalary = Math.max(0, roundCurrency(grossSalary - totalDeductions));

  return {
    basicPay,
    hra,
    da,
    managementAllowance,
    performanceBonus,
    grossSalary,
    pfDeduction,
    professionalTax,
    incomeTax,
    paidLeaveAllowance,
    sickLeaveAllowance,
    paidLeaveTaken,
    sickLeaveTaken,
    unpaidLeaveTaken,
    excessUnpaidDays,
    totalUnpaidLeaveDays,
    dailyRate,
    leaveDeduction,
    activeLoanCount: activeLoans.length,
    scheduledLoanDeduction,
    loanDeduction,
    loanShortfall,
    totalRemainingLoanBalance,
    projectedRemainingLoanBalance,
    loanCapped,
    loanDeductions,
    totalDeductions,
    netSalary,
  };
}

export function estimateLoanPayoffMonths(
  balance: number,
  annualInterestRate: number,
  monthlyEmi: number
): number | null {
  if (balance <= 0 || monthlyEmi <= 0) return 0;
  let remaining = balance;
  const monthlyRate = annualInterestRate / 100 / PayrollConfig.MONTHS_IN_YEAR;
  const firstMonthInterest = roundCurrency(remaining * monthlyRate);
  if (monthlyRate > 0 && monthlyEmi <= firstMonthInterest) {
    return null; // EMI does not cover monthly interest
  }
  let months = 0;
  while (remaining > 0.009 && months < 600) {
    const interest = roundCurrency(remaining * monthlyRate);
    const payment = Math.min(monthlyEmi, roundCurrency(remaining + interest));
    const principalPaid = roundCurrency(payment - interest);
    if (principalPaid <= 0) return null;
    remaining = roundCurrency(Math.max(0, remaining - principalPaid));
    months += 1;
  }
  return months;
}
