package payroll.model;

import java.time.LocalDate;
import payroll.enums.Department;
import payroll.enums.Designation;
import payroll.enums.EmployeeType;
import payroll.util.PayrollConfig;

/**
 * Represents a Manager, extending {@link FullTimeEmployee} with a monthly
 * management allowance and performance bonus added to gross salary.
 */
public class Manager extends FullTimeEmployee {

    private double managementAllowance;
    private double performanceBonus;

    /**
     * Constructs a Manager instance.
     *
     * @param employeeId          unique employee ID
     * @param name                employee name
     * @param department          department
     * @param designation         designation
     * @param joiningDate         joining date
     * @param basicSalary         fixed monthly basic salary
     * @param managementAllowance monthly management allowance
     * @param performanceBonus    monthly performance bonus
     */
    public Manager(
            int employeeId,
            String name,
            Department department,
            Designation designation,
            LocalDate joiningDate,
            double basicSalary,
            double managementAllowance,
            double performanceBonus) {
        super(employeeId, name, department, designation, joiningDate, basicSalary);
        this.managementAllowance = managementAllowance;
        this.performanceBonus = performanceBonus;
    }

    /**
     * Overrides gross salary calculation to include management allowance and
     * performance bonus in addition to basic salary, HRA, and DA.
     */
    @Override
    public double calculateGrossSalary() {
        return PayrollConfig.round(
                super.calculateGrossSalary() + managementAllowance + performanceBonus);
    }

    @Override
    public EmployeeType getEmployeeType() {
        return EmployeeType.MANAGER;
    }

    public double getManagementAllowance() {
        return managementAllowance;
    }

    public void setManagementAllowance(double managementAllowance) {
        this.managementAllowance = managementAllowance;
    }

    public double getPerformanceBonus() {
        return performanceBonus;
    }

    public void setPerformanceBonus(double performanceBonus) {
        this.performanceBonus = performanceBonus;
    }
}
