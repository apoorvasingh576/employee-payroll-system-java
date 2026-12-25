package com.payroll.service;

import java.util.List;

public record SalaryBreakdown(
        double basicPay,
        double hra,
        double da,
        double managementAllowance,
        double performanceBonus,
        double grossSalary,
        double pfDeduction,
        double professionalTax,
        double incomeTax,
        double paidLeaveAllowance,
        double sickLeaveAllowance,
        double paidLeaveTaken,
        double sickLeaveTaken,
        double unpaidLeaveTaken,
        double excessUnpaidDays,
        double totalUnpaidLeaveDays,
        double dailyRate,
        double leaveDeduction,
        int activeLoanCount,
        double scheduledLoanDeduction,
        double loanDeduction,
        double loanShortfall,
        double totalRemainingLoanBalance,
        double projectedRemainingLoanBalance,
        boolean loanCapped,
        List<LoanDeductionItem> loanDeductions,
        double totalDeductions,
        double netSalary
) {
}
