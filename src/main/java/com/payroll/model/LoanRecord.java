package com.payroll.model;

import com.payroll.enums.LoanStatus;

public record LoanRecord(
        String id,
        String label,
        double principal,
        double annualInterestRate,
        double monthlyEmi,
        double remainingBalance,
        String startDate,
        LoanStatus status,
        int paymentsCount,
        String lastPaymentDate
) {
    public LoanRecord withPaymentPosted(double projectedBalance, String paymentDate) {
        LoanStatus nextStatus = projectedBalance <= 0.0 ? LoanStatus.PAID_OFF : LoanStatus.ACTIVE;
        return new LoanRecord(
                id,
                label,
                principal,
                annualInterestRate,
                monthlyEmi,
                projectedBalance,
                startDate,
                nextStatus,
                paymentsCount + 1,
                paymentDate
        );
    }

    public LoanRecord copy() {
        return new LoanRecord(
                id,
                label,
                principal,
                annualInterestRate,
                monthlyEmi,
                remainingBalance,
                startDate,
                status,
                paymentsCount,
                lastPaymentDate
        );
    }
}
