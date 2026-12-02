package payroll;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import payroll.enums.Department;
import payroll.enums.Designation;
import payroll.enums.EmployeeType;
import payroll.model.Employee;
import payroll.model.FullTimeEmployee;
import payroll.model.Intern;
import payroll.model.Manager;
import payroll.model.PartTimeEmployee;
import payroll.service.Payable;

class EmployeeHierarchyTest {

    @Test
    void fullTimeEmployeeCalculatesExpectedSalaryBreakdown() {
        Employee emp = new FullTimeEmployee(
                101,
                "Aarav Sharma",
                Department.CSE,
                Designation.SOFTWARE_ENGINEER,
                LocalDate.of(2024, 6, 15),
                40000.00);

        assertEquals(EmployeeType.FULL_TIME, emp.getEmployeeType());
        assertEquals(40000.00, emp.calculateBasic(), 0.01);
        assertEquals(8000.00, emp.calculateHRA(), 0.01);
        assertEquals(4000.00, emp.calculateDA(), 0.01);
        assertEquals(52000.00, emp.calculateGrossSalary(), 0.01);
        assertEquals(4800.00, emp.calculatePF(), 0.01);
        assertEquals(200.00, emp.calculateProfessionalTax(), 0.01);
        assertEquals(1450.00, emp.calculateIncomeTax(), 0.01);
        assertEquals(45550.00, emp.calculateNetSalary(), 0.01);
    }

    @Test
    void partTimeEmployeeCalculatesHourlyPayWithoutHraDaOrPf() {
        Employee emp = new PartTimeEmployee(
                103,
                "Kiran Kumar",
                Department.ISE,
                Designation.LAB_INSTRUCTOR,
                LocalDate.of(2025, 1, 20),
                300.00,
                80.0);

        assertEquals(EmployeeType.PART_TIME, emp.getEmployeeType());
        assertEquals(24000.00, emp.calculateBasic(), 0.01);
        assertEquals(0.00, emp.calculateHRA(), 0.01);
        assertEquals(0.00, emp.calculateDA(), 0.01);
        assertEquals(24000.00, emp.calculateGrossSalary(), 0.01);
        assertEquals(0.00, emp.calculatePF(), 0.01);
        assertEquals(200.00, emp.calculateProfessionalTax(), 0.01);
        assertEquals(0.00, emp.calculateIncomeTax(), 0.01);
        assertEquals(23800.00, emp.calculateNetSalary(), 0.01);
    }

    @Test
    void managerOverridesGrossSalaryWithAllowanceAndBonus() {
        Employee emp = new Manager(
                102,
                "Diya Nair",
                Department.CSE,
                Designation.ENGINEERING_MANAGER,
                LocalDate.of(2022, 3, 10),
                60000.00,
                10000.00,
                5000.00);

        assertEquals(EmployeeType.MANAGER, emp.getEmployeeType());
        assertEquals(60000.00, emp.calculateBasic(), 0.01);
        assertEquals(12000.00, emp.calculateHRA(), 0.01);
        assertEquals(6000.00, emp.calculateDA(), 0.01);
        assertEquals(93000.00, emp.calculateGrossSalary(), 0.01);
        assertEquals(7200.00, emp.calculatePF(), 0.01);
        assertEquals(200.00, emp.calculateProfessionalTax(), 0.01);
        assertEquals(6033.33, emp.calculateIncomeTax(), 0.01);
        assertEquals(79566.67, emp.calculateNetSalary(), 0.01);
    }

    @Test
    void internReceivesFixedStipendWithNoPfDeduction() {
        Employee emp = new Intern(
                104,
                "Sneha Reddy",
                Department.ECE,
                Designation.INTERN_TRAINEE,
                LocalDate.of(2026, 2, 1),
                15000.00);

        assertEquals(EmployeeType.INTERN, emp.getEmployeeType());
        assertEquals(15000.00, emp.calculateBasic(), 0.01);
        assertEquals(0.00, emp.calculateHRA(), 0.01);
        assertEquals(0.00, emp.calculateDA(), 0.01);
        assertEquals(0.00, emp.calculatePF(), 0.01);
        assertEquals(0.00, emp.calculateProfessionalTax(), 0.01);
        assertEquals(0.00, emp.calculateIncomeTax(), 0.01);
        assertEquals(15000.00, emp.calculateNetSalary(), 0.01);
    }

    @Test
    void polymorphicPayableArrayDispatchesCorrectImplementations() {
        Payable[] payables = {
            new FullTimeEmployee(1, "A", Department.CSE, Designation.SOFTWARE_ENGINEER, LocalDate.of(2024, 1, 1), 40000),
            new PartTimeEmployee(2, "B", Department.ISE, Designation.LAB_INSTRUCTOR, LocalDate.of(2024, 1, 1), 300, 80),
            new Manager(3, "C", Department.CSE, Designation.PROJECT_MANAGER, LocalDate.of(2024, 1, 1), 60000, 10000, 5000),
            new Intern(4, "D", Department.ADMIN, Designation.INTERN_TRAINEE, LocalDate.of(2024, 1, 1), 15000)
        };

        assertEquals(45550.00, payables[0].calculateNetSalary(), 0.01);
        assertEquals(23800.00, payables[1].calculateNetSalary(), 0.01);
        assertEquals(79566.67, payables[2].calculateNetSalary(), 0.01);
        assertEquals(15000.00, payables[3].calculateNetSalary(), 0.01);
    }
}
