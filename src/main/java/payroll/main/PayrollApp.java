package payroll.main;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;
import payroll.enums.Department;
import payroll.enums.Designation;
import payroll.enums.EmployeeType;
import payroll.exceptions.DuplicateEmployeeException;
import payroll.exceptions.EmployeeNotFoundException;
import payroll.exceptions.InvalidEmployeeDataException;
import payroll.model.Employee;
import payroll.model.FullTimeEmployee;
import payroll.model.Intern;
import payroll.model.Manager;
import payroll.model.PartTimeEmployee;
import payroll.service.PayrollService;
import payroll.service.PayrollService.DepartmentPayrollSummary;
import payroll.service.PayrollService.DepartmentResult;
import payroll.service.PayslipGenerator;
import payroll.util.PayrollConfig;
import payroll.util.Validator;
import payroll.web.PayrollWebServer;

/**
 * Application entry point for the Employee Payroll System.
 * Launches the embedded {@link PayrollWebServer} for the browser-based UI
 * while preserving the interactive console {@link #run()} flow if invoked directly.
 */
public class PayrollApp {

    private static final Path DEFAULT_PAYSLIP_DIR = Paths.get("payslips");

    private final PayrollService payrollService;
    private final Scanner scanner;

    public PayrollApp(PayrollService payrollService, Scanner scanner) {
        this.payrollService = payrollService;
        this.scanner = scanner;
    }

    public static void main(String[] args) {
        int port = 8080;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {
                System.out.println("[Warning] Invalid port argument '" + args[0] + "', using 8080.");
            }
        }

