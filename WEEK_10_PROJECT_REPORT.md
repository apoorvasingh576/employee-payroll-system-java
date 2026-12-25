# Employee Payroll System – Week 10 Draft Project Report

**Course:** Object Oriented Programming with Java (`1BCS302`) — III Semester B.E. (CSE), 2025 Scheme  
**Academic Year:** 2026–27  
**Institute:** Government Sri Krishnarajendra Silver Jubilee Technological Institute (GSKSJTI), K R Circle, Bengaluru – 560001  
**Department:** Computer Science and Engineering  
**Guide / Lab In-Charge:** Dr. Shabeen Taj G A  

**Submitted by:**
- **B A Nachappa** (`1SK25CS012`) — Team Lead (`payroll.model`, `payroll.enums`)
- **Apoorva Singh** (`1SK25CS009`) — (`payroll.service`, `payroll.repository`)
- **Rahul Gowda T N** (`1SK25CS043`) — (`payroll.exceptions`, `payroll.util`, `payroll.main`)

---

## 1. Introduction

Every organisation must calculate and disburse monthly employee salaries accurately and on time. Different employee categories—such as Full-Time Employees, Part-Time Employees, Managers, and Interns—follow different rules for basic pay, allowances, and statutory-style deductions. When performed manually using spreadsheets or paper registers, payroll processing becomes slow, repetitive, and prone to arithmetic errors.

The **Employee Payroll System** is a console-based Java application designed around the Object-Oriented Programming (OOP) principles taught in `1BCS302`. It models employees through an abstract base class (`Employee`) and specialised subclasses, stores records in a type-safe generic in-memory repository (`Repository<T extends Employee>`), validates user input with custom exceptions, formats and exports payslips, and demonstrates concurrent department-wise payroll processing using Java threads.

---

## 2. Problem Statement

To design and implement a menu-driven Java application that manages employee records in memory, computes monthly salaries (basic pay, HRA, DA, special allowances, PF, professional tax, simplified income tax, gross pay, and net pay) across multiple employee categories using inheritance and runtime polymorphism, validates input with user-defined exceptions, and generates formatted individual and department-wise payslips concurrently.

---

## 3. Objectives

1. Model payroll entities using classes, objects, parameterised constructors, `this`, and `super`.
2. Apply inheritance, abstract classes (`Employee`), interfaces (`Payable`), method overriding, and runtime polymorphism.
3. Organise the codebase into seven modular Java packages.
4. Implement static input validation and custom checked exceptions (`DuplicateEmployeeException`, `EmployeeNotFoundException`, `InvalidEmployeeDataException`).
5. Use Java enumerations (`Department`, `Designation`, `EmployeeType`) with `values()` and `valueOf()`.
6. Use wrapper classes (`Integer.valueOf()`), autoboxing, and bounded generics (`Repository<T extends Employee>` backed by `HashMap<Integer, T>`).
7. Demonstrate multithreading by running department payslip generation concurrently via `PayrollTask extends Thread` and `join()`.
8. Verify correctness through structured test cases and console execution in standard IDEs (Eclipse / IntelliJ IDEA).

---

## 4. Existing System and Proposed System

### 4.1 Existing Manual / Spreadsheet Workflow
- Salary components are calculated manually per employee category, increasing the chance of misapplied allowance or PF rules.
- Searching, updating, or deleting employee records across files is slow and error-prone.
- Generating department-level expenditure summaries requires manual grouping and summation.

### 4.2 Proposed System
- **In-Memory Generic Storage:** Employees are indexed by unique `Integer` IDs inside `Repository<T extends Employee>` using `HashMap<Integer, T>` for $O(1)$ average lookup.
- **Polymorphic Salary Engine:** Each subclass (`FullTimeEmployee`, `PartTimeEmployee`, `Manager`, `Intern`) encapsulates its own basic pay, allowance, and PF rules while sharing common deduction and net-pay logic.
- **Resilient Console Interface:** `Validator` and custom exceptions prevent invalid inputs (non-numeric IDs, negative salaries, unknown departments, duplicate IDs) from crashing the application.
- **Concurrent Department Payroll:** `PayrollService` launches one `PayrollTask` thread per department and merges thread-local totals after `join()`.

---

## 5. Functional Requirements

