package com.payroll.model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.payroll.enums.Department;
import com.payroll.enums.Designation;
import com.payroll.enums.EmployeeType;
import com.payroll.enums.LoanStatus;
import com.payroll.service.LoanDeductionItem;
import com.payroll.service.Payable;
import com.payroll.service.SalaryBreakdown;
import com.payroll.util.PayrollConfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.EXISTING_PROPERTY,
        property = "employeeType",
        visible = true
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = FullTimeEmployee.class, name = "FULL_TIME"),
        @JsonSubTypes.Type(value = Manager.class, name = "MANAGER"),
        @JsonSubTypes.Type(value = PartTimeEmployee.class, name = "PART_TIME"),
        @JsonSubTypes.Type(value = Intern.class, name = "INTERN")
})
public abstract class Employee implements Payable {

    private final int employeeId;
    private final String organization;
    private final String name;
    private final Department department;
    private final Designation designation;
    private final String joiningDate;
    private final EmployeeType employeeType;
    private final LeaveDetails leave;
    private final List<LoanRecord> loans;

    protected Employee(
            int employeeId,
            String organization,
            String name,
            Department department,
            Designation designation,
            String joiningDate,
            EmployeeType employeeType,
            LeaveDetails leave,
            List<LoanRecord> loans
    ) {
        this.employeeId = employeeId;
        this.organization = organization;
        this.name = name;
        this.department = department;
        this.designation = designation;
        this.joiningDate = joiningDate;
        this.employeeType = employeeType;
        this.leave = leave != null ? leave.copy() : LeaveDetails.defaultsFor(employeeType);
        this.loans = loans == null
                ? List.of()
                : Collections.unmodifiableList(loans.stream().map(LoanRecord::copy).toList());
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public String getOrganization() {
        return organization;
    }

    public String getName() {
        return name;
    }

    public Department getDepartment() {
        return department;
    }

    public Designation getDesignation() {
        return designation;
    }

    public String getJoiningDate() {
        return joiningDate;
    }

    public EmployeeType getEmployeeType() {
        return employeeType;
    }

    public LeaveDetails getLeave() {
        return leave;
    }

    public List<LoanRecord> getLoans() {
        return loans;
    }

    public abstract Employee withLeave(LeaveDetails updatedLeave);

    public abstract Employee withLoans(List<LoanRecord> updatedLoans);

    protected abstract double calculateBasicPay();

    protected double calculateHra() {
        return 0.0;
    }

    protected double calculateDa() {
        return 0.0;
    }

    protected double calculateManagementAllowance() {
        return 0.0;
    }

    protected double calculatePerformanceBonus() {
        return 0.0;
    }

    protected double calculatePfDeduction() {
        return 0.0;
    }

    @Override
    public SalaryBreakdown calculateSalaryBreakdown() {
        double basicPay = PayrollConfig.roundCurrency(calculateBasicPay());
        double hra = PayrollConfig.roundCurrency(calculateHra());
        double da = PayrollConfig.roundCurrency(calculateDa());
        double managementAllowance = PayrollConfig.roundCurrency(calculateManagementAllowance());
        double performanceBonus = PayrollConfig.roundCurrency(calculatePerformanceBonus());
        double pfDeduction = PayrollConfig.roundCurrency(calculatePfDeduction());

        double baseGross = PayrollConfig.roundCurrency(basicPay + hra + da);
        double grossSalary = PayrollConfig.roundCurrency(baseGross + managementAllowance + performanceBonus);

        LeaveDetails activeLeave = this.leave != null ? this.leave : LeaveDetails.defaultsFor(this.employeeType);
        double excessPaid = Math.max(0.0, activeLeave.paidLeaveTaken() - activeLeave.paidLeaveAllowance());
        double excessSick = Math.max(0.0, activeLeave.sickLeaveTaken() - activeLeave.sickLeaveAllowance());
        double excessUnpaidDays = PayrollConfig.roundCurrency(excessPaid + excessSick);
        double totalUnpaidLeaveDays = PayrollConfig.roundCurrency(activeLeave.unpaidLeaveTaken() + excessUnpaidDays);

        double dailyRate = PayrollConfig.roundCurrency(grossSalary / PayrollConfig.DAYS_IN_MONTH);
        double leaveDeduction = PayrollConfig.roundCurrency(dailyRate * totalUnpaidLeaveDays);

        double professionalTax = PayrollConfig.calculateProfessionalTax(grossSalary);
        double incomeTax = PayrollConfig.calculateMonthlyIncomeTax(grossSalary);
        double preLoanDeductions = PayrollConfig.roundCurrency(
                pfDeduction + professionalTax + incomeTax + leaveDeduction
        );
        double preLoanNet = Math.max(0.0, PayrollConfig.roundCurrency(grossSalary - preLoanDeductions));

        List<LoanRecord> activeLoans = this.loans.stream()
                .filter(loan -> loan.status() == LoanStatus.ACTIVE && loan.remainingBalance() > 0.0)
                .toList();

        double remainingAvailableNet = preLoanNet;
        double scheduledLoanDeduction = 0.0;
        double loanDeduction = 0.0;
        double loanShortfall = 0.0;
        double totalRemainingLoanBalance = 0.0;
        double projectedRemainingLoanBalance = 0.0;
        boolean loanCapped = false;
        List<LoanDeductionItem> loanDeductions = new ArrayList<>();

        for (LoanRecord loan : activeLoans) {
            double balance = PayrollConfig.roundCurrency(loan.remainingBalance());
            double monthlyInterest = PayrollConfig.roundCurrency(
                    balance * (loan.annualInterestRate() / 100.0) / PayrollConfig.MONTHS_IN_YEAR
            );
            double amountDue = PayrollConfig.roundCurrency(balance + monthlyInterest);
            double scheduledAmount = PayrollConfig.roundCurrency(Math.min(loan.monthlyEmi(), amountDue));
            double appliedAmount = PayrollConfig.roundCurrency(Math.min(scheduledAmount, remainingAvailableNet));
            double shortfallAmount = PayrollConfig.roundCurrency(Math.max(0.0, scheduledAmount - appliedAmount));
            boolean capped = shortfallAmount > 0.0;

            double interestPortion;
            double principalPortion;
            double projectedBalance;

            if (appliedAmount >= monthlyInterest) {
                interestPortion = monthlyInterest;
                principalPortion = PayrollConfig.roundCurrency(appliedAmount - monthlyInterest);
                projectedBalance = PayrollConfig.roundCurrency(Math.max(0.0, balance - principalPortion));
                if (projectedBalance < 0.01) {
                    projectedBalance = 0.0;
                }
            } else {
                interestPortion = appliedAmount;
                principalPortion = 0.0;
                projectedBalance = balance;
            }

            remainingAvailableNet = PayrollConfig.roundCurrency(Math.max(0.0, remainingAvailableNet - appliedAmount));
            scheduledLoanDeduction = PayrollConfig.roundCurrency(scheduledLoanDeduction + scheduledAmount);
            loanDeduction = PayrollConfig.roundCurrency(loanDeduction + appliedAmount);
            loanShortfall = PayrollConfig.roundCurrency(loanShortfall + shortfallAmount);
            totalRemainingLoanBalance = PayrollConfig.roundCurrency(totalRemainingLoanBalance + balance);
            projectedRemainingLoanBalance = PayrollConfig.roundCurrency(projectedRemainingLoanBalance + projectedBalance);
            if (capped) {
                loanCapped = true;
            }

            loanDeductions.add(new LoanDeductionItem(
                    loan.id(),
                    loan.label(),
                    loan.annualInterestRate(),
                    balance,
                    interestPortion,
                    principalPortion,
                    scheduledAmount,
                    appliedAmount,
                    shortfallAmount,
                    projectedBalance,
                    capped
            ));
        }

        double totalDeductions = PayrollConfig.roundCurrency(preLoanDeductions + loanDeduction);
        double netSalary = Math.max(0.0, PayrollConfig.roundCurrency(grossSalary - totalDeductions));

        return new SalaryBreakdown(
                basicPay,
                hra,
                da,
                managementAllowance,
                performanceBonus,
                grossSalary,
                pfDeduction,
                professionalTax,
                incomeTax,
                activeLeave.paidLeaveAllowance(),
                activeLeave.sickLeaveAllowance(),
                activeLeave.paidLeaveTaken(),
                activeLeave.sickLeaveTaken(),
                activeLeave.unpaidLeaveTaken(),
                excessUnpaidDays,
                totalUnpaidLeaveDays,
                dailyRate,
                leaveDeduction,
                activeLoans.size(),
                scheduledLoanDeduction,
                loanDeduction,
                loanShortfall,
                totalRemainingLoanBalance,
                projectedRemainingLoanBalance,
                loanCapped,
                loanDeductions,
                totalDeductions,
                netSalary
        );
    }
}
