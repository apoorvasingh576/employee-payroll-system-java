package com.payroll.enums;

public enum Department {
    CSE("Computer Science and Engineering"),
    ISE("Information Science and Engineering"),
    ECE("Electronics and Communication Engineering"),
    MECH("Mechanical Engineering"),
    ADMIN("Administration and Accounts");

    private final String displayName;

    Department(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
