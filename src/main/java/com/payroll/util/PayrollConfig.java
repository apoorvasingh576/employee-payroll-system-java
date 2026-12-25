package com.payroll.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class PayrollConfig {

    public static final String COMPANY_NAME = "Employee Payroll System";
    public static final String SYSTEM_SUBTITLE = "MONTHLY SALARY PAYSLIP";
    public static final String CURRENCY_SYMBOL = "INR";

    public static final double HRA_RATE = 0.20;
    public static final double DA_RATE = 0.10;
    public static final double PF_RATE = 0.12;

    public static final double PROFESSIONAL_TAX_THRESHOLD = 15000.0;
    public static final double PROFESSIONAL_TAX_AMOUNT = 200.0;

    public static final double TAX_SLAB_1_LIMIT = 300000.0;
    public static final double TAX_SLAB_2_LIMIT = 600000.0;
    public static final double TAX_SLAB_3_LIMIT = 1000000.0;

    public static final double TAX_RATE_SLAB_2 = 0.05;
    public static final double TAX_RATE_SLAB_3 = 0.10;
    public static final double TAX_RATE_SLAB_4 = 0.15;

    public static final double MAX_MONTHLY_HOURS = 744.0;
    public static final int MONTHS_IN_YEAR = 12;
    public static final int DAYS_IN_MONTH = 30;
    public static final double MAX_LEAVE_DAYS_PER_MONTH = 31.0;
    public static final double MAX_LOAN_INTEREST_RATE = 60.0;

    private PayrollConfig() {
    }

    public static double roundCurrency(double amount) {
        if (!Double.isFinite(amount)) {
            return 0.0;
        }
        return BigDecimal.valueOf(amount)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    public static double calculateProfessionalTax(double monthlyGross) {
        if (monthlyGross > PROFESSIONAL_TAX_THRESHOLD) {
            return roundCurrency(PROFESSIONAL_TAX_AMOUNT);
        }
        return 0.0;
    }

    public static double calculateMonthlyIncomeTax(double monthlyGross) {
        double annualGross = monthlyGross * MONTHS_IN_YEAR;
        double annualTax;

        if (annualGross <= TAX_SLAB_1_LIMIT) {
            annualTax = 0.0;
        } else if (annualGross <= TAX_SLAB_2_LIMIT) {
            annualTax = (annualGross - TAX_SLAB_1_LIMIT) * TAX_RATE_SLAB_2;
        } else if (annualGross <= TAX_SLAB_3_LIMIT) {
            double slab2Tax = (TAX_SLAB_2_LIMIT - TAX_SLAB_1_LIMIT) * TAX_RATE_SLAB_2;
            annualTax = slab2Tax + (annualGross - TAX_SLAB_2_LIMIT) * TAX_RATE_SLAB_3;
        } else {
            double slab2Tax = (TAX_SLAB_2_LIMIT - TAX_SLAB_1_LIMIT) * TAX_RATE_SLAB_2;
            double slab3Tax = (TAX_SLAB_3_LIMIT - TAX_SLAB_2_LIMIT) * TAX_RATE_SLAB_3;
            annualTax = slab2Tax + slab3Tax + (annualGross - TAX_SLAB_3_LIMIT) * TAX_RATE_SLAB_4;
        }

        return roundCurrency(annualTax / MONTHS_IN_YEAR);
    }

    public static Integer estimateLoanPayoffMonths(double balance, double annualInterestRate, double monthlyEmi) {
        if (balance <= 0.0 || monthlyEmi <= 0.0) {
            return 0;
        }
        double remaining = balance;
        double monthlyRate = annualInterestRate / 100.0 / MONTHS_IN_YEAR;
        double firstMonthInterest = roundCurrency(remaining * monthlyRate);
        if (monthlyRate > 0.0 && monthlyEmi <= firstMonthInterest) {
            return null;
        }
        int months = 0;
        while (remaining > 0.009 && months < 600) {
            double interest = roundCurrency(remaining * monthlyRate);
            double payment = Math.min(monthlyEmi, roundCurrency(remaining + interest));
            double principalPaid = roundCurrency(payment - interest);
            if (principalPaid <= 0.0) {
                return null;
            }
            remaining = roundCurrency(Math.max(0.0, remaining - principalPaid));
            months++;
        }
        return months;
    }
}
