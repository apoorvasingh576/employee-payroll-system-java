# Test Cases and Execution Results – Employee Payroll System

## Test Environment Note

- **JDK Version:** `17.0.19` (`javac 17.0.19`)
- **JUnit 5 Test Suite:** Written in `src/test/java/payroll/` (`EmployeeHierarchyTest.java`, `RepositoryTest.java`, `ValidatorTest.java`, `PayrollServiceTest.java`, `PayslipAndThreadTest.java`) and configured in `pom.xml` (`junit-jupiter` 5.10.2).
- **Execution Method on This Machine:** Because Maven (`mvn`) and JUnit jars were not installed locally on this workstation, every test case below was executed directly against the compiled JDK 17 classes (`out/`) using a standalone Java verification runner (`VerificationSuite`) **and** verified end-to-end through a live scripted run of `payroll.main.PayrollApp` (recorded in [`docs/SAMPLE_CONSOLE_OUTPUT.txt`](docs/SAMPLE_CONSOLE_OUTPUT.txt)).

---

## Test Case Execution Matrix

| Test ID | Scenario | Input | Expected Output | Actual Output Observed | Status |
|---|---|---|---|---|---|
| **TC-01** | Valid Full-Time Employee | ID `101`, Name `Aarav Sharma`, Dept `CSE`, Basic `40000` | Basic `40000.00`, HRA `8000.00`, DA `4000.00`, Gross `52000.00`, PF `4800.00`, PT `200.00`, IT `1450.00`, Net `45550.00` | `Gross=52000.00, PF=4800.00, PT=200.00, IT=1450.00, Net=45550.00` | **PASS** |
| **TC-02** | Part-Time Employee | ID `103`, Rate `300`, Hours `80` | Basic `24000.00`, HRA `0.00`, DA `0.00`, PF `0.00`, PT `200.00`, IT `0.00`, Net `23800.00` | `Basic=24000.00, PF=0.00, Net=23800.00` | **PASS** |
| **TC-03** | Duplicate Employee ID | Add ID `101` twice | `DuplicateEmployeeException` caught and reported; app continues | `Employee with ID 101 already exists in the repository.` | **PASS** |
| **TC-04** | Negative Salary | Basic salary `-500` | `InvalidEmployeeDataException` thrown; console prompts re-entry | `Basic salary must be greater than zero (received: -500.0).` | **PASS** |
| **TC-05** | Non-numeric ID | ID input `abc` | `NumberFormatException` caught, wrapped in `InvalidEmployeeDataException`; user asked to re-enter | `Invalid Employee ID 'abc'. Please enter a valid numeric ID.` | **PASS** |
| **TC-06** | Missing Employee Search | Search ID `999` | `EmployeeNotFoundException` caught and reported | `No employee found with ID 999.` | **PASS** |
| **TC-07** | Invalid Department Enum | Department input `CIVIL` | `IllegalArgumentException` from `Department.valueOf()` caught; valid options shown | `Invalid department 'CIVIL'. Valid options: [CSE, ISE, ECE, MECH, ADMIN]` | **PASS** |
| **TC-08** | Department Payroll (Multithreaded) | CSE with 3 employees (`101`, `102`, `107`) | `PayrollTask` thread generates all CSE payslips; totals computed after `join()` | `Thread=PayrollThread-CSE, Count=3, Gross=197000.00, Net=170666.67` | **PASS** |
| **TC-09** | Manager Salary Calculation | ID `102`, Basic `60000`, Allowance `10000`, Bonus `5000` | Gross `93000.00`, PF `7200.00`, PT `200.00`, IT `6033.33`, Net `79566.67` | `Gross=93000.00, Net=79566.67` | **PASS** |
| **TC-10** | Intern Stipend Calculation | ID `104`, Stipend `15000` | Basic `15000.00`, PF `0.00`, PT `0.00`, IT `0.00`, Net `15000.00` | `Stipend=15000.00, PF=0.00, Net=15000.00` | **PASS** |
| **TC-11** | Runtime Polymorphism (`Payable[]`) | Array of all 4 subclasses | Each `calculateNetSalary()` invokes subclass logic dynamically | All 4 subtypes returned exact expected net salaries | **PASS** |
| **TC-12** | Repository Update & Delete | Update ID `201` basic `50000 -> 55000`, then delete ID `201` | Updated salary persisted; delete removes entry and subsequent lookup fails | `Updated basic=55000.00, deleted ID=201` | **PASS** |
| **TC-13** | Payslip Text File Export | Save payslip for ID `101` to file | Formatted `.txt` file created containing employee and net salary details | `payslips/payslip_101_Aarav_Sharma.txt` created and verified | **PASS** |
