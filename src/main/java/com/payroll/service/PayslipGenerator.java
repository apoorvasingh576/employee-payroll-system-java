package com.payroll.service;

import com.payroll.enums.EmployeeType;
import com.payroll.model.Employee;
import com.payroll.util.PayrollConfig;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PayslipGenerator {

    private static final String BORDER = "============================================================";
    private static final String SUB_BORDER = "------------------------------------------------------------";

    private PayslipGenerator() {
    }

    public static String getPayslipFileName(Employee employee) {
        String safeName = employee.getName().trim().replaceAll("[^A-Za-z0-9]+", "_");
        return "payslip_" + employee.getEmployeeId() + "_" + safeName + ".txt";
    }

    public static String formatPayslipText(Employee employee) {
        SalaryBreakdown s = employee.calculateSalaryBreakdown();
        String currency = PayrollConfig.CURRENCY_SYMBOL;

        List<String> lines = new ArrayList<>();
        lines.add(BORDER);
        lines.add(centerText(PayrollConfig.COMPANY_NAME, 60));
        lines.add(centerText(PayrollConfig.SYSTEM_SUBTITLE, 60));
        lines.add(BORDER);
        lines.add("Organization     : " + employee.getOrganization());
        lines.add("Employee ID      : " + employee.getEmployeeId());
        lines.add("Employee Name    : " + employee.getName());
        lines.add("Department       : " + employee.getDepartment() + " (" + employee.getDepartment().getDisplayName() + ")");
        lines.add("Designation      : " + employee.getDesignation().getDisplayName());
        lines.add("Employee Category: " + employee.getEmployeeType().getDisplayName());
        lines.add("Joining Date     : " + employee.getJoiningDate());
        lines.add("Generated On     : " + LocalDate.now());
        lines.add(SUB_BORDER);
        lines.add(String.format(Locale.ROOT, "%-38s %21s", "EARNINGS", "AMOUNT (" + currency + ")"));
        lines.add(SUB_BORDER);
        lines.add(formatLine("Basic Salary / Stipend", s.basicPay()));
        lines.add(formatLine("House Rent Allowance (HRA - 20%)", s.hra()));
        lines.add(formatLine("Dearness Allowance (DA - 10%)", s.da()));

        if (employee.getEmployeeType() == EmployeeType.MANAGER) {
            lines.add(formatLine("Management Allowance", s.managementAllowance()));
            lines.add(formatLine("Performance Bonus", s.performanceBonus()));
        }

        lines.add(SUB_BORDER);
        lines.add(formatLine("GROSS SALARY", s.grossSalary()));
        lines.add(SUB_BORDER);
        lines.add(String.format(Locale.ROOT, "%-38s %21s", "DEDUCTIONS", "AMOUNT (" + currency + ")"));
        lines.add(SUB_BORDER);
        lines.add(formatLine("Provident Fund (PF - 12%)", s.pfDeduction()));
        lines.add(formatLine("Professional Tax (Flat Slab)", s.professionalTax()));
        lines.add(formatLine("Income Tax (Monthly Slab)", s.incomeTax()));
        lines.add(formatLine(
                String.format(Locale.ROOT, "Unpaid Leave (%s d @ %.2f)", formatNumber(s.totalUnpaidLeaveDays()), s.dailyRate()),
                s.leaveDeduction()
        ));

        for (LoanDeductionItem item : s.loanDeductions()) {
            String rateNote = item.annualInterestRate() > 0.0
                    ? " " + formatNumber(item.annualInterestRate()) + "%"
                    : "";
            String capNote = item.capped() ? " [CAP]" : "";
            String label = "Loan EMI: " + item.label() + rateNote + capNote;
            if (label.length() > 40) {
                label = label.substring(0, 40);
            }
            lines.add(formatLine(label, item.appliedAmount()));
        }

        lines.add(SUB_BORDER);
        lines.add(formatLine("TOTAL DEDUCTIONS", s.totalDeductions()));
        lines.add(BORDER);
        lines.add(formatLine("NET PAYABLE SALARY (" + currency + ")", s.netSalary()));
        lines.add(BORDER);
        lines.add(String.format(
                Locale.ROOT,
                "Leave Summary    : Paid %s/%s | Sick %s/%s | Unpaid %s",
                formatNumber(s.paidLeaveTaken()),
                formatNumber(s.paidLeaveAllowance()),
                formatNumber(s.sickLeaveTaken()),
                formatNumber(s.sickLeaveAllowance()),
                formatNumber(s.totalUnpaidLeaveDays())
        ));

        if (s.activeLoanCount() > 0) {
            String capSuffix = s.loanCapped()
                    ? String.format(Locale.ROOT, " | Shortfall %s %.2f (capped at net pay)", currency, s.loanShortfall())
                    : "";
            lines.add(String.format(
                    Locale.ROOT,
                    "Loan Summary     : %d active | Deducted %s %.2f | Bal. After %s %.2f%s",
                    s.activeLoanCount(),
                    currency,
                    s.loanDeduction(),
                    currency,
                    s.projectedRemainingLoanBalance(),
                    capSuffix
            ));
        }

        lines.add("Note: Academic demonstration calculation using simplified rates.");
        lines.add("");
        return String.join("\n", lines);
    }

    public static String saveToDisk(Path payslipsDir, String fileName, String content) throws IOException {
        Path normalizedDir = payslipsDir.toAbsolutePath().normalize();
        Files.createDirectories(normalizedDir);
        Path targetPath = normalizedDir.resolve(fileName).normalize();
        if (!targetPath.startsWith(normalizedDir)) {
            throw new IOException("Invalid payslip output path.");
        }
        Files.writeString(targetPath, content, StandardCharsets.UTF_8);
        Path workingDir = Path.of("").toAbsolutePath().normalize();
        if (targetPath.startsWith(workingDir)) {
            return workingDir.relativize(targetPath).toString();
        }
        return targetPath.toString();
    }

    private static String centerText(String text, int width) {
        if (text.length() >= width) {
            return text;
        }
        int leftPadding = (width - text.length()) / 2;
        return " ".repeat(leftPadding) + text;
    }

    private static String formatLine(String label, double amount) {
        return String.format(Locale.ROOT, "%-40s %19.2f", label, amount);
    }

    private static String formatNumber(double value) {
        if (Math.abs(value - Math.rint(value)) < 1e-9) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
