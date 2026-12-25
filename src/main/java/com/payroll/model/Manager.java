package com.payroll.model;

import com.payroll.enums.Department;
import com.payroll.enums.Designation;
import com.payroll.enums.EmployeeType;

import java.util.List;

public class Manager extends FullTimeEmployee {

    private final double managementAllowance;
    private final double performanceBonus;

    public Manager(
            int employeeId,
            String organization,
            String name,
            Department department,
            Designation designation,
            String joiningDate,
            double basicSalary,
            double managementAllowance,
            double performanceBonus,
            LeaveDetails leave,
            List<LoanRecord> loans
    ) {
        super(
                employeeId,
                organization,
                name,
                department,
                designation,
                joiningDate,
                EmployeeType.MANAGER,
                basicSalary,
                leave,
                loans
        );
        this.managementAllowance = managementAllowance;
        this.performanceBonus = performanceBonus;
    }

    public double getManagementAllowance() {
        return managementAllowance;
    }

    public double getPerformanceBonus() {
        return performanceBonus;
    }

    @Override
    protected double calculateManagementAllowance() {
        return managementAllowance;
    }

    @Override
    protected double calculatePerformanceBonus() {
        return performanceBonus;
    }

    @Override
    public Manager withLeave(LeaveDetails updatedLeave) {
        return new Manager(
                getEmployeeId(),
                getOrganization(),
                getName(),
                getDepartment(),
                getDesignation(),
                getJoiningDate(),
                getBasicSalary(),
                getManagementAllowance(),
                getPerformanceBonus(),
                updatedLeave,
                getLoans()
        );
    }

    @Override
    public Manager withLoans(List<LoanRecord> updatedLoans) {
        return new Manager(
                getEmployeeId(),
                getOrganization(),
                getName(),
                getDepartment(),
                getDesignation(),
                getJoiningDate(),
                getBasicSalary(),
                getManagementAllowance(),
                getPerformanceBonus(),
                getLeave(),
                updatedLoans
        );
    }
}
