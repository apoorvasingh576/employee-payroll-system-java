package com.payroll.service;

public interface Payable {
    SalaryBreakdown calculateSalaryBreakdown();

    default double calculateGrossSalary() {
        return calculateSalaryBreakdown().grossSalary();
    }

    default double calculateNetSalary() {
        return calculateSalaryBreakdown().netSalary();
    }
}
