package payroll;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import payroll.enums.Department;
import payroll.enums.Designation;
import payroll.model.FullTimeEmployee;
import payroll.model.Manager;
import payroll.service.PayrollService;
import payroll.service.PayrollService.DepartmentPayrollSummary;
import payroll.service.PayrollService.DepartmentResult;

class PayslipAndThreadTest {

    @TempDir
    Path tempDir;

    @Test
    void individualPayslipContainsRequiredFieldsAndSavesToFile() throws Exception {
        PayrollService service = new PayrollService();
        Manager manager = new Manager(
                102,
                "Diya Nair",
                Department.CSE,
                Designation.ENGINEERING_MANAGER,
                LocalDate.of(2022, 3, 10),
                60000.00,
                10000.00,
                5000.00);
        service.addEmployee(manager);

        String payslip = service.generateIndividualPayslip(102);
        assertTrue(payslip.contains("Aurora Infotech Pvt. Ltd."));
        assertTrue(payslip.contains("Employee ID      : 102"));
        assertTrue(payslip.contains("Diya Nair"));
        assertTrue(payslip.contains("Management Allowance"));
        assertTrue(payslip.contains("Performance Bonus"));
        assertTrue(payslip.contains("93000.00"));
        assertTrue(payslip.contains("79566.67"));

        Path saved = service.saveIndividualPayslip(102, tempDir);
        assertTrue(Files.exists(saved));
        String fileContent = Files.readString(saved);
        assertEquals(payslip, fileContent);
    }

    @Test
    void departmentPayrollProcessesMultipleCseEmployeesAndAllDepartmentsConcurrently() throws Exception {
        PayrollService service = new PayrollService();
        service.loadSampleEmployees();
        // Add an extra CSE employee to verify multi-employee department aggregation
        service.addEmployee(new FullTimeEmployee(
                107,
                "Rohan Verma",
                Department.CSE,
                Designation.TECH_LEAD,
                LocalDate.of(2023, 4, 1),
                40000.00));

        DepartmentPayrollSummary cseOnly = service.processDepartmentPayroll(Department.CSE, false, null);
        assertEquals(1, cseOnly.departmentResults().size());
        DepartmentResult cseResult = cseOnly.departmentResults().get(0);
        assertEquals(3, cseResult.employeeCount());
        assertEquals("PayrollThread-CSE", cseResult.threadName());
        assertEquals(197000.00, cseResult.totalGross(), 0.01); // 52000 + 93000 + 52000
        assertEquals(170666.67, cseResult.totalNet(), 0.01);  // 45550 + 79566.67 + 45550

        DepartmentPayrollSummary allDepts = service.processDepartmentPayroll(null, true, tempDir);
        assertEquals(5, allDepts.departmentResults().size());
        assertEquals(7, allDepts.totalEmployeesProcessed());
        assertFalse(allDepts.departmentResults().isEmpty());
        for (DepartmentResult result : allDepts.departmentResults()) {
            assertNull(result.fileSaveError());
            assertEquals(result.employeeCount(), result.savedFiles().size());
        }
    }
}
