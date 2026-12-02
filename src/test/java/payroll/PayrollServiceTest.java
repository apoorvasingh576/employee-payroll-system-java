package payroll;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import payroll.enums.Department;
import payroll.enums.Designation;
import payroll.exceptions.DuplicateEmployeeException;
import payroll.exceptions.EmployeeNotFoundException;
import payroll.model.FullTimeEmployee;
import payroll.model.PartTimeEmployee;
import payroll.service.PayrollService;

class PayrollServiceTest {

    private PayrollService service;

    @BeforeEach
    void setUp() {
        service = new PayrollService();
    }

    @Test
    void crudOperationsAndTotalPayrollWorkEndToEnd() throws Exception {
        FullTimeEmployee ft = new FullTimeEmployee(
                101, "Aarav Sharma", Department.CSE, Designation.SOFTWARE_ENGINEER,
                LocalDate.of(2024, 6, 15), 40000.0);
        PartTimeEmployee pt = new PartTimeEmployee(
                103, "Kiran Kumar", Department.ISE, Designation.LAB_INSTRUCTOR,
                LocalDate.of(2025, 1, 20), 300.0, 80.0);

        service.addEmployee(ft);
        service.addEmployee(pt);

        assertEquals(2, service.getEmployeeCount());
        assertEquals(69350.00, service.calculateTotalNetPayroll(), 0.01);

        assertThrows(DuplicateEmployeeException.class, () -> service.addEmployee(ft));

        ft.setBasicSalary(50000.0);
        service.updateEmployee(ft);
        assertEquals(50000.0, ((FullTimeEmployee) service.searchEmployeeById(101)).getBasicSalary(), 0.01);

        service.deleteEmployee(103);
        assertEquals(1, service.getEmployeeCount());
        assertThrows(EmployeeNotFoundException.class, () -> service.searchEmployeeById(103));
    }

    @Test
    void loadSampleEmployeesPopulatesAllCategoriesIdempotently() {
        int firstLoad = service.loadSampleEmployees();
        int secondLoad = service.loadSampleEmployees();

        assertEquals(6, firstLoad);
        assertEquals(0, secondLoad);
        assertTrue(service.employeeExists(101));
        assertTrue(service.employeeExists(106));
    }
}