1. **Employee Management:** Add, view all, search by ID, update details, and delete employee records via a console menu.
2. **Category-Specific Salary Calculation:**
   - **Full-Time:** Fixed monthly basic salary; HRA `20%`; DA `10%`; PF `12%`; Professional Tax and simplified Income Tax.
   - **Part-Time:** `hourlyRate * hoursWorked`; no HRA, DA, or PF deduction; Professional Tax and Income Tax applied if gross exceeds configured thresholds.
   - **Manager:** Extends Full-Time pay structure by adding Management Allowance and Performance Bonus into gross salary.
   - **Intern:** Fixed monthly stipend; no HRA, DA, or PF deduction.
3. **Payslip Generation:** Display formatted payslips on console and optionally save them as `.txt` files.
4. **Department-Wise Payroll:** Process a single department or all active departments concurrently using worker threads and display department totals plus overall expenditure.
5. **Input Validation:** Reject blank names, non-numeric/non-positive IDs, negative salaries, invalid hours, invalid dates, invalid enums, duplicate IDs, and missing IDs with descriptive messages.

---

## 6. Non-Functional Requirements

- **Portability:** Runs on JDK 17+ across Windows, Linux, and macOS in Eclipse, IntelliJ IDEA, or terminal.
- **Maintainability:** Configurable rates and thresholds are isolated in `PayrollConfig.java`; responsibilities are cleanly separated across packages.
- **Reliability:** Invalid user input never terminates the program unexpectedly; all checked exceptions are handled gracefully.
- **Thread Safety:** Each `PayrollTask` thread accumulates its own local totals and payslip list, eliminating shared mutable state races before `join()`.

---

## 7. System Design

The project follows a layered architecture:
- **Presentation Layer (`payroll.main`):** `PayrollApp` handles console menus, `Scanner` I/O, and exception reporting.
- **Service Layer (`payroll.service`):** `Payable`, `PayrollService`, `PayslipGenerator`, `PayrollTask`, and `SalaryBreakdown` handle business logic, formatting, and concurrency.
- **Repository Layer (`payroll.repository`):** `Repository<T extends Employee>` manages in-memory CRUD operations.
- **Domain Model & Enums (`payroll.model`, `payroll.enums`):** `Employee` hierarchy and fixed-value enumerations.
- **Cross-Cutting Utilities (`payroll.util`, `payroll.exceptions`):** `PayrollConfig`, `Validator`, and custom exceptions.

*(Refer to `CLASS_DIAGRAM.md` and `USE_CASE_DIAGRAM.md` for full Mermaid UML diagrams.)*

---

## 8. Package Structure and Class Responsibilities

| Package | File(s) | Responsibility | Owner |
|---|---|---|---|
| `payroll.enums` | `Department.java`, `Designation.java`, `EmployeeType.java` | Fixed enumerations with labels and `values()`/`valueOf()` support | B A Nachappa |
| `payroll.model` | `Employee.java`, `FullTimeEmployee.java`, `PartTimeEmployee.java`, `Manager.java`, `Intern.java` | Abstract base class implementing `Payable` and four specialised subclasses | B A Nachappa |
| `payroll.repository` | `Repository.java` | Generic `HashMap<Integer, T>` store with duplicate/missing checks | Apoorva Singh |
| `payroll.service` | `Payable.java`, `PayrollService.java`, `PayslipGenerator.java`, `PayrollTask.java`, `SalaryBreakdown.java` | Salary interface, service orchestration, payslip formatting/export, worker threads | Apoorva Singh |
| `payroll.exceptions` | `DuplicateEmployeeException.java`, `EmployeeNotFoundException.java`, `InvalidEmployeeDataException.java` | User-defined checked exceptions for domain error handling | Rahul Gowda T N |
| `payroll.util` | `PayrollConfig.java`, `Validator.java` | Centralised salary/tax constants and static input validation methods | Rahul Gowda T N |
| `payroll.main` | `PayrollApp.java` | Console menu loop, validated prompts, and resource cleanup (`finally`) | Rahul Gowda T N |

---

## 9. Implementation Details and Simplified Salary Assumptions

All rates in `PayrollConfig.java` are simplified academic assumptions:
- **HRA:** `20%` of Basic Pay (`FullTimeEmployee`, `Manager`)
- **DA:** `10%` of Basic Pay (`FullTimeEmployee`, `Manager`)
- **PF:** `12%` of Basic Pay (`FullTimeEmployee`, `Manager`; `0` for `PartTimeEmployee` and `Intern`)
- **Professional Tax:** Flat `INR 200.00` when monthly Gross Salary `> INR 15,000.00`, else `INR 0.00`
- **Monthly Income Tax:** Progressive annual slabs on `Gross * 12` divided by `12`:
  - Up to `3,00,000`: `0%`
  - `3,00,001 – 6,00,000`: `5%` of excess over `3,00,000`
  - `6,00,001 – 10,00,000`: `15,000 + 10%` of excess over `6,00,000`
  - Above `10,00,000`: `55,000 + 15%` of excess over `10,00,000`

