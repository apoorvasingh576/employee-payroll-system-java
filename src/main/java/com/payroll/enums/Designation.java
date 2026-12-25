package com.payroll.enums;

public enum Designation {
    SOFTWARE_ENGINEER("Software Engineer"),
    SENIOR_ENGINEER("Senior Engineer"),
    TECH_LEAD("Technical Lead"),
    PROJECT_MANAGER("Project Manager"),
    ENGINEERING_MANAGER("Engineering Manager"),
    LAB_INSTRUCTOR("Lab Instructor"),
    SYSTEM_ADMINISTRATOR("System Administrator"),
    HR_EXECUTIVE("HR Executive"),
    INTERN_TRAINEE("Intern / Trainee");

    private final String displayName;

    Designation(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
