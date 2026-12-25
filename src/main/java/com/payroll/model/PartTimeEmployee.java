package com.payroll.model;

import com.payroll.enums.Department;
import com.payroll.enums.Designation;
import com.payroll.enums.EmployeeType;

import java.util.List;

public class PartTimeEmployee extends Employee {

    private final double hourlyRate;
    private final double hoursWorked;

    public PartTimeEmployee(
            int employeeId,
            String organization,
            String name,
            Department department,
            Designation designation,
            String joiningDate,
            double hourlyRate,
            double hoursWorked,
            LeaveDetails leave,
            List<LoanRecord> loans
    ) {
        super(employeeId, organization, name, department, designation, joiningDate, EmployeeType.PART_TIME, leave, loans);
        this.hourlyRate = hourlyRate;
        this.hoursWorked = hoursWorked;
    }

    public double getHourlyRate() {
        return hourlyRate;
    }

    public double getHoursWorked() {
        return hoursWorked;
    }

    @Override
    protected double calculateBasicPay() {
        return hourlyRate * hoursWorked;
    }

    @Override
    public PartTimeEmployee withLeave(LeaveDetails updatedLeave) {
        return new PartTimeEmployee(
                getEmployeeId(),
                getOrganization(),
                getName(),
                getDepartment(),
                getDesignation(),
                getJoiningDate(),
                getHourlyRate(),
                getHoursWorked(),
                updatedLeave,
                getLoans()
        );
    }

    @Override
    public PartTimeEmployee withLoans(List<LoanRecord> updatedLoans) {
        return new PartTimeEmployee(
                getEmployeeId(),
                getOrganization(),
                getName(),
                getDepartment(),
                getDesignation(),
                getJoiningDate(),
                getHourlyRate(),
                getHoursWorked(),
                getLeave(),
                updatedLoans
        );
    }
}
