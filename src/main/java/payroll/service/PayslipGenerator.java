package payroll.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import payroll.model.Employee;
import payroll.model.Manager;
import payroll.util.PayrollConfig;

/**
 * Formats employee payslips for console display and saves individual payslips as text files.
 */
public class PayslipGenerator {

    private static final String BORDER = "============================================================";
    private static final String SUB_BORDER = "------------------------------------------------------------";

    /**
     * Generates a neatly formatted payslip string for the given employee.
     *
     * @param employee target employee
     * @return formatted payslip text
     */
    public String formatPayslip(Employee employee) {
        SalaryBreakdown s = SalaryBreakdown.fromEmployee(employee);
        String currency = PayrollConfig.CURRENCY_SYMBOL;

        StringBuilder sb = new StringBuilder();
        sb.append(BORDER).append(System.lineSeparator());
        sb.append(centerText(PayrollConfig.COMPANY_NAME, 60)).append(System.lineSeparator());
        sb.append(centerText(PayrollConfig.SYSTEM_SUBTITLE, 60)).append(System.lineSeparator());
        sb.append(centerText("MONTHLY SALARY PAYSLIP", 60)).append(System.lineSeparator());
        sb.append(BORDER).append(System.lineSeparator());

        sb.append(String.format("Employee ID      : %d%n", employee.getEmployeeId()));
        sb.append(String.format("Employee Name    : %s%n", employee.getName()));
        sb.append(String.format(
                "Department       : %s (%s)%n",
                employee.getDepartment().name(), employee.getDepartment().getDisplayName()));
        sb.append(String.format("Designation      : %s%n", employee.getDesignation().getTitle()));
        sb.append(String.format("Employee Category: %s%n", employee.getEmployeeType().getLabel()));
        sb.append(String.format("Joining Date     : %s%n", employee.getJoiningDate()));
        sb.append(String.format("Generated On     : %s%n", LocalDate.now()));
        sb.append(SUB_BORDER).append(System.lineSeparator());

        sb.append(String.format("%-38s %21s%n", "EARNINGS", "AMOUNT (" + currency + ")"));
        sb.append(SUB_BORDER).append(System.lineSeparator());
        sb.append(formatLine("Basic Salary / Stipend", s.getBasicPay()));
        sb.append(formatLine("House Rent Allowance (HRA - 20%)", s.getHra()));
        sb.append(formatLine("Dearness Allowance (DA - 10%)", s.getDa()));
        if (employee instanceof Manager) {
            sb.append(formatLine("Management Allowance", s.getManagementAllowance()));
            sb.append(formatLine("Performance Bonus", s.getPerformanceBonus()));
        }
        sb.append(SUB_BORDER).append(System.lineSeparator());
        sb.append(formatLine("GROSS SALARY", s.getGrossSalary()));
        sb.append(SUB_BORDER).append(System.lineSeparator());

        sb.append(String.format("%-38s %21s%n", "DEDUCTIONS", "AMOUNT (" + currency + ")"));
        sb.append(SUB_BORDER).append(System.lineSeparator());
        sb.append(formatLine("Provident Fund (PF - 12%)", s.getPfDeduction()));
        sb.append(formatLine("Professional Tax (Flat Slab)", s.getProfessionalTax()));
        sb.append(formatLine("Income Tax (Monthly Slab)", s.getIncomeTax()));
        sb.append(SUB_BORDER).append(System.lineSeparator());
        sb.append(formatLine("TOTAL DEDUCTIONS", s.getTotalDeductions()));
        sb.append(BORDER).append(System.lineSeparator());
        sb.append(formatLine("NET PAYABLE SALARY (" + currency + ")", s.getNetSalary()));
        sb.append(BORDER).append(System.lineSeparator());
        sb.append("Note: Academic demonstration calculation using simplified rates.")
                .append(System.lineSeparator());

        return sb.toString();
    }

    /**
     * Prints the formatted payslip to standard output.
     */
    public void displayPayslip(Employee employee) {
        System.out.println(formatPayslip(employee));
    }

    /**
     * Saves an employee's payslip to a UTF-8 text file inside {@code directory}.
     *
     * @param employee  target employee
     * @param directory folder where the file should be written
     * @return path of the written payslip file
     * @throws IOException if directory creation or file writing fails
     */
    public Path savePayslipToFile(Employee employee, Path directory) throws IOException {
        Files.createDirectories(directory);
        String safeName = employee.getName().trim().replaceAll("[^A-Za-z0-9]+", "_");
        String fileName = String.format("payslip_%d_%s.txt", employee.getEmployeeId(), safeName);
        Path outputFile = directory.resolve(fileName);
        Files.writeString(outputFile, formatPayslip(employee), StandardCharsets.UTF_8);
        return outputFile;
    }

    private String formatLine(String label, double amount) {
        return String.format("%-40s %19.2f%n", label, amount);
    }

    private String centerText(String text, int width) {
        if (text.length() >= width) {
            return text;
        }
        int leftPadding = (width - text.length()) / 2;
        return " ".repeat(leftPadding) + text;
    }
}
