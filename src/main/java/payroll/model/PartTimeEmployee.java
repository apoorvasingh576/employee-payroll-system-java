package payroll.model;

import java.time.LocalDate;
import payroll.enums.Department;
import payroll.enums.Designation;
import payroll.enums.EmployeeType;
import payroll.util.PayrollConfig;

/**
 * Represents a part-time employee paid on an hourly basis.
 * Basic pay equals hourly rate multiplied by hours worked; no HRA, DA, or PF applies.
 */
public class PartTimeEmployee extends Employee {

    private double hourlyRate;
    private double hoursWorked;

    /**
     * Constructs a PartTimeEmployee instance.
     *
     * @param employeeId  unique employee ID
     * @param name        employee name
     * @param department  department
     * @param designation designation
     * @param joiningDate joining date
     * @param hourlyRate  pay per hour
     * @param hoursWorked total hours worked in the month
     */
    public PartTimeEmployee(
            int employeeId,
            String name,
            Department department,
            Designation designation,
            LocalDate joiningDate,
            double hourlyRate,
            double hoursWorked) {
        super(employeeId, name, department, designation, joiningDate);
        this.hourlyRate = hourlyRate;
        this.hoursWorked = hoursWorked;
    }

    @Override
    public double calculateBasic() {
        return PayrollConfig.round(hourlyRate * hoursWorked);
    }

    @Override
    public EmployeeType getEmployeeType() {
        return EmployeeType.PART_TIME;
    }

    public double getHourlyRate() {
        return hourlyRate;
    }

    public void setHourlyRate(double hourlyRate) {
        this.hourlyRate = hourlyRate;
    }

    public double getHoursWorked() {
        return hoursWorked;
    }

    public void setHoursWorked(double hoursWorked) {
        this.hoursWorked = hoursWorked;
    }
}
