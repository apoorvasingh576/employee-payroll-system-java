package com.payroll.service;

import com.payroll.enums.Department;
import com.payroll.model.Employee;
import com.payroll.util.PayrollConfig;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class PayrollTask extends Thread {

    public record GeneratedPayslipEntry(
            int employeeId,
            String employeeName,
            String fileName,
            String text,
            SalaryBreakdown breakdown
    ) {
    }

    public record DepartmentResult(
            Department department,
            String departmentDisplayName,
            String workerName,
            int employeeCount,
            double totalGross,
            double totalNet,
            List<GeneratedPayslipEntry> payslips,
            List<String> savedFiles,
            String fileSaveError
    ) {
    }

    private final Department department;
    private final List<Employee> employees;
    private final Path saveDir;
    private final boolean postLoans;
    private final PayrollService payrollService;

    private DepartmentResult result;
    private int loansPosted;
    private double loanAmountPosted;

    public PayrollTask(
            Department department,
            List<Employee> employees,
            Path saveDir,
            boolean postLoans,
            PayrollService payrollService
    ) {
        super("PayrollWorker-" + department.name());
        this.department = department;
        this.employees = employees;
        this.saveDir = saveDir;
        this.postLoans = postLoans;
        this.payrollService = payrollService;
    }

    @Override
    public void run() {
        double totalGross = 0.0;
        double totalNet = 0.0;
        List<GeneratedPayslipEntry> payslips = new ArrayList<>();
        List<String> savedFiles = new ArrayList<>();
        String fileSaveError = null;
        int localLoansPosted = 0;
        double localLoanAmountPosted = 0.0;

        for (Employee emp : employees) {
            SalaryBreakdown breakdown = emp.calculateSalaryBreakdown();
            totalGross = PayrollConfig.roundCurrency(totalGross + breakdown.grossSalary());
            totalNet = PayrollConfig.roundCurrency(totalNet + breakdown.netSalary());

            String fileName = PayslipGenerator.getPayslipFileName(emp);
            String text = PayslipGenerator.formatPayslipText(emp);
            payslips.add(new GeneratedPayslipEntry(
                    emp.getEmployeeId(),
                    emp.getName(),
                    fileName,
                    text,
                    breakdown
            ));

            if (postLoans && breakdown.loanDeduction() > 0.0) {
                try {
                    PayrollService.PostAllLoansOutcome posted =
                            payrollService.postAllEmployeeLoanPayments(emp.getEmployeeId());
                    localLoansPosted += posted.postedCount();
                    localLoanAmountPosted = PayrollConfig.roundCurrency(
                            localLoanAmountPosted + posted.postedTotal()
                    );
                } catch (Exception ex) {
                    fileSaveError = ex.getMessage();
                }
            }

            if (saveDir != null) {
                try {
                    String savedPath = PayslipGenerator.saveToDisk(saveDir, fileName, text);
                    savedFiles.add(savedPath);
                } catch (Exception ex) {
                    fileSaveError = ex.getMessage();
                }
            }
        }

        this.loansPosted = localLoansPosted;
        this.loanAmountPosted = localLoanAmountPosted;
        this.result = new DepartmentResult(
                department,
                department.getDisplayName(),
                getName(),
                employees.size(),
                totalGross,
                totalNet,
                payslips,
                savedFiles,
                fileSaveError
        );
    }

    public DepartmentResult getResult() {
        return result;
    }

    public int getLoansPosted() {
        return loansPosted;
    }

    public double getLoanAmountPosted() {
        return loanAmountPosted;
    }
}
