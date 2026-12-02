package payroll.model;

import java.time.LocalDate;
import payroll.enums.Department;
import payroll.enums.Designation;
import payroll.enums.EmployeeType;
import payroll.service.Payable;
import payroll.util.PayrollConfig;

/**
 * Abstract base class representing a general employee in the payroll system.
 * Implements {@link Payable} and provides common attributes and template salary
 * calculation logic overridden by concrete employee categories.
 */
public abstract class Employee implements Payable {

    private final int employeeId;
    private String name;
    private Department department;
    private Designation designation;
    private LocalDate joiningDate;

    /**
     * Parameterised constructor common to all employee categories.
     *
     * @param employeeId  unique positive employee ID
     * @param name        employee full name
     * @param department  assigned department
     * @param designation employee job title
     * @param joiningDate date of joining
     */
    protected Employee(
            int employeeId,
            String name,
            Department department,
            Designation designation,
            LocalDate joiningDate) {
        this.employeeId = employeeId;
        this.name = name;
        this.department = department;
        this.designation = designation;
        this.joiningDate = joiningDate;
    }

    /**
     * Calculates the category-specific monthly basic pay.
     *
     * @return monthly basic salary or stipend
     */
    public abstract double calculateBasic();

    /**
     * Returns the employment category enum value for this employee.
     *
     * @return corresponding {@link EmployeeType}
     */
    public abstract EmployeeType getEmployeeType();

    /**
     * Calculates House Rent Allowance (0 by default; overridden where applicable).
     */
    public double calculateHRA() {
        return 0.0;
    }

    /**
     * Calculates Dearness Allowance (0 by default; overridden where applicable).
     */
    public double calculateDA() {
        return 0.0;
    }

    /**
     * Calculates Provident Fund deduction (0 by default; overridden where applicable).
     */
    public double calculatePF() {
        return 0.0;
    }

    /**
     * Calculates monthly gross salary. Subclasses such as {@link Manager}
     * override this method to add category-specific allowances and bonuses.
     */
    public double calculateGrossSalary() {
        return PayrollConfig.round(calculateBasic() + calculateHRA() + calculateDA());
    }

    /**
     * Calculates monthly professional tax based on gross salary.
     */
    public double calculateProfessionalTax() {
        return PayrollConfig.calculateProfessionalTax(calculateGrossSalary());
    }

    /**
     * Calculates monthly income tax based on annualised gross salary.
     */
    public double calculateIncomeTax() {
        return PayrollConfig.calculateMonthlyIncomeTax(calculateGrossSalary());
    }

    /**
     * Calculates sum of all monthly deductions (PF + Professional Tax + Income Tax).
     */
    public double calculateTotalDeductions() {
        return PayrollConfig.round(calculatePF() + calculateProfessionalTax() + calculateIncomeTax());
    }

    /**
     * Calculates monthly net salary using polymorphic earnings and deduction hooks.
     */
    @Override
    public double calculateNetSalary() {
        return PayrollConfig.round(calculateGrossSalary() - calculateTotalDeductions());
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Department getDepartment() {
        return department;
    }

    public void setDepartment(Department department) {
        this.department = department;
    }

    public Designation getDesignation() {
        return designation;
    }

    public void setDesignation(Designation designation) {
        this.designation = designation;
    }

    public LocalDate getJoiningDate() {
        return joiningDate;
    }

    public void setJoiningDate(LocalDate joiningDate) {
        this.joiningDate = joiningDate;
    }

    /**
     * Returns a formatted single-line summary suitable for tabular console listings.
     */
    public String getSummaryLine() {
        return String.format(
                "%-6d | %-20s | %-6s | %-22s | %-18s | %-10s | %10.2f | %10.2f",
                employeeId,
                name,
                department.name(),
                designation.getTitle(),
                getEmployeeType().getLabel(),
                joiningDate,
                calculateGrossSalary(),
                calculateNetSalary());
    }

    @Override
    public String toString() {
        return String.format(
                "Employee[id=%d, name=%s, type=%s, dept=%s, designation=%s, joined=%s, netSalary=%.2f]",
                employeeId,
                name,
                getEmployeeType().name(),
                department.name(),
                designation.name(),
                joiningDate,
                calculateNetSalary());
    }
}
