package com.payroll.enums;

public enum LoanStatus {
    ACTIVE("Active"),
    PAUSED("Paused"),
    PAID_OFF("Paid Off");

    private final String displayName;

    LoanStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
