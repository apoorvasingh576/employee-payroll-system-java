package payroll.enums;

/**
 * Represents employee designations within the organisation.
 * Designed so new roles can be appended without breaking existing code.
 */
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

    private final String title;

    Designation(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