### Key Code Listings

#### A. Abstract `Employee` and Polymorphic Net Salary (`payroll.model.Employee`)
```java
public abstract class Employee implements Payable {
    public abstract double calculateBasic();
    public abstract EmployeeType getEmployeeType();

    public double calculateGrossSalary() {
        return PayrollConfig.round(calculateBasic() + calculateHRA() + calculateDA());
    }

    @Override
    public double calculateNetSalary() {
        return PayrollConfig.round(calculateGrossSalary() - calculateTotalDeductions());
    }
}
```

#### B. `Manager` Overriding Gross Salary (`payroll.model.Manager`)
```java
@Override
public double calculateGrossSalary() {
    return PayrollConfig.round(
            super.calculateGrossSalary() + managementAllowance + performanceBonus);
}
```

#### C. Generic Repository with Wrapper Usage (`payroll.repository.Repository`)
```java
public void add(T employee) throws InvalidEmployeeDataException, DuplicateEmployeeException {
    if (employee == null) {
        throw new InvalidEmployeeDataException("Employee record cannot be null.");
    }
    Integer idKey = Integer.valueOf(employee.getEmployeeId());
    if (storage.containsKey(idKey)) {
        throw new DuplicateEmployeeException(
                "Employee with ID " + idKey + " already exists in the repository.");
    }
    storage.put(idKey, employee);
}
```

#### D. Multithreaded Department Processing (`payroll.service.PayrollService`)
```java
for (PayrollTask task : tasks) {
    task.start();
}
for (PayrollTask task : tasks) {
    task.join();
}
```

---

## 10. Java Syllabus Concepts Demonstrated

| # | Java Concept | Application in Project |
|---|---|---|
| 1 | Classes, objects, constructors | `Employee` hierarchy using parameterised constructors, `this`, and `super` |
| 2 | Inheritance | `Employee` -> `FullTimeEmployee`, `PartTimeEmployee`, `Intern`; `FullTimeEmployee` -> `Manager` |
| 3 | Method overriding & polymorphism | `calculateBasic()`, `calculateHRA()`, `calculateDA()`, `calculatePF()`, `calculateGrossSalary()`, `calculateNetSalary()` |
| 4 | Abstract classes & interfaces | Abstract `Employee` class; `Payable` interface |
| 5 | Packages | Seven structured packages under `payroll.*` |
| 6 | User-defined exceptions | `DuplicateEmployeeException`, `EmployeeNotFoundException`, `InvalidEmployeeDataException` with `try`/`catch`/`throw`/`throws`/`finally` |
| 7 | Multithreading | `PayrollTask extends Thread` executing department payroll concurrently with `start()` and `join()` |
| 8 | Enumerations | `Department`, `Designation`, `EmployeeType` demonstrating `values()` and `valueOf()` |
| 9 | Wrappers & autoboxing | `Integer.valueOf()` in `Validator` and `Repository`; `Map<Integer, Employee>` |
| 10 | Generics | Bounded generic `Repository<T extends Employee>` |
| 11 | Control structures & collections | Menu `switch`, validation `while` loops, tax `if-else` slabs, `HashMap`, `ArrayList`, `LinkedHashMap` |

---

## 11. Testing and Results

All 13 core and boundary test cases were executed against the compiled JDK 17 classes (`out/`) using `VerificationSuite`, and all 13 passed (`13 passed, 0 failed`). Additionally, JUnit 5 test classes are provided under `src/test/java/payroll/` with `pom.xml` for Maven/IDE execution (Maven/JUnit jars were not pre-installed on the test workstation).

### Sample Console Output Evidence

Excerpt from `docs/SAMPLE_CONSOLE_OUTPUT.txt` (captured from an actual run of `payroll.main.PayrollApp`):

```text
--- Add New Employee ---
Enter Employee ID (positive integer): [Invalid Input] Invalid Employee ID 'abc'. Please enter a valid numeric ID.
Enter Employee ID (positive integer): Enter Employee Name: Available Departments: [CSE, ISE, ECE, MECH, ADMIN]
Enter Department: [Invalid Input] Invalid department 'CIVIL'. Valid options: [CSE, ISE, ECE, MECH, ADMIN]
...
[Success] Added Full-Time Employee (ID: 101, Name: Aarav Sharma, Net Salary: INR 45550.00)
...
OVERALL PAYROLL SUMMARY (After join()) -> Employees: 6 | Gross: INR 320500.00 | Net: INR 282566.67
```

