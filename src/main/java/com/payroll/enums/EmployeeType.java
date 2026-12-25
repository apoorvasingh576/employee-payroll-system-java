package com.payroll.enums;

public enum EmployeeType {
    FULL_TIME("Full-Time Employee"),
    PART_TIME("Part-Time Employee"),
    MANAGER("Manager"),
    INTERN("Intern");

    private final String displayName;

    EmployeeType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
