package payroll.model;

import java.time.LocalDate;
import payroll.enums.Department;
import payroll.enums.Designation;
import payroll.enums.EmployeeType;
import payroll.util.PayrollConfig;

/**
 * Represents an Intern receiving a fixed monthly stipend with no HRA, DA, or PF deduction.
 */
public class Intern extends Employee {

    private double monthlyStipend;

    /**
     * Constructs an Intern instance.
     *
     * @param employeeId     unique employee ID
     * @param name           intern name
     * @param department     department
     * @param designation    designation
     * @param joiningDate    joining date
     * @param monthlyStipend fixed monthly stipend
     */
    public Intern(
            int employeeId,
            String name,
            Department department,
            Designation designation,
            LocalDate joiningDate,
            double monthlyStipend) {
        super(employeeId, name, department, designation, joiningDate);
        this.monthlyStipend = monthlyStipend;
    }

    @Override
    public double calculateBasic() {
        return PayrollConfig.round(monthlyStipend);
    }

    @Override
    public EmployeeType getEmployeeType() {
        return EmployeeType.INTERN;
    }

    public double getMonthlyStipend() {
        return monthlyStipend;
    }

    public void setMonthlyStipend(double monthlyStipend) {
        this.monthlyStipend = monthlyStipend;
    }
}
