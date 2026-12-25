package com.payroll.model;

import com.payroll.enums.EmployeeType;

public record LeaveDetails(
        double paidLeaveAllowance,
        double sickLeaveAllowance,
        double paidLeaveTaken,
        double sickLeaveTaken,
        double unpaidLeaveTaken
) {
    public static LeaveDetails defaultsFor(EmployeeType employeeType) {
        boolean isRegular = employeeType == EmployeeType.FULL_TIME || employeeType == EmployeeType.MANAGER;
        return new LeaveDetails(
                isRegular ? 2.0 : 0.0,
                isRegular ? 1.0 : 0.0,
                0.0,
                0.0,
                0.0
        );
    }

    public LeaveDetails copy() {
        return new LeaveDetails(
                paidLeaveAllowance,
                sickLeaveAllowance,
                paidLeaveTaken,
                sickLeaveTaken,
                unpaidLeaveTaken
        );
    }
}
