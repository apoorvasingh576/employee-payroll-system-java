# Use-Case Diagram – Employee Payroll System

## 1. Actor and System Use Cases

```mermaid
flowchart LR
    User(["Payroll Administrator / HR Operator"])

    subgraph EPS["Employee Payroll System (Console Application)"]
        UC1(["UC-1: Add Employee Record"])
        UC2(["UC-2: View All Employees"])
        UC3(["UC-3: Search Employee by ID"])
        UC4(["UC-4: Update Employee Details"])
        UC5(["UC-5: Delete Employee Record"])
        UC6(["UC-6: Generate Individual Payslip"])
        UC7(["UC-7: Save Payslip to Text File"])
        UC8(["UC-8: Process Department-wise Payroll (Multithreaded)"])
        UC9(["UC-9: Load Sample Demo Data"])
        UC10(["UC-10: Validate Input & Handle Exceptions"])
    end

    User --> UC1
    User --> UC2
    User --> UC3
    User --> UC4
    User --> UC5
    User --> UC6
    User --> UC8
    User --> UC9

    UC1 -.->|"includes"| UC10
    UC3 -.->|"includes"| UC10
    UC4 -.->|"includes"| UC10
    UC5 -.->|"includes"| UC10
    UC6 -.->|"extends (optional export)"| UC7
    UC8 -.->|"extends (optional export)"| UC7
```

---

## 2. Use-Case Summary

| Use Case ID | Name | Primary Flow | Exception / Alternate Flow |
|---|---|---|---|
| UC-1 | Add Employee Record | Enter ID, name, department, designation, joining date, category, and salary fields; store in `Repository<Employee>`. | Invalid fields trigger `InvalidEmployeeDataException` and re-prompt; duplicate ID throws `DuplicateEmployeeException`. |
| UC-2 | View All Employees | Display sorted table of all employees with gross and net pay plus total payroll. | Displays friendly message if repository is empty. |
| UC-3 | Search Employee by ID | Look up employee in `HashMap<Integer, Employee>` by ID and print summary row. | Missing ID throws `EmployeeNotFoundException`. |
| UC-4 | Update Employee Details | Search employee by ID, edit selected fields (or press Enter to keep current), and update repository. | Missing ID throws `EmployeeNotFoundException`; invalid fields trigger re-entry. |
| UC-5 | Delete Employee Record | Remove employee by ID from `Repository<Employee>`. | Missing ID throws `EmployeeNotFoundException`. |
| UC-6 | Generate Individual Payslip | Compute breakdown polymorphically and print formatted payslip. | Missing ID throws `EmployeeNotFoundException`. |
| UC-7 | Save Payslip to Text File | Export formatted payslip to `payslips/payslip_<id>_<name>.txt`. | Catches `IOException` and reports error cleanly. |
| UC-8 | Process Department-wise Payroll | Group employees by department, spawn `PayrollTask` threads, `join()` all threads, print department & overall totals. | Displays message if repository or chosen department has no records. |
| UC-9 | Load Sample Demo Data | Populate 6 representative employees across all 4 categories and 5 departments. | Skips any IDs already present in the repository. |
| UC-10 | Validate Input & Handle Exceptions | Static checks in `Validator` plus custom exceptions keep the menu loop running safely. | Never terminates unexpectedly on invalid user input. |
