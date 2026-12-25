package com.payroll.model;

import com.payroll.enums.Department;
import com.payroll.enums.Designation;
import com.payroll.enums.EmployeeType;

import java.util.List;

public class Intern extends Employee {

    private final double monthlyStipend;

    public Intern(
            int employeeId,
            String organization,
            String name,
            Department department,
            Designation designation,
            String joiningDate,
            double monthlyStipend,
            LeaveDetails leave,
            List<LoanRecord> loans
    ) {
        super(employeeId, organization, name, department, designation, joiningDate, EmployeeType.INTERN, leave, loans);
        this.monthlyStipend = monthlyStipend;
    }

    public double getMonthlyStipend() {
        return monthlyStipend;
    }

    @Override
    protected double calculateBasicPay() {
        return monthlyStipend;
    }

    @Override
    public Intern withLeave(LeaveDetails updatedLeave) {
        return new Intern(
                getEmployeeId(),
                getOrganization(),
                getName(),
                getDepartment(),
                getDesignation(),
                getJoiningDate(),
                getMonthlyStipend(),
                updatedLeave,
                getLoans()
        );
    }

    @Override
    public Intern withLoans(List<LoanRecord> updatedLoans) {
        return new Intern(
                getEmployeeId(),
                getOrganization(),
                getName(),
                getDepartment(),
                getDesignation(),
                getJoiningDate(),
                getMonthlyStipend(),
                getLeave(),
                updatedLoans
        );
    }
}
