package payroll.enums;

/**
 * Represents the supported employment categories in the payroll system.
 */
public enum EmployeeType {
    FULL_TIME("Full-Time Employee"),
    PART_TIME("Part-Time Employee"),
    MANAGER("Manager"),
    INTERN("Intern");

    private final String label;

    EmployeeType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
