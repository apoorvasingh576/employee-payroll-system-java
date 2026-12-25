package com.payroll.model;

import com.payroll.enums.Department;
import com.payroll.enums.Designation;
import com.payroll.enums.EmployeeType;
import com.payroll.util.PayrollConfig;

import java.util.List;

public class FullTimeEmployee extends Employee {

    private final double basicSalary;

    public FullTimeEmployee(
            int employeeId,
            String organization,
            String name,
            Department department,
            Designation designation,
            String joiningDate,
            double basicSalary,
            LeaveDetails leave,
            List<LoanRecord> loans
    ) {
        this(employeeId, organization, name, department, designation, joiningDate, EmployeeType.FULL_TIME, basicSalary, leave, loans);
    }

    protected FullTimeEmployee(
            int employeeId,
            String organization,
            String name,
            Department department,
            Designation designation,
            String joiningDate,
            EmployeeType employeeType,
            double basicSalary,
            LeaveDetails leave,
            List<LoanRecord> loans
    ) {
        super(employeeId, organization, name, department, designation, joiningDate, employeeType, leave, loans);
        this.basicSalary = basicSalary;
    }

    public double getBasicSalary() {
        return basicSalary;
    }

    @Override
    protected double calculateBasicPay() {
        return basicSalary;
    }

    @Override
    protected double calculateHra() {
        return basicSalary * PayrollConfig.HRA_RATE;
    }

    @Override
    protected double calculateDa() {
        return basicSalary * PayrollConfig.DA_RATE;
    }

    @Override
    protected double calculatePfDeduction() {
        return basicSalary * PayrollConfig.PF_RATE;
    }

    @Override
    public FullTimeEmployee withLeave(LeaveDetails updatedLeave) {
        return new FullTimeEmployee(
                getEmployeeId(),
                getOrganization(),
                getName(),
                getDepartment(),
                getDesignation(),
                getJoiningDate(),
                getBasicSalary(),
                updatedLeave,
                getLoans()
        );
    }

    @Override
    public FullTimeEmployee withLoans(List<LoanRecord> updatedLoans) {
        return new FullTimeEmployee(
                getEmployeeId(),
                getOrganization(),
                getName(),
                getDepartment(),
                getDesignation(),
                getJoiningDate(),
                getBasicSalary(),
                getLeave(),
                updatedLoans
        );
    }
}