*(See [`TEST_CASES.md`](TEST_CASES.md) for the complete 13-case pass/fail table and [`docs/SAMPLE_CONSOLE_OUTPUT.txt`](docs/SAMPLE_CONSOLE_OUTPUT.txt) for the full console session.)*

---

## 12. Limitations

1. Console-based interface without a graphical user interface (as specified by the synopsis).
2. In-memory `HashMap` storage (records do not persist across application restarts, except exported payslip `.txt` files).
3. Tax slabs and allowances are simplified academic constants rather than real statutory rules.

---

## 13. Future Enhancements

1. Persistent relational storage using JDBC and MySQL.
2. JavaFX or Swing desktop GUI.
3. Attendance, leave, and overtime tracking integration.
4. PDF payslip generation and automated email dispatch.
5. Role-based authentication for HR Administrators and Employees.

---

## 14. Conclusion

The **Employee Payroll System** successfully achieves all objectives defined in the synopsis and planned through Week 10 of the project diary. By combining clean OOP design, type-safe generics, custom exception handling, enumerations, file output, and multithreaded department payroll processing, the application provides a reliable and easy-to-demonstrate academic prototype for `1BCS302`.

---

## 15. References

1. Herbert Schildt, *Java: The Complete Reference*, McGraw-Hill Education.
2. Oracle Java SE 17 Documentation and Tutorials: https://docs.oracle.com/en/java/javase/17/
3. Course Laboratory Manual, *Object Oriented Programming with Java (1BCS302)*, 2025 Scheme, GSKSJTI, Bengaluru.
4. Project Synopsis & Project Diary for Java Micro Project (*Employee Payroll System*, 1BCS302).


---

## 16. Spring Boot + React Web Architecture Migration (Update)

The project has been transformed into a full-stack **Spring Boot 3.5 (`com.payroll`) + React (Vite + TypeScript + Tailwind CSS)** web application while preserving all `1BCS302` OOP concepts:

- **Preserved Academic Packages:** `com.payroll.enums`, `com.payroll.model`, `com.payroll.repository` (`ConcurrentHashMap`-backed `Repository<T extends Employee>`), `com.payroll.service` (`Payable`, `PayrollService`, `PayslipGenerator`, `PayrollTask extends Thread`, `SalaryBreakdown`, `LoanDeductionItem`), `com.payroll.exceptions`, and `com.payroll.util` (`PayrollConfig`, `Validator`).
- **Web & Security Layers:**
  - REST controllers (`EmployeeController`, `LoanController`, `PayrollRunController`, `AuthController`, `LoginPageController`) and centralized `GlobalExceptionHandler` (including `403` JSON handling for `AccessDeniedException`).
  - Spring Security session authentication (`JSESSIONID`), `XSRF-TOKEN` CSRF protection (`CsrfCookieFilter`), and a styled Thymeleaf `/login` page branded for **GSKSJTI**.
  - **Role-Based Access Control (RBAC):**
    - `admin` / `admin123` (`ROLE_ADMIN`, override via `APP_ADMIN_USERNAME` / `APP_ADMIN_PASSWORD`) — full read/write access.
    - `user` / `user123` (`ROLE_USER`, override via `APP_USER_USERNAME` / `APP_USER_PASSWORD`) — read-only viewer (directory, search/filter, loan preview, payslip view/download, dry-run department payroll summary); all mutating API routes and side-effecting flags (`saveFiles`, `postLoans`) return `403 Forbidden`, and edit controls are hidden in the UI.
- **Extended Modules:**
  - **Leave Management:** Monthly Paid/Sick/Unpaid tracking in whole or half days with automatic excess-allowance rollover into unpaid deductions (`grossSalary / 30` per day).
  - **Employee Loan Deduction System:** Multiple active loans per employee with optional reducing-balance annual interest (`0%`–`60%`), deterministic oldest-first net-pay capping, final-month clamping with automatic `PAID_OFF` status, and explicit balance posting (single EMI, all EMIs, or optional checkbox during department payroll).
- **Single-JAR Frontend Delivery:** React UI lives in `frontend/` and builds into `src/main/resources/static/` via Vite.
- **Automated & Browser Verification:** All **11/11** JUnit 5 + Spring MockMvc tests pass (`PayrollServiceTest` — 7 tests, `PayrollApiMockMvcTest` — 4 tests including full `ROLE_USER` RBAC enforcement), alongside a 13-flow live browser QA verification pass.
