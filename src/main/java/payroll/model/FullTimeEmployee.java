package payroll.model;

import java.time.LocalDate;
import payroll.enums.Department;
import payroll.enums.Designation;
import payroll.enums.EmployeeType;
import payroll.util.PayrollConfig;

/**
 * Represents a regular full-time employee with a fixed monthly basic salary,
 * HRA (20%), DA (10%), and Provident Fund deduction (12%).
 */
public class FullTimeEmployee extends Employee {

    private double basicSalary;

    /**
     * Constructs a FullTimeEmployee instance.
     *
     * @param employeeId  unique employee ID
     * @param name        employee name
     * @param department  department
     * @param designation designation
     * @param joiningDate joining date
     * @param basicSalary fixed monthly basic salary
     */
    public FullTimeEmployee(
            int employeeId,
            String name,
            Department department,
            Designation designation,
            LocalDate joiningDate,
            double basicSalary) {
        super(employeeId, name, department, designation, joiningDate);
        this.basicSalary = basicSalary;
    }

    @Override
    public double calculateBasic() {
        return PayrollConfig.round(basicSalary);
    }

    @Override
    public double calculateHRA() {
        return PayrollConfig.round(basicSalary * PayrollConfig.HRA_RATE);
    }

    @Override
    public double calculateDA() {
        return PayrollConfig.round(basicSalary * PayrollConfig.DA_RATE);
    }

    @Override
    public double calculatePF() {
        return PayrollConfig.round(basicSalary * PayrollConfig.PF_RATE);
    }

    @Override
    public EmployeeType getEmployeeType() {
        return EmployeeType.FULL_TIME;
    }

    public double getBasicSalary() {
        return basicSalary;
    }

    public void setBasicSalary(double basicSalary) {
        this.basicSalary = basicSalary;
    }
}
