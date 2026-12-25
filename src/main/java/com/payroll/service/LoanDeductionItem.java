package com.payroll.service;

public record LoanDeductionItem(
        String loanId,
        String label,
        double annualInterestRate,
        double remainingBalanceBefore,
        double interestPortion,
        double principalPortion,
        double scheduledAmount,
        double appliedAmount,
        double shortfallAmount,
        double projectedBalance,
        boolean capped
) {
}
