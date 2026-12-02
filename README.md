# Employee Payroll System (Java Micro Project – 1BCS302)

A console-based, menu-driven **Employee Payroll System** built in **Java 17** for the III Semester B.E. (CSE) course **Object Oriented Programming with Java (1BCS302)** at **Government Sri Krishnarajendra Silver Jubilee Technological Institute (GSKSJTI), Bengaluru**.

---

## 1. Objectives

1. Model payroll entities using classes, objects, parameterised constructors, and encapsulation.
2. Apply inheritance, abstract classes (`Employee`), interfaces (`Payable`), method overriding, and runtime polymorphism across employee categories.
3. Organise source code into clean, modular Java packages.
4. Provide robust input validation (`Validator`) and user-defined exceptions (`DuplicateEmployeeException`, `EmployeeNotFoundException`, `InvalidEmployeeDataException`).
5. Use enumerations (`Department`, `Designation`, `EmployeeType`) with `values()` and `valueOf()`.
6. Demonstrate wrapper classes (`Integer.valueOf()`), autoboxing, and bounded generics (`Repository<T extends Employee>` backed by `HashMap<Integer, T>`).
7. Demonstrate multithreading by generating department-wise payslips concurrently with `PayrollTask extends Thread` and `join()`.

---

## 2. Features

- **Employee Management:** Add, View All, Search by ID, Update, and Delete employee records in memory, plus an optional demo-data loader (menu option `9`).
- **Four Employee Categories:**
  - `FullTimeEmployee`: Fixed monthly basic salary + HRA + DA, subject to PF, Professional Tax, and Income Tax.
  - `PartTimeEmployee`: Hourly rate × hours worked; no HRA, DA, or PF deduction.
  - `Manager`: Extends `FullTimeEmployee` with Management Allowance and Performance Bonus included in gross salary.
  - `Intern`: Fixed monthly stipend; no HRA, DA, or PF deduction.
- **Payslip Generation:** Neatly formatted console payslips and optional export to UTF-8 text files under `payslips/`.
- **Multithreaded Department Payroll:** Spawns one `PayrollTask` thread per active department (`start()` + `join()`), aggregates department-wise totals without shared mutable state, and displays overall gross and net expenditure.

---

## 3. Technologies Used

- **Language:** Java (JDK 17+)
- **Core APIs:** `java.util` (`HashMap`, `List`, `Scanner`), `java.time.LocalDate`, `java.nio.file`, `java.lang.Thread`
- **Build / Test Configuration:** Maven (`pom.xml`) and JUnit 5 (`junit-jupiter` 5.10.2)
- **IDE Compatibility:** Eclipse and IntelliJ IDEA

---

## 4. Package Structure

```text
Java Microproject/
├── pom.xml
├── README.md
├── CLASS_DIAGRAM.md
├── USE_CASE_DIAGRAM.md
├── TEST_CASES.md
├── WEEK_10_PROJECT_REPORT.md
├── docs/
│   └── SAMPLE_CONSOLE_OUTPUT.txt
├── payslips/
└── src/
    ├── main/java/payroll/
    │   ├── enums/
    │   │   ├── Department.java
    │   │   ├── Designation.java
    │   │   └── EmployeeType.java
    │   ├── exceptions/
    │   │   ├── DuplicateEmployeeException.java
    │   │   ├── EmployeeNotFoundException.java
    │   │   └── InvalidEmployeeDataException.java
    │   ├── main/
    │   │   └── PayrollApp.java
    │   ├── model/
    │   │   ├── Employee.java
    │   │   ├── FullTimeEmployee.java
    │   │   ├── Intern.java
    │   │   ├── Manager.java
    │   │   └── PartTimeEmployee.java
    │   ├── repository/
    │   │   └── Repository.java
    │   ├── service/
    │   │   ├── Payable.java
    │   │   ├── PayrollService.java
    │   │   ├── PayrollTask.java
    │   │   ├── PayslipGenerator.java
    │   │   └── SalaryBreakdown.java
    │   └── util/
    │       ├── PayrollConfig.java
    │       └── Validator.java
    └── test/java/payroll/
        ├── EmployeeHierarchyTest.java
        ├── PayrollServiceTest.java
        ├── PayslipAndThreadTest.java
        ├── RepositoryTest.java
        └── ValidatorTest.java
```

