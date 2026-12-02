package payroll.service;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import payroll.enums.Department;
import payroll.enums.Designation;
import payroll.exceptions.DuplicateEmployeeException;
import payroll.exceptions.EmployeeNotFoundException;
import payroll.exceptions.InvalidEmployeeDataException;
import payroll.model.Employee;
import payroll.model.FullTimeEmployee;
import payroll.model.Intern;
import payroll.model.Manager;
import payroll.model.PartTimeEmployee;
import payroll.repository.Repository;
import payroll.util.PayrollConfig;

/**
 * Core business service coordinating employee CRUD operations, polymorphic
 * salary calculations, individual payslip generation, and multithreaded
 * department-wise payroll processing.
 */
public class PayrollService {

    private final Repository<Employee> repository;
    private final PayslipGenerator payslipGenerator;

    public PayrollService() {
        this(new Repository<>(), new PayslipGenerator());
    }

    public PayrollService(Repository<Employee> repository, PayslipGenerator payslipGenerator) {
        this.repository = repository;
        this.payslipGenerator = payslipGenerator;
    }

    public void addEmployee(Employee employee)
            throws InvalidEmployeeDataException, DuplicateEmployeeException {
        repository.add(employee);
    }

    public List<Employee> getAllEmployees() {
        return repository.getAll();
    }

    public Employee searchEmployeeById(int employeeId) throws EmployeeNotFoundException {
        return repository.find(employeeId);
    }

    public void updateEmployee(Employee updatedEmployee)
            throws InvalidEmployeeDataException, EmployeeNotFoundException {
        repository.update(updatedEmployee);
    }

    public Employee deleteEmployee(int employeeId) throws EmployeeNotFoundException {
        return repository.remove(employeeId);
    }

    public List<Employee> getEmployeesByDepartment(Department department) {
        return repository.findByDepartment(department);
    }

    public boolean employeeExists(int employeeId) {
        return repository.exists(employeeId);
    }

    public int getEmployeeCount() {
        return repository.size();
    }

    public PayslipGenerator getPayslipGenerator() {
        return payslipGenerator;
    }

    /**
     * Computes overall net payroll expenditure across all stored employees
     * using {@link Payable#calculateNetSalary()} via {@link Employee} references.
     */
    public double calculateTotalNetPayroll() {
        double total = 0.0;
        for (Payable payable : repository.getAll()) {
            total = PayrollConfig.round(total + payable.calculateNetSalary());
        }
        return total;
    }

    /**
     * Formats an individual employee's payslip.
     */
    public String generateIndividualPayslip(int employeeId) throws EmployeeNotFoundException {
        Employee employee = repository.find(employeeId);
        return payslipGenerator.formatPayslip(employee);
    }

    /**
     * Generates and saves an individual employee's payslip to disk.
     */
    public Path saveIndividualPayslip(int employeeId, Path outputDir)
            throws EmployeeNotFoundException, IOException {
        Employee employee = repository.find(employeeId);
        return payslipGenerator.savePayslipToFile(employee, outputDir);
    }