        PayrollWebServer webServer = new PayrollWebServer(
                new PayrollService(),
                Paths.get("web"),
                port);
        try {
            webServer.start();
            Runtime.getRuntime().addShutdownHook(new Thread(webServer::stop));
            Thread.currentThread().join();
        } catch (IOException ex) {
            System.err.println("[Error] Failed to start web server: " + ex.getMessage());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            webServer.stop();
        }
    }

    /**
     * Runs the main interactive menu loop until the user selects Exit.
     */
    public void run() {
        printBanner();
        boolean running = true;

        while (running) {
            printMenu();
            String choice = readLine("Enter your choice (1-9): ");

            switch (choice) {
                case "1" -> handleAddEmployee();
                case "2" -> handleViewAllEmployees();
                case "3" -> handleSearchEmployee();
                case "4" -> handleUpdateEmployee();
                case "5" -> handleDeleteEmployee();
                case "6" -> handleGenerateIndividualPayslip();
                case "7" -> handleDepartmentPayroll();
                case "8" -> {
                    System.out.println("\nExiting Employee Payroll System...");
                    running = false;
                }
                case "9" -> handleLoadSampleData();
                default -> System.out.println(
                        "\n[Warning] Invalid menu choice '" + choice + "'. Please enter 1 to 9.");
            }
        }
    }

    private void printBanner() {
        System.out.println("============================================================");
        System.out.println("          " + PayrollConfig.COMPANY_NAME);
        System.out.println("      " + PayrollConfig.SYSTEM_SUBTITLE);
        System.out.println("============================================================");
    }

    private void printMenu() {
        System.out.println("\n-------------------- MAIN MENU --------------------");
        System.out.println("1. Add Employee");
        System.out.println("2. View All Employees");
        System.out.println("3. Search Employee by ID");
        System.out.println("4. Update Employee Details");
        System.out.println("5. Delete Employee");
        System.out.println("6. Generate Individual Payslip");
        System.out.println("7. Generate Department-wise Payroll (Multithreaded)");
        System.out.println("8. Exit");
        System.out.println("9. Load Sample Demo Employees");
        System.out.println("---------------------------------------------------");
    }

    private void handleAddEmployee() {
        System.out.println("\n--- Add New Employee ---");
        try {
            int id = promptEmployeeId();
            String name = promptName();
            Department department = promptDepartment();
            Designation designation = promptDesignation();
            LocalDate joiningDate = promptJoiningDate();
            EmployeeType type = promptEmployeeType();

            Employee employee = createEmployeeByType(
                    id, name, department, designation, joiningDate, type);

            payrollService.addEmployee(employee);
            System.out.printf(
                    "[Success] Added %s (ID: %d, Name: %s, Net Salary: %s %.2f)%n",
                    employee.getEmployeeType().getLabel(),
                    employee.getEmployeeId(),
                    employee.getName(),
                    PayrollConfig.CURRENCY_SYMBOL,
                    employee.calculateNetSalary());
        } catch (DuplicateEmployeeException | InvalidEmployeeDataException ex) {
            System.out.println("[Error] " + ex.getMessage());
        }
    }

    private Employee createEmployeeByType(
            int id,
            String name,
            Department department,
            Designation designation,
            LocalDate joiningDate,
            EmployeeType type) {
        return switch (type) {
            case FULL_TIME -> {
                double basic = promptPositiveAmount("Enter Monthly Basic Salary: ", "Basic salary");
                yield new FullTimeEmployee(id, name, department, designation, joiningDate, basic);
            }
            case PART_TIME -> {
                double rate = promptHourlyRate();
                double hours = promptHoursWorked();
                yield new PartTimeEmployee(
                        id, name, department, designation, joiningDate, rate, hours);
            }
            case MANAGER -> {
                double basic = promptPositiveAmount("Enter Monthly Basic Salary: ", "Basic salary");
                double allowance = promptNonNegativeAmount(
                        "Enter Management Allowance: ", "Management allowance");
                double bonus = promptNonNegativeAmount(
                        "Enter Performance Bonus: ", "Performance bonus");
                yield new Manager(
                        id, name, department, designation, joiningDate, basic, allowance, bonus);
            }
            case INTERN -> {
                double stipend = promptPositiveAmount(
                        "Enter Fixed Monthly Stipend: ", "Monthly stipend");
                yield new Intern(id, name, department, designation, joiningDate, stipend);
            }
        };
    }

    private void handleViewAllEmployees() {
        System.out.println("\n--- Employee Directory ---");
        List<Employee> employees = payrollService.getAllEmployees();
        if (employees.isEmpty()) {
            System.out.println("No employee records found. Use option 1 to add or option 9 for demo data.");
            return;
        }

        printEmployeeTableHeader();
        for (Employee emp : employees) {
            System.out.println(emp.getSummaryLine());
        }
        System.out.println("-----------------------------------------------------------------------------------------------------------------------------");
        System.out.printf(
                "Total Employees: %d | Overall Monthly Net Payroll: %s %.2f%n",
                employees.size(),
                PayrollConfig.CURRENCY_SYMBOL,
                payrollService.calculateTotalNetPayroll());
    }

    private void handleSearchEmployee() {
        System.out.println("\n--- Search Employee by ID ---");
        int id = promptEmployeeId();
        try {
            Employee emp = payrollService.searchEmployeeById(id);
            printEmployeeTableHeader();
            System.out.println(emp.getSummaryLine());
        } catch (EmployeeNotFoundException ex) {
            System.out.println("[Error] " + ex.getMessage());
        }
    }

    private void handleUpdateEmployee() {
        System.out.println("\n--- Update Employee Details ---");
        int id = promptEmployeeId();
        try {
            Employee existing = payrollService.searchEmployeeById(id);
            System.out.println("Current record: " + existing);
            System.out.println("(Press Enter to keep the current value)");

            String name = promptOptionalName(existing.getName());
            Department dept = promptOptionalDepartment(existing.getDepartment());
            Designation desig = promptOptionalDesignation(existing.getDesignation());
            LocalDate joinDate = promptOptionalJoiningDate(existing.getJoiningDate());

            existing.setName(name);
            existing.setDepartment(dept);
            existing.setDesignation(desig);
            existing.setJoiningDate(joinDate);

            if (existing instanceof Manager manager) {
                double basic = promptOptionalPositiveAmount(
                        "Basic Salary", manager.getBasicSalary());
                double allowance = promptOptionalNonNegativeAmount(
                        "Management Allowance", manager.getManagementAllowance());
                double bonus = promptOptionalNonNegativeAmount(
                        "Performance Bonus", manager.getPerformanceBonus());
                manager.setBasicSalary(basic);
                manager.setManagementAllowance(allowance);
                manager.setPerformanceBonus(bonus);
            } else if (existing instanceof FullTimeEmployee fullTime) {
                double basic = promptOptionalPositiveAmount(
                        "Basic Salary", fullTime.getBasicSalary());
                fullTime.setBasicSalary(basic);
            } else if (existing instanceof PartTimeEmployee partTime) {
                double rate = promptOptionalHourlyRate(partTime.getHourlyRate());
                double hours = promptOptionalHoursWorked(partTime.getHoursWorked());
                partTime.setHourlyRate(rate);
                partTime.setHoursWorked(hours);
            } else if (existing instanceof Intern intern) {
                double stipend = promptOptionalPositiveAmount(
                        "Monthly Stipend", intern.getMonthlyStipend());
                intern.setMonthlyStipend(stipend);
            }

            payrollService.updateEmployee(existing);
            System.out.printf(
                    "[Success] Updated Employee ID %d. Revised Net Salary: %s %.2f%n",
                    existing.getEmployeeId(),
                    PayrollConfig.CURRENCY_SYMBOL,
                    existing.calculateNetSalary());
        } catch (EmployeeNotFoundException | InvalidEmployeeDataException ex) {
            System.out.println("[Error] " + ex.getMessage());
        }
    }

    private void handleDeleteEmployee() {
        System.out.println("\n--- Delete Employee ---");
        int id = promptEmployeeId();
        try {
            Employee removed = payrollService.deleteEmployee(id);
            System.out.println(
                    "[Success] Deleted employee ID "
                            + removed.getEmployeeId()
                            + " ("
                            + removed.getName()
                            + ").");
        } catch (EmployeeNotFoundException ex) {
            System.out.println("[Error] " + ex.getMessage());
        }
    }

    private void handleGenerateIndividualPayslip() {
        System.out.println("\n--- Generate Individual Payslip ---");
        int id = promptEmployeeId();
        try {
            Employee emp = payrollService.searchEmployeeById(id);
            PayslipGenerator generator = payrollService.getPayslipGenerator();
            generator.displayPayslip(emp);

            String saveChoice = readLine("Save this payslip to a text file? (y/n): ");
            if (saveChoice.equalsIgnoreCase("y") || saveChoice.equalsIgnoreCase("yes")) {
                Path savedPath = payrollService.saveIndividualPayslip(id, DEFAULT_PAYSLIP_DIR);
                System.out.println("[Success] Payslip saved to: " + savedPath.toAbsolutePath());
            }
        } catch (EmployeeNotFoundException ex) {
            System.out.println("[Error] " + ex.getMessage());
        } catch (IOException ex) {
            System.out.println("[Error] Could not save payslip file: " + ex.getMessage());
        }
    }

    private void handleDepartmentPayroll() {
        System.out.println("\n--- Department-wise Payroll (Multithreaded) ---");
        if (payrollService.getEmployeeCount() == 0) {
            System.out.println("No employees available. Add employees first or load demo data (option 9).");
            return;
        }

        System.out.println("1. Process a specific department");
        System.out.println("2. Process all active departments concurrently");
        String mode = readLine("Select option (1 or 2): ");

        Department targetDept = null;
        if ("1".equals(mode)) {
            targetDept = promptDepartment();
        } else if (!"2".equals(mode)) {
            System.out.println("[Warning] Invalid selection. Returning to main menu.");
            return;
        }

        String saveChoice = readLine("Save department payslips to '" + DEFAULT_PAYSLIP_DIR + "/'? (y/n): ");
        boolean saveFiles = saveChoice.equalsIgnoreCase("y") || saveChoice.equalsIgnoreCase("yes");

        try {
            DepartmentPayrollSummary summary = payrollService.processDepartmentPayroll(
                    targetDept, saveFiles, DEFAULT_PAYSLIP_DIR);

            if (summary.departmentResults().isEmpty()) {
                System.out.println("No employees found for the selected department.");
                return;
            }

            for (DepartmentResult result : summary.departmentResults()) {
                System.out.println("\n============================================================");
                System.out.printf(
                        "Department: %s (%s) | Worker Thread: %s%n",
                        result.department().name(),
                        result.department().getDisplayName(),
                        result.threadName());
                System.out.println("============================================================");
                for (String payslip : result.payslips()) {
                    System.out.println(payslip);
                }
                System.out.printf(
                        "Department Summary [%s] -> Employees: %d | Total Gross: %s %.2f | Total Net: %s %.2f%n",
                        result.department().name(),
                        result.employeeCount(),
                        PayrollConfig.CURRENCY_SYMBOL,
                        result.totalGross(),
                        PayrollConfig.CURRENCY_SYMBOL,
                        result.totalNet());

                if (saveFiles && !result.savedFiles().isEmpty()) {
                    System.out.println("Saved " + result.savedFiles().size() + " payslip file(s) in '" + DEFAULT_PAYSLIP_DIR + "/'.");
                }
                if (result.fileSaveError() != null) {
                    System.out.println("[Warning] File save error in thread: " + result.fileSaveError().getMessage());
                }
            }

            System.out.println("\n************************************************************");
            System.out.printf(
                    "OVERALL PAYROLL SUMMARY (After join()) -> Employees: %d | Gross: %s %.2f | Net: %s %.2f%n",
                    summary.totalEmployeesProcessed(),
                    PayrollConfig.CURRENCY_SYMBOL,
                    summary.overallGrossExpenditure(),
                    PayrollConfig.CURRENCY_SYMBOL,
                    summary.overallNetExpenditure());
            System.out.println("************************************************************");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            System.out.println("[Error] Payroll processing interrupted: " + ex.getMessage());
        }
    }

    private void handleLoadSampleData() {
        int added = payrollService.loadSampleEmployees();
        System.out.println("[Info] Loaded " + added + " sample employee record(s). Total records: "
                + payrollService.getEmployeeCount());
    }

    private void printEmployeeTableHeader() {
        System.out.println("-----------------------------------------------------------------------------------------------------------------------------");
        System.out.printf(
                "%-6s | %-20s | %-6s | %-22s | %-18s | %-10s | %10s | %10s%n",
                "ID", "Name", "Dept", "Designation", "Category", "Joined", "Gross", "Net");
        System.out.println("-----------------------------------------------------------------------------------------------------------------------------");
    }

    // ---- Interactive Validated Input Prompts ----

    private int promptEmployeeId() {
        while (true) {
            String raw = readLine("Enter Employee ID (positive integer): ");
            try {
                return Validator.parseEmployeeId(raw);
            } catch (InvalidEmployeeDataException ex) {
                System.out.println("[Invalid Input] " + ex.getMessage());
            }
        }
    }

    private String promptName() {
        while (true) {
            String raw = readLine("Enter Employee Name: ");
            try {
                return Validator.validateName(raw);
            } catch (InvalidEmployeeDataException ex) {
                System.out.println("[Invalid Input] " + ex.getMessage());
            }
        }
    }

    private Department promptDepartment() {
        System.out.println("Available Departments: " + Arrays.toString(Department.values()));
        while (true) {
            String raw = readLine("Enter Department: ");
            try {
                return Validator.validateDepartment(raw);
            } catch (InvalidEmployeeDataException ex) {
                System.out.println("[Invalid Input] " + ex.getMessage());
            }
        }
    }

    private Designation promptDesignation() {
        System.out.println("Available Designations: " + Arrays.toString(Designation.values()));
        while (true) {
            String raw = readLine("Enter Designation: ");
            try {
                return Validator.validateDesignation(raw);
            } catch (InvalidEmployeeDataException ex) {
                System.out.println("[Invalid Input] " + ex.getMessage());
            }
        }
    }

    private LocalDate promptJoiningDate() {
        while (true) {
            String raw = readLine("Enter Joining Date (YYYY-MM-DD): ");
            try {
                return Validator.validateJoiningDate(raw);
            } catch (InvalidEmployeeDataException ex) {
                System.out.println("[Invalid Input] " + ex.getMessage());
            }
        }
    }

    private EmployeeType promptEmployeeType() {
        System.out.println("Available Categories: " + Arrays.toString(EmployeeType.values()));
        while (true) {
            String raw = readLine("Enter Employee Category: ");
            try {
                return Validator.validateEmployeeType(raw);
            } catch (InvalidEmployeeDataException ex) {
                System.out.println("[Invalid Input] " + ex.getMessage());
            }
        }
    }

    private double promptPositiveAmount(String prompt, String fieldName) {
        while (true) {
            String raw = readLine(prompt);
            try {
                double val = Double.parseDouble(raw);
                return Validator.validateSalaryOrStipend(val, fieldName);
            } catch (NumberFormatException ex) {
                System.out.println("[Invalid Input] " + fieldName + " must be a valid number.");
            } catch (InvalidEmployeeDataException ex) {
                System.out.println("[Invalid Input] " + ex.getMessage());
            }
        }
    }

    private double promptNonNegativeAmount(String prompt, String fieldName) {
        while (true) {
            String raw = readLine(prompt);
            try {
                double val = Double.parseDouble(raw);
                return Validator.validateNonNegativeAmount(val, fieldName);
            } catch (NumberFormatException ex) {
                System.out.println("[Invalid Input] " + fieldName + " must be a valid number.");
            } catch (InvalidEmployeeDataException ex) {
                System.out.println("[Invalid Input] " + ex.getMessage());
            }
        }
    }

    private double promptHourlyRate() {
        while (true) {
            String raw = readLine("Enter Hourly Rate: ");
            try {
                double rate = Double.parseDouble(raw);
                return Validator.validateHourlyRate(rate);
            } catch (NumberFormatException ex) {
                System.out.println("[Invalid Input] Hourly rate must be a valid number.");
            } catch (InvalidEmployeeDataException ex) {
                System.out.println("[Invalid Input] " + ex.getMessage());
            }
        }
    }

    private double promptHoursWorked() {
        while (true) {
            String raw = readLine("Enter Hours Worked (1-" + (int) PayrollConfig.MAX_MONTHLY_HOURS + "): ");
            try {
                double hours = Double.parseDouble(raw);
                return Validator.validateHoursWorked(hours);
            } catch (NumberFormatException ex) {
                System.out.println("[Invalid Input] Hours worked must be a valid number.");
            } catch (InvalidEmployeeDataException ex) {
                System.out.println("[Invalid Input] " + ex.getMessage());
            }
        }
    }

    // ---- Optional Prompts for Update Flow ----

    private String promptOptionalName(String current) {
        while (true) {
            String raw = readLine("Name [" + current + "]: ");
            if (raw.isEmpty()) {
                return current;
            }
            try {
                return Validator.validateName(raw);
            } catch (InvalidEmployeeDataException ex) {
                System.out.println("[Invalid Input] " + ex.getMessage());
            }
        }
    }

    private Department promptOptionalDepartment(Department current) {
        System.out.println("Departments: " + Arrays.toString(Department.values()));
        while (true) {
            String raw = readLine("Department [" + current.name() + "]: ");
            if (raw.isEmpty()) {
                return current;
            }
            try {
                return Validator.validateDepartment(raw);
            } catch (InvalidEmployeeDataException ex) {
                System.out.println("[Invalid Input] " + ex.getMessage());
            }
        }
    }

    private Designation promptOptionalDesignation(Designation current) {
        System.out.println("Designations: " + Arrays.toString(Designation.values()));
        while (true) {
            String raw = readLine("Designation [" + current.name() + "]: ");
            if (raw.isEmpty()) {
                return current;
            }
            try {
                return Validator.validateDesignation(raw);
            } catch (InvalidEmployeeDataException ex) {
                System.out.println("[Invalid Input] " + ex.getMessage());
            }
        }
    }

    private LocalDate promptOptionalJoiningDate(LocalDate current) {
        while (true) {
            String raw = readLine("Joining Date [" + current + "]: ");
            if (raw.isEmpty()) {
                return current;
            }
            try {
                return Validator.validateJoiningDate(raw);
            } catch (InvalidEmployeeDataException ex) {
                System.out.println("[Invalid Input] " + ex.getMessage());
            }
        }
    }

    private double promptOptionalPositiveAmount(String label, double current) {
        while (true) {
            String raw = readLine(String.format("%s [%.2f]: ", label, current));
            if (raw.isEmpty()) {
                return current;
            }
            try {
                return Validator.validateSalaryOrStipend(Double.parseDouble(raw), label);
            } catch (NumberFormatException ex) {
                System.out.println("[Invalid Input] " + label + " must be a valid number.");
            } catch (InvalidEmployeeDataException ex) {
                System.out.println("[Invalid Input] " + ex.getMessage());
            }
        }
    }

    private double promptOptionalNonNegativeAmount(String label, double current) {
        while (true) {
            String raw = readLine(String.format("%s [%.2f]: ", label, current));
            if (raw.isEmpty()) {
                return current;
            }
            try {
                return Validator.validateNonNegativeAmount(Double.parseDouble(raw), label);
            } catch (NumberFormatException ex) {
                System.out.println("[Invalid Input] " + label + " must be a valid number.");
            } catch (InvalidEmployeeDataException ex) {
                System.out.println("[Invalid Input] " + ex.getMessage());
            }
        }
    }

    private double promptOptionalHourlyRate(double current) {
        while (true) {
            String raw = readLine(String.format("Hourly Rate [%.2f]: ", current));
            if (raw.isEmpty()) {
                return current;
            }
            try {
                return Validator.validateHourlyRate(Double.parseDouble(raw));
            } catch (NumberFormatException ex) {
                System.out.println("[Invalid Input] Hourly rate must be a valid number.");
            } catch (InvalidEmployeeDataException ex) {
                System.out.println("[Invalid Input] " + ex.getMessage());
            }
        }
    }

    private double promptOptionalHoursWorked(double current) {
        while (true) {
            String raw = readLine(String.format("Hours Worked [%.2f]: ", current));
            if (raw.isEmpty()) {
                return current;
            }
            try {
                return Validator.validateHoursWorked(Double.parseDouble(raw));
            } catch (NumberFormatException ex) {
                System.out.println("[Invalid Input] Hours worked must be a valid number.");
            } catch (InvalidEmployeeDataException ex) {
                System.out.println("[Invalid Input] " + ex.getMessage());
            }
        }
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            return "8";
        }
        return scanner.nextLine().trim();
    }
}
