package payroll.service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import payroll.enums.Department;
import payroll.model.Employee;
import payroll.util.PayrollConfig;

/**
 * Worker thread that processes payroll and generates payslips for a single department.
 * Each {@code PayrollTask} stores its own independent totals so no mutable state
 * is shared across concurrent department threads.
 */
public class PayrollTask extends Thread {

    private final Department department;
    private final List<Employee> employees;
    private final PayslipGenerator payslipGenerator;
    private final boolean saveToFiles;
    private final Path outputDirectory;

    // Thread-local result fields (read by the caller only after join() completes)
    private final List<String> generatedPayslips = new ArrayList<>();
    private final List<Path> savedFiles = new ArrayList<>();
    private double departmentTotalGross = 0.0;
    private double departmentTotalNet = 0.0;
    private int processedCount = 0;
    private String threadExecutionName;
    private IOException fileSaveError;

    /**
     * Creates a department payroll worker thread.
     *
     * @param department       department assigned to this thread
     * @param employees        immutable snapshot of employees in this department
     * @param payslipGenerator payslip formatter/writer
     * @param saveToFiles      whether each payslip should also be written to disk
     * @param outputDirectory  target directory when {@code saveToFiles} is true
     */
    public PayrollTask(
            Department department,
            List<Employee> employees,
            PayslipGenerator payslipGenerator,
            boolean saveToFiles,
            Path outputDirectory) {
        super("PayrollThread-" + department.name());
        this.department = department;
        this.employees = List.copyOf(employees);
        this.payslipGenerator = payslipGenerator;
        this.saveToFiles = saveToFiles;
        this.outputDirectory = outputDirectory;
    }

    @Override
    public void run() {
        this.threadExecutionName = Thread.currentThread().getName();
        for (Employee employee : employees) {
            double gross = employee.calculateGrossSalary();
            double net = employee.calculateNetSalary(); // Runtime polymorphism

            departmentTotalGross = PayrollConfig.round(departmentTotalGross + gross);
            departmentTotalNet = PayrollConfig.round(departmentTotalNet + net);
            generatedPayslips.add(payslipGenerator.formatPayslip(employee));
            processedCount++;

            if (saveToFiles && outputDirectory != null) {
                try {
                    Path savedPath = payslipGenerator.savePayslipToFile(employee, outputDirectory);
                    savedFiles.add(savedPath);
                } catch (IOException ex) {
                    this.fileSaveError = ex;
                }
            }
        }
    }

    public Department getDepartment() {
        return department;
    }

    public List<String> getGeneratedPayslips() {
        return Collections.unmodifiableList(generatedPayslips);
    }

    public List<Path> getSavedFiles() {
        return Collections.unmodifiableList(savedFiles);
    }

    public double getDepartmentTotalGross() {
        return departmentTotalGross;
    }

    public double getDepartmentTotalNet() {
        return departmentTotalNet;
    }

    public int getProcessedCount() {
        return processedCount;
    }

    public String getThreadExecutionName() {
        return threadExecutionName;
    }

    public IOException getFileSaveError() {
        return fileSaveError;
    }
}