    /**
     * Runs concurrent department-wise payroll processing using one {@link PayrollTask}
     * thread per department. Calls {@code start()} on each thread, then {@code join()}
     * on all threads before aggregating the final totals.
     *
     * @param targetDepartment specific department to process, or {@code null} for all non-empty departments
     * @param saveToFiles      whether generated payslips should be saved to disk
     * @param outputDir        directory for saved payslips when {@code saveToFiles} is true
     * @return aggregated {@link DepartmentPayrollSummary}
     * @throws InterruptedException if the current thread is interrupted while waiting for workers
     */
    public DepartmentPayrollSummary processDepartmentPayroll(
            Department targetDepartment, boolean saveToFiles, Path outputDir)
            throws InterruptedException {

        Map<Department, List<Employee>> grouped = new LinkedHashMap<>();
        if (targetDepartment != null) {
            List<Employee> deptEmployees = repository.findByDepartment(targetDepartment);
            if (!deptEmployees.isEmpty()) {
                grouped.put(targetDepartment, deptEmployees);
            }
        } else {
            for (Department dept : Department.values()) {
                List<Employee> deptEmployees = repository.findByDepartment(dept);
                if (!deptEmployees.isEmpty()) {
                    grouped.put(dept, deptEmployees);
                }
            }
        }

        List<PayrollTask> tasks = new ArrayList<>();
        for (Map.Entry<Department, List<Employee>> entry : grouped.entrySet()) {
            PayrollTask task = new PayrollTask(
                    entry.getKey(),
                    entry.getValue(),
                    payslipGenerator,
                    saveToFiles,
                    outputDir);
            tasks.add(task);
        }

        // Start all department worker threads concurrently
        for (PayrollTask task : tasks) {
            task.start();
        }

        // Wait for all worker threads to complete before combining results
        for (PayrollTask task : tasks) {
            task.join();
        }

        List<DepartmentResult> departmentResults = new ArrayList<>();
        double overallGross = 0.0;
        double overallNet = 0.0;
        int totalEmployees = 0;

        for (PayrollTask task : tasks) {
            overallGross = PayrollConfig.round(overallGross + task.getDepartmentTotalGross());
            overallNet = PayrollConfig.round(overallNet + task.getDepartmentTotalNet());
            totalEmployees += task.getProcessedCount();
            departmentResults.add(
                    new DepartmentResult(
                            task.getDepartment(),
                            task.getThreadExecutionName(),
                            task.getProcessedCount(),
                            task.getDepartmentTotalGross(),
                            task.getDepartmentTotalNet(),
                            task.getGeneratedPayslips(),
                            task.getSavedFiles(),
                            task.getFileSaveError()));
        }

        return new DepartmentPayrollSummary(
                departmentResults, totalEmployees, overallGross, overallNet);
    }

    /**
     * Populates representative sample employees across departments for quick demonstration.
     * Skips IDs that already exist so repeated calls remain safe.
     *
     * @return number of newly added sample records
     */
    public int loadSampleEmployees() {
        List<Employee> samples = List.of(
                new FullTimeEmployee(
                        101,
                        "Aarav Sharma",
                        Department.CSE,
                        Designation.SOFTWARE_ENGINEER,
                        LocalDate.of(2024, 6, 15),
                        40000.00),
                new Manager(
                        102,
                        "Diya Nair",
                        Department.CSE,
                        Designation.ENGINEERING_MANAGER,
                        LocalDate.of(2022, 3, 10),
                        60000.00,
                        10000.00,
                        5000.00),
                new PartTimeEmployee(
                        103,
                        "Kiran Kumar",
                        Department.ISE,
                        Designation.LAB_INSTRUCTOR,
                        LocalDate.of(2025, 1, 20),
                        300.00,
                        80.0),
                new Intern(
                        104,
                        "Sneha Reddy",
                        Department.ECE,
                        Designation.INTERN_TRAINEE,
                        LocalDate.of(2026, 2, 1),
                        15000.00),
                new FullTimeEmployee(
                        105,
                        "Vikram Rao",
                        Department.MECH,
                        Designation.SENIOR_ENGINEER,
                        LocalDate.of(2023, 8, 5),
                        50000.00),
                new Manager(
                        106,
                        "Meera Iyer",
                        Department.ADMIN,
                        Designation.HR_EXECUTIVE,
                        LocalDate.of(2021, 11, 12),
                        45000.00,
                        6000.00,
                        4000.00));

        int added = 0;
        for (Employee emp : samples) {
            if (!repository.exists(emp.getEmployeeId())) {
                try {
                    repository.add(emp);
                    added++;
                } catch (InvalidEmployeeDataException | DuplicateEmployeeException ignored) {
                    // Already guarded by exists()
                }
            }
        }
        return added;
    }

    /**
     * Per-department payroll aggregation produced by a single {@link PayrollTask} thread.
     */
    public record DepartmentResult(
            Department department,
            String threadName,
            int employeeCount,
            double totalGross,
            double totalNet,
            List<String> payslips,
            List<Path> savedFiles,
            IOException fileSaveError) {}

    /**
     * Combined summary across all processed departments after thread join().
     */
    public record DepartmentPayrollSummary(
            List<DepartmentResult> departmentResults,
            int totalEmployeesProcessed,
            double overallGrossExpenditure,
            double overallNetExpenditure) {}
}
