package com.payroll.service;

import com.payroll.enums.Department;
import com.payroll.enums.Designation;
import com.payroll.enums.LoanStatus;
import com.payroll.exceptions.DuplicateEmployeeException;
import com.payroll.exceptions.EmployeeNotFoundException;
import com.payroll.exceptions.InvalidEmployeeDataException;
import com.payroll.model.FullTimeEmployee;
import com.payroll.model.Intern;
import com.payroll.model.LeaveDetails;
import com.payroll.model.LoanRecord;
import com.payroll.model.Manager;
import com.payroll.model.PartTimeEmployee;
import com.payroll.util.PayrollConfig;
import com.payroll.util.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PayrollServiceTest {

    private PayrollService service;

    @BeforeEach
    void setUp() {
        service = new PayrollService("target/test-payslips");
        service.clearAll();
    }

    @Test
    void startsEmptyAndLoadsSamplesIdempotently() {
        assertEquals(0, service.getAllEmployees().size());
        assertEquals(6, service.loadSampleEmployees());
        assertEquals(6, service.getAllEmployees().size());
        assertEquals(0, service.loadSampleEmployees());
        assertEquals(6, service.getAllEmployees().size());
    }

    @Test
    void computesFullTimeManagerPartTimeAndInternBreakdowns() {
        FullTimeEmployee ft = new FullTimeEmployee(
                1, "Aurora", "Asha Rao", Department.CSE, Designation.SOFTWARE_ENGINEER,
                "2024-01-10", 40000.0, new LeaveDetails(2, 1, 0, 0, 0), List.of()
        );
        SalaryBreakdown ftB = ft.calculateSalaryBreakdown();
        assertEquals(40000.0, ftB.basicPay());
        assertEquals(8000.0, ftB.hra());
        assertEquals(4000.0, ftB.da());
        assertEquals(52000.0, ftB.grossSalary());
        assertEquals(4800.0, ftB.pfDeduction());
        assertEquals(200.0, ftB.professionalTax());
        assertEquals(1450.0, ftB.incomeTax()); // (624000 - 600000)*0.1 + 15000 = 17400 / 12 = 1450
        assertEquals(45550.0, ftB.netSalary());

        Manager mgr = new Manager(
                2, "Aurora", "Ravi Menon", Department.CSE, Designation.ENGINEERING_MANAGER,
                "2022-05-01", 60000.0, 10000.0, 5000.0, new LeaveDetails(2, 1, 0, 0, 0), List.of()
        );
        SalaryBreakdown mgrB = mgr.calculateSalaryBreakdown();
        assertEquals(93000.0, mgrB.grossSalary());
        assertEquals(7200.0, mgrB.pfDeduction());
        assertEquals(10000.0, mgrB.managementAllowance());
        assertEquals(5000.0, mgrB.performanceBonus());

        PartTimeEmployee pt = new PartTimeEmployee(
                3, "Aurora", "Kiran Das", Department.ISE, Designation.LAB_INSTRUCTOR,
                "2025-01-01", 300.0, 80.0, new LeaveDetails(0, 0, 0, 0, 0), List.of()
        );
        SalaryBreakdown ptB = pt.calculateSalaryBreakdown();
        assertEquals(24000.0, ptB.grossSalary());
        assertEquals(0.0, ptB.hra());
        assertEquals(0.0, ptB.da());
        assertEquals(0.0, ptB.pfDeduction());
        assertEquals(200.0, ptB.professionalTax());
        assertEquals(0.0, ptB.incomeTax());
        assertEquals(23800.0, ptB.netSalary());

        Intern intern = new Intern(
                4, "Aurora", "Meena Paul", Department.ECE, Designation.INTERN_TRAINEE,
                "2026-02-01", 15000.0, new LeaveDetails(0, 0, 0, 0, 1), List.of()
        );
        SalaryBreakdown internB = intern.calculateSalaryBreakdown();
        assertEquals(15000.0, internB.grossSalary());
        assertEquals(0.0, internB.professionalTax());
        assertEquals(500.0, internB.leaveDeduction());
        assertEquals(14500.0, internB.netSalary());
    }

    @Test
    void rollsExcessPaidAndSickLeaveIntoUnpaidDeduction() {
        FullTimeEmployee emp = new FullTimeEmployee(
                10, "Aurora", "Vikram Rao", Department.MECH, Designation.SENIOR_ENGINEER,
                "2023-08-05", 50000.0, new LeaveDetails(2, 1, 2, 2, 1.5), List.of()
        );
        SalaryBreakdown b = emp.calculateSalaryBreakdown();
        assertEquals(1.0, b.excessUnpaidDays());
        assertEquals(2.5, b.totalUnpaidLeaveDays());
        double expectedDailyRate = PayrollConfig.roundCurrency(65000.0 / 30.0);
        assertEquals(PayrollConfig.roundCurrency(expectedDailyRate * 2.5), b.leaveDeduction());
    }

    @Test
    void capsMultipleLoansOldestFirstAndComputesReducingBalanceInterest() throws Exception {
        Intern intern = new Intern(
                20, "Aurora", "Neha Sen", Department.ADMIN, Designation.INTERN_TRAINEE,
                "2026-01-01", 10000.0, new LeaveDetails(0, 0, 0, 0, 0),
                List.of(
                        new LoanRecord("L1", "Primary Loan", 12000.0, 12.0, 7000.0, 12000.0,
                                "2026-01-01", LoanStatus.ACTIVE, 0, null),
                        new LoanRecord("L2", "Second Loan", 8000.0, 0.0, 5000.0, 8000.0,
                                "2026-02-01", LoanStatus.ACTIVE, 0, null)
                )
        );
        service.addEmployee(intern);

        SalaryBreakdown b = service.searchEmployeeById(20).breakdown();
        assertTrue(b.loanCapped());
        assertEquals(12000.0, b.scheduledLoanDeduction());
        assertEquals(10000.0, b.loanDeduction());
        assertEquals(2000.0, b.loanShortfall());
        assertEquals(0.0, b.netSalary());

        // L1 gets full 7000 (120 interest + 6880 principal -> 5120 remaining)
        LoanDeductionItem first = b.loanDeductions().get(0);
        assertEquals(120.0, first.interestPortion());
        assertEquals(6880.0, first.principalPortion());
        assertEquals(5120.0, first.projectedBalance());
        assertFalse(first.capped());

        // L2 gets capped at remaining 3000 net pay (2000 shortfall)
        LoanDeductionItem second = b.loanDeductions().get(1);
        assertEquals(3000.0, second.appliedAmount());
        assertEquals(2000.0, second.shortfallAmount());
        assertEquals(5000.0, second.projectedBalance());
        assertTrue(second.capped());

        // Posting L1 decrements balance and keeps L2 intact
        PayrollService.PostLoanOutcome posted = service.postEmployeeLoanPayment(20, "L1");
        assertEquals(7000.0, posted.postedAmount());
        assertFalse(posted.paidOff());
        assertEquals(5120.0, service.findEmployeeLoan(20, "L1").remainingBalance());
        assertEquals(1, service.findEmployeeLoan(20, "L1").paymentsCount());
    }

    @Test
    void clampsFinalLoanPaymentAndMarksPaidOff() throws Exception {
        FullTimeEmployee emp = new FullTimeEmployee(
                30, "Aurora", "Dev Iyer", Department.CSE, Designation.SOFTWARE_ENGINEER,
                "2024-01-01", 40000.0, new LeaveDetails(2, 1, 0, 0, 0),
                List.of(new LoanRecord("L-FINAL", "Advance", 5000.0, 0.0, 3000.0, 1200.0,
                        "2026-06-01", LoanStatus.ACTIVE, 1, null))
        );
        service.addEmployee(emp);

        PayrollService.PostLoanOutcome out = service.postEmployeeLoanPayment(30, "L-FINAL");
        assertEquals(1200.0, out.postedAmount());
        assertTrue(out.paidOff());
        assertEquals(LoanStatus.PAID_OFF, service.findEmployeeLoan(30, "L-FINAL").status());
        assertEquals(0.0, service.findEmployeeLoan(30, "L-FINAL").remainingBalance());
    }

    @Test
    void rejectsDuplicateMissingAndInvalidRecords() throws Exception {
        service.loadSampleEmployees();
        FullTimeEmployee dup = new FullTimeEmployee(
                101, "Aurora", "Dup User", Department.CSE, Designation.SOFTWARE_ENGINEER,
                "2024-01-01", 30000.0, null, List.of()
        );
        assertThrows(DuplicateEmployeeException.class, () -> service.addEmployee(dup));
        assertThrows(EmployeeNotFoundException.class, () -> service.searchEmployeeById(999));
        assertThrows(InvalidEmployeeDataException.class, () -> Validator.parseEmployeeId("abc"));
        assertThrows(InvalidEmployeeDataException.class, () -> Validator.validateHoursWorked(800));
        assertThrows(InvalidEmployeeDataException.class, () -> Validator.validateLeaveDays(1.25, "Paid leave"));
    }

    @Test
    void processesDepartmentPayrollConcurrentlyAndSavesPayslips(@TempDir Path tempDir) throws Exception {
        PayrollService tempService = new PayrollService(tempDir.toString());
        tempService.loadSampleEmployees();

        double balanceBefore = tempService.findEmployeeLoan(101, "LN-101-A").remainingBalance();

        PayrollService.DepartmentPayrollSummary dryRun =
                tempService.processDepartmentPayroll(null, true, false);
        assertEquals(6, dryRun.totalEmployeesProcessed());
        assertEquals(5, dryRun.departmentResults().size());
        assertEquals(0, dryRun.totalLoansPosted());
        assertEquals(balanceBefore, tempService.findEmployeeLoan(101, "LN-101-A").remainingBalance());

        Path expectedFile = tempDir.resolve("payslip_101_Aarav_Sharma.txt");
        assertTrue(Files.exists(expectedFile));
        String content = Files.readString(expectedFile);
        assertTrue(content.contains("NET PAYABLE SALARY (INR)"));
        assertTrue(content.contains("Laptop & Home Office Loan"));

        PayrollService.DepartmentPayrollSummary postedRun =
                tempService.processDepartmentPayroll(Department.CSE, false, true);
        assertEquals(2, postedRun.totalEmployeesProcessed());
        assertEquals(1, postedRun.totalLoansPosted());
        assertEquals(35000.0, tempService.findEmployeeLoan(101, "LN-101-A").remainingBalance());
    }
}
