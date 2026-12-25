package com.payroll.service;

import com.payroll.enums.Department;
import com.payroll.enums.Designation;
import com.payroll.enums.LoanStatus;
import com.payroll.exceptions.DuplicateEmployeeException;
import com.payroll.exceptions.EmployeeNotFoundException;
import com.payroll.exceptions.InvalidEmployeeDataException;
import com.payroll.model.Employee;
import com.payroll.model.FullTimeEmployee;
import com.payroll.model.Intern;
import com.payroll.model.LeaveDetails;
import com.payroll.model.LoanRecord;
import com.payroll.model.Manager;
import com.payroll.model.PartTimeEmployee;
import com.payroll.repository.Repository;
import com.payroll.util.PayrollConfig;
import com.payroll.util.Validator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PayrollService {

    public record EmployeeWithSalary(Employee employee, SalaryBreakdown breakdown) {
    }

    public record PayslipResult(Employee employee, String fileName, String text, SalaryBreakdown breakdown) {
    }

    public record AddLoanOutcome(Employee employee, SalaryBreakdown breakdown, LoanRecord loan) {
    }

    public record PostLoanOutcome(
            Employee employee,
            SalaryBreakdown breakdown,
            double postedAmount,
            String loanLabel,
            boolean paidOff
    ) {
    }

    public record PostAllLoansOutcome(
            Employee employee,
            SalaryBreakdown breakdown,
            int postedCount,
            double postedTotal
    ) {
    }

    public record DepartmentPayrollSummary(
            List<PayrollTask.DepartmentResult> departmentResults,
            int totalEmployeesProcessed,
            double overallGrossExpenditure,
            double overallNetExpenditure,
            int totalLoansPosted,
            double totalLoanAmountPosted
    ) {
    }

    private final Repository<Employee> repository = new Repository<>();
    private final Object mutationLock = new Object();
    private final Path payslipsDir;

    public PayrollService(@Value("${payroll.payslips-dir:payslips}") String payslipsDir) {
        this.payslipsDir = Path.of(payslipsDir);
    }

    public Path getPayslipsDir() {
        return payslipsDir;
    }

    public EmployeeWithSalary addEmployee(Employee employee)
            throws DuplicateEmployeeException, InvalidEmployeeDataException {
        synchronized (mutationLock) {
            repository.add(employee);
            return new EmployeeWithSalary(employee, employee.calculateSalaryBreakdown());
        }
    }

    public List<EmployeeWithSalary> getAllEmployees() {
        return repository.getAll().stream()
                .map(emp -> new EmployeeWithSalary(emp, emp.calculateSalaryBreakdown()))
                .toList();
    }

    public EmployeeWithSalary searchEmployeeById(int employeeId) throws EmployeeNotFoundException {
        Employee employee = repository.find(employeeId);
        return new EmployeeWithSalary(employee, employee.calculateSalaryBreakdown());
    }

    public EmployeeWithSalary updateEmployee(Employee updatedEmployee)
            throws EmployeeNotFoundException, InvalidEmployeeDataException {
        synchronized (mutationLock) {
            repository.update(updatedEmployee);
            return new EmployeeWithSalary(updatedEmployee, updatedEmployee.calculateSalaryBreakdown());
        }
    }

    public EmployeeWithSalary updateEmployeeLeave(int employeeId, LeaveDetails leave)
            throws EmployeeNotFoundException, InvalidEmployeeDataException {
        synchronized (mutationLock) {
            Employee existing = repository.find(employeeId);
            Employee updated = existing.withLeave(leave);
            repository.update(updated);
            return new EmployeeWithSalary(updated, updated.calculateSalaryBreakdown());
        }
    }

    public AddLoanOutcome addEmployeeLoan(int employeeId, Validator.LoanCreateInput input)
            throws EmployeeNotFoundException, InvalidEmployeeDataException {
        synchronized (mutationLock) {
            Employee existing = repository.find(employeeId);
            String shortId = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
            LoanRecord loan = new LoanRecord(
                    "LN-" + employeeId + "-" + shortId,
                    input.label(),
                    input.principal(),
                    input.annualInterestRate(),
                    input.monthlyEmi(),
                    input.remainingBalance(),
                    input.startDate(),
                    input.remainingBalance() <= 0.0 ? LoanStatus.PAID_OFF : LoanStatus.ACTIVE,
                    0,
                    null
            );
            List<LoanRecord> nextLoans = new ArrayList<>(existing.getLoans());
            nextLoans.add(loan);
            Employee updated = existing.withLoans(nextLoans);
            repository.update(updated);
            return new AddLoanOutcome(updated, updated.calculateSalaryBreakdown(), loan);
        }
    }

    public LoanRecord findEmployeeLoan(int employeeId, String loanId)
            throws EmployeeNotFoundException, InvalidEmployeeDataException {
        Employee existing = repository.find(employeeId);
        return existing.getLoans().stream()
                .filter(item -> item.id().equals(loanId))
                .findFirst()
                .orElseThrow(() -> new InvalidEmployeeDataException(
                        "No loan found with ID '" + loanId + "' for employee #" + employeeId + "."
                ));
    }

    public EmployeeWithSalary updateEmployeeLoan(int employeeId, LoanRecord updatedLoan)
            throws EmployeeNotFoundException, InvalidEmployeeDataException {
        synchronized (mutationLock) {
            Employee existing = repository.find(employeeId);
            List<LoanRecord> loans = existing.getLoans();
            boolean found = loans.stream().anyMatch(item -> item.id().equals(updatedLoan.id()));
            if (!found) {
                throw new InvalidEmployeeDataException(
                        "No loan found with ID '" + updatedLoan.id() + "' for employee #" + employeeId + "."
                );
            }
            List<LoanRecord> nextLoans = loans.stream()
                    .map(item -> item.id().equals(updatedLoan.id()) ? updatedLoan : item)
                    .toList();
            Employee updated = existing.withLoans(nextLoans);
            repository.update(updated);
            return new EmployeeWithSalary(updated, updated.calculateSalaryBreakdown());
        }
    }

    public EmployeeWithSalary deleteEmployeeLoan(int employeeId, String loanId)
            throws EmployeeNotFoundException, InvalidEmployeeDataException {
        synchronized (mutationLock) {
            Employee existing = repository.find(employeeId);
            List<LoanRecord> loans = existing.getLoans();
            boolean found = loans.stream().anyMatch(item -> item.id().equals(loanId));
            if (!found) {
                throw new InvalidEmployeeDataException(
                        "No loan found with ID '" + loanId + "' for employee #" + employeeId + "."
                );
            }
            List<LoanRecord> nextLoans = loans.stream()
                    .filter(item -> !item.id().equals(loanId))
                    .toList();
            Employee updated = existing.withLoans(nextLoans);
            repository.update(updated);
            return new EmployeeWithSalary(updated, updated.calculateSalaryBreakdown());
        }
    }

    public PostLoanOutcome postEmployeeLoanPayment(int employeeId, String loanId)
            throws EmployeeNotFoundException, InvalidEmployeeDataException {
        synchronized (mutationLock) {
            Employee existing = repository.find(employeeId);
            SalaryBreakdown currentBreakdown = existing.calculateSalaryBreakdown();
            LoanRecord target = existing.getLoans().stream()
                    .filter(item -> item.id().equals(loanId))
                    .findFirst()
                    .orElseThrow(() -> new InvalidEmployeeDataException(
                            "No loan found with ID '" + loanId + "' for employee #" + employeeId + "."
                    ));

            LoanDeductionItem deductionItem = currentBreakdown.loanDeductions().stream()
                    .filter(item -> item.loanId().equals(loanId))
                    .findFirst()
                    .orElse(null);

            if (deductionItem == null || target.status() != LoanStatus.ACTIVE || target.remainingBalance() <= 0.0) {
                throw new InvalidEmployeeDataException(
                        "Loan '" + target.label() + "' is not active or has no remaining balance."
                );
            }
            if (deductionItem.appliedAmount() <= 0.0) {
                throw new InvalidEmployeeDataException(
                        "Cannot post EMI for '" + target.label()
                                + "' because remaining net pay after statutory and leave deductions is INR 0.00."
                );
            }

            String today = LocalDate.now().toString();
            boolean paidOff = deductionItem.projectedBalance() <= 0.0;
            List<LoanRecord> nextLoans = existing.getLoans().stream()
                    .map(item -> item.id().equals(loanId)
                            ? item.withPaymentPosted(deductionItem.projectedBalance(), today)
                            : item)
                    .toList();

            Employee updated = existing.withLoans(nextLoans);
            repository.update(updated);
            return new PostLoanOutcome(
                    updated,
                    updated.calculateSalaryBreakdown(),
                    deductionItem.appliedAmount(),
                    target.label(),
                    paidOff
            );
        }
    }

    public PostAllLoansOutcome postAllEmployeeLoanPayments(int employeeId)
            throws EmployeeNotFoundException, InvalidEmployeeDataException {
        synchronized (mutationLock) {
            Employee existing = repository.find(employeeId);
            SalaryBreakdown currentBreakdown = existing.calculateSalaryBreakdown();
            Map<String, LoanDeductionItem> deductionMap = currentBreakdown.loanDeductions().stream()
                    .filter(item -> item.appliedAmount() > 0.0)
                    .collect(Collectors.toMap(LoanDeductionItem::loanId, item -> item));

            if (deductionMap.isEmpty()) {
                throw new InvalidEmployeeDataException(
                        "No active loan EMIs can be posted for this employee (check loan status or remaining net pay)."
                );
            }

            String today = LocalDate.now().toString();
            int postedCount = 0;
            double postedTotal = 0.0;
            List<LoanRecord> nextLoans = new ArrayList<>();

            for (LoanRecord item : existing.getLoans()) {
                LoanDeductionItem ded = deductionMap.get(item.id());
                if (ded == null) {
                    nextLoans.add(item);
                } else {
                    postedCount++;
                    postedTotal = PayrollConfig.roundCurrency(postedTotal + ded.appliedAmount());
                    nextLoans.add(item.withPaymentPosted(ded.projectedBalance(), today));
                }
            }

            Employee updated = existing.withLoans(nextLoans);
            repository.update(updated);
            return new PostAllLoansOutcome(updated, updated.calculateSalaryBreakdown(), postedCount, postedTotal);
        }
    }

    public Employee deleteEmployee(int employeeId) throws EmployeeNotFoundException {
        synchronized (mutationLock) {
            return repository.remove(employeeId);
        }
    }

    public double calculateTotalGrossPayroll() {
        double total = 0.0;
        for (Employee employee : repository.getAll()) {
            total = PayrollConfig.roundCurrency(total + employee.calculateGrossSalary());
        }
        return total;
    }

    public double calculateTotalNetPayroll() {
        double total = 0.0;
        for (Employee employee : repository.getAll()) {
            total = PayrollConfig.roundCurrency(total + employee.calculateNetSalary());
        }
        return total;
    }

    public PayslipResult generateIndividualPayslip(int employeeId) throws EmployeeNotFoundException {
        Employee employee = repository.find(employeeId);
        return new PayslipResult(
                employee,
                PayslipGenerator.getPayslipFileName(employee),
                PayslipGenerator.formatPayslipText(employee),
                employee.calculateSalaryBreakdown()
        );
    }

    public DepartmentPayrollSummary processDepartmentPayroll(
            Department targetDepartment,
            boolean saveFiles,
            boolean postLoans
    ) {
        List<PayrollTask> tasks = new ArrayList<>();
        Path saveDir = saveFiles ? this.payslipsDir : null;

        if (targetDepartment != null) {
            List<Employee> deptEmployees = repository.findByDepartment(targetDepartment);
            if (!deptEmployees.isEmpty()) {
                tasks.add(new PayrollTask(targetDepartment, deptEmployees, saveDir, postLoans, this));
            }
        } else {
            for (Department dept : Department.values()) {
                List<Employee> deptEmployees = repository.findByDepartment(dept);
                if (!deptEmployees.isEmpty()) {
                    tasks.add(new PayrollTask(dept, deptEmployees, saveDir, postLoans, this));
                }
            }
        }

        for (PayrollTask task : tasks) {
            task.start();
        }

        List<PayrollTask.DepartmentResult> results = new ArrayList<>();
        int totalEmployeesProcessed = 0;
        double overallGrossExpenditure = 0.0;
        double overallNetExpenditure = 0.0;
        int totalLoansPosted = 0;
        double totalLoanAmountPosted = 0.0;

        for (PayrollTask task : tasks) {
            try {
                task.join();
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Department payroll processing was interrupted.", ex);
            }
            PayrollTask.DepartmentResult result = task.getResult();
            if (result != null) {
                results.add(result);
                totalEmployeesProcessed += result.employeeCount();
                overallGrossExpenditure = PayrollConfig.roundCurrency(overallGrossExpenditure + result.totalGross());
                overallNetExpenditure = PayrollConfig.roundCurrency(overallNetExpenditure + result.totalNet());
                totalLoansPosted += task.getLoansPosted();
                totalLoanAmountPosted = PayrollConfig.roundCurrency(totalLoanAmountPosted + task.getLoanAmountPosted());
            }
        }

        return new DepartmentPayrollSummary(
                results,
                totalEmployeesProcessed,
                overallGrossExpenditure,
                overallNetExpenditure,
                totalLoansPosted,
                totalLoanAmountPosted
        );
    }

    public int loadSampleEmployees() {
        List<Employee> samples = createSampleEmployees();
        int added = 0;
        synchronized (mutationLock) {
            for (Employee sample : samples) {
                if (!repository.exists(sample.getEmployeeId())) {
                    try {
                        repository.add(sample);
                        added++;
                    } catch (DuplicateEmployeeException | InvalidEmployeeDataException ignored) {
                        // Idempotent sample loading skips existing records safely.
                    }
                }
            }
        }
        return added;
    }

    public void clearAll() {
        synchronized (mutationLock) {
            repository.clear();
        }
    }

    private List<Employee> createSampleEmployees() {
        return List.of(
                new FullTimeEmployee(
                        101,
                        "Vertex Labs",
                        "Aarav Sharma",
                        Department.CSE,
                        Designation.SOFTWARE_ENGINEER,
                        "2024-06-15",
                        40000.0,
                        new LeaveDetails(2, 1, 1, 0, 0),
                        List.of(new LoanRecord(
                                "LN-101-A",
                                "Laptop & Home Office Loan",
                                60000.0,
                                0.0,
                                5000.0,
                                40000.0,
                                "2026-08-01",
                                LoanStatus.ACTIVE,
                                4,
                                null
                        ))
                ),
                new Manager(
                        102,
                        "Vertex Labs",
                        "Diya Nair",
                        Department.CSE,
                        Designation.ENGINEERING_MANAGER,
                        "2022-03-10",
                        60000.0,
                        10000.0,
                        5000.0,
                        new LeaveDetails(2, 1, 2, 1, 0),
                        List.of()
                ),
                new PartTimeEmployee(
                        103,
                        "Meridian Tech",
                        "Kiran Kumar",
                        Department.ISE,
                        Designation.LAB_INSTRUCTOR,
                        "2025-01-20",
                        300.0,
                        80.0,
                        new LeaveDetails(0, 0, 0, 0, 0),
                        List.of()
                ),
                new Intern(
                        104,
                        "Meridian Tech",
                        "Sneha Reddy",
                        Department.ECE,
                        Designation.INTERN_TRAINEE,
                        "2026-02-01",
                        15000.0,
                        new LeaveDetails(0, 0, 0, 0, 1),
                        List.of()
                ),
                new FullTimeEmployee(
                        105,
                        "Apex Systems",
                        "Vikram Rao",
                        Department.MECH,
                        Designation.SENIOR_ENGINEER,
                        "2023-08-05",
                        50000.0,
                        new LeaveDetails(2, 1, 2, 2, 0),
                        List.of(
                                new LoanRecord(
                                        "LN-105-A",
                                        "Vehicle Loan",
                                        180000.0,
                                        9.5,
                                        6500.0,
                                        145000.0,
                                        "2026-05-01",
                                        LoanStatus.ACTIVE,
                                        6,
                                        null
                                ),
                                new LoanRecord(
                                        "LN-105-B",
                                        "Salary Advance",
                                        15000.0,
                                        0.0,
                                        3000.0,
                                        9000.0,
                                        "2026-10-01",
                                        LoanStatus.ACTIVE,
                                        2,
                                        null
                                )
                        )
                ),
                new Manager(
                        106,
                        "Apex Systems",
                        "Meera Iyer",
                        Department.ADMIN,
                        Designation.HR_EXECUTIVE,
                        "2021-11-12",
                        45000.0,
                        6000.0,
                        4000.0,
                        new LeaveDetails(2, 1, 0, 0, 0),
                        List.of()
                )
        );
    }
}