---

## 5. Instructions to Compile and Run

### Option A: Terminal (JDK 17+ only, no Maven required)

**Windows PowerShell:**
```powershell
New-Item -ItemType Directory -Force -Path out | Out-Null
$files = Get-ChildItem -Recurse -Filter *.java src/main/java | ForEach-Object { $_.FullName }
javac -d out $files
java -cp out payroll.main.PayrollApp
```

**Linux / macOS:**
```bash
mkdir -p out
javac -d out $(find src/main/java -name "*.java")
java -cp out payroll.main.PayrollApp
```

### Option B: Maven (compile, test, run)
```bash
mvn test
mvn exec:java -Dexec.mainClass="payroll.main.PayrollApp"
```

### Option C: IntelliJ IDEA / Eclipse
- **IntelliJ IDEA:** Open the project folder (`pom.xml` is auto-detected, or mark `src/main/java` as Sources Root and `src/test/java` as Test Sources Root) and run `payroll.main.PayrollApp`.
- **Eclipse:** `File -> Import -> Maven -> Existing Maven Projects` (or create a Java Project with `src/main/java` on the Build Path) and run `PayrollApp.java` as a Java Application.

---

## 6. Salary Calculation Assumptions (Simplified Academic Rules)

All rates and thresholds are centralised in `payroll.util.PayrollConfig` and are **simplified demonstration values** (not actual statutory tax rules):

| Component | Rule Configured in `PayrollConfig` |
|---|---|
| **Basic Pay** | Full-Time / Manager: fixed monthly basic; Part-Time: `hourlyRate * hoursWorked`; Intern: fixed monthly stipend |
| **HRA** | `20%` of Basic Pay (Full-Time and Manager only; `0` for Part-Time and Intern) |
| **DA** | `10%` of Basic Pay (Full-Time and Manager only; `0` for Part-Time and Intern) |
| **Manager Additions** | `managementAllowance + performanceBonus` added to Gross Salary |
| **Gross Salary** | `Basic + HRA + DA (+ Management Allowance + Performance Bonus for Manager)` |
| **Provident Fund (PF)** | `12%` of Basic Pay (Full-Time and Manager only; `0` for Part-Time and Intern) |
| **Professional Tax** | Flat `INR 200.00` if monthly Gross Salary `> INR 15,000.00`, else `INR 0.00` |
| **Income Tax (Monthly)** | Progressive annual slabs on `Gross * 12`, divided by `12`: `0%` up to `3,00,000`; `5%` on `3,00,001–6,00,000`; `10%` on `6,00,001–10,00,000`; `15%` above `10,00,000` |
| **Net Salary** | `Gross Salary - (PF + Professional Tax + Monthly Income Tax)` (rounded to 2 decimal places) |

---

## 7. Sample Execution

A full verified console session covering invalid inputs, duplicate ID detection, missing employee search, update, individual payslip export, multithreaded department payroll, and deletion is saved in [`docs/SAMPLE_CONSOLE_OUTPUT.txt`](docs/SAMPLE_CONSOLE_OUTPUT.txt).

Sample generated payslips are stored in [`payslips/`](payslips/).

---

## 8. Team Members

| Sl. No. | Name | USN | Assigned Modules |
|---|---|---|---|
| 1 | B A Nachappa | 1SK25CS012 | `payroll.model`, `payroll.enums` |
| 2 | Apoorva Singh | 1SK25CS009 | `payroll.service`, `payroll.repository` |
| 3 | Rahul Gowda T N | 1SK25CS043 | `payroll.exceptions`, `payroll.util`, `payroll.main` |
