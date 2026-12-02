# UML Class Diagram & Package Design – Employee Payroll System

## 1. Class Hierarchy & Relationships

```mermaid
classDiagram
    class Payable {
        <<interface>>
        +calculateNetSalary() double
    }

    class Employee {
        <<abstract>>
        -int employeeId
        -String name
        -Department department
        -Designation designation
        -LocalDate joiningDate
        #Employee(int, String, Department, Designation, LocalDate)
        +calculateBasic()* double
        +getEmployeeType()* EmployeeType
        +calculateHRA() double
        +calculateDA() double
        +calculatePF() double
        +calculateGrossSalary() double
        +calculateProfessionalTax() double
        +calculateIncomeTax() double
        +calculateTotalDeductions() double
        +calculateNetSalary() double
        +getSummaryLine() String
    }

    class FullTimeEmployee {
        -double basicSalary
        +FullTimeEmployee(int, String, Department, Designation, LocalDate, double)
        +calculateBasic() double
        +calculateHRA() double
        +calculateDA() double
        +calculatePF() double
        +getEmployeeType() EmployeeType
    }

    class Manager {
        -double managementAllowance
        -double performanceBonus
        +Manager(int, String, Department, Designation, LocalDate, double, double, double)
        +calculateGrossSalary() double
        +getEmployeeType() EmployeeType
    }

    class PartTimeEmployee {
        -double hourlyRate
        -double hoursWorked
        +PartTimeEmployee(int, String, Department, Designation, LocalDate, double, double)
        +calculateBasic() double
        +getEmployeeType() EmployeeType
    }

    class Intern {
        -double monthlyStipend
        +Intern(int, String, Department, Designation, LocalDate, double)
        +calculateBasic() double
        +getEmployeeType() EmployeeType
    }

    class Department {
        <<enumeration>>
        CSE
        ISE
        ECE
        MECH
        ADMIN
    }

    class Designation {
        <<enumeration>>
        SOFTWARE_ENGINEER
        SENIOR_ENGINEER
        TECH_LEAD
        PROJECT_MANAGER
        ENGINEERING_MANAGER
        LAB_INSTRUCTOR
        SYSTEM_ADMINISTRATOR
        HR_EXECUTIVE
        INTERN_TRAINEE
    }

    class EmployeeType {
        <<enumeration>>
        FULL_TIME
        PART_TIME
        MANAGER
        INTERN
    }

    class Repository~T extends Employee~ {
        -Map~Integer, T~ storage
        +add(T) void
        +find(int) T
        +update(T) void
        +remove(int) T
        +getAll() List~T~
        +findByDepartment(Department) List~T~
        +exists(int) boolean
        +size() int
    }

    class PayrollService {
        -Repository~Employee~ repository
        -PayslipGenerator payslipGenerator
        +addEmployee(Employee) void
        +getAllEmployees() List~Employee~
        +searchEmployeeById(int) Employee
        +updateEmployee(Employee) void
        +deleteEmployee(int) Employee
        +calculateTotalNetPayroll() double
        +generateIndividualPayslip(int) String
        +saveIndividualPayslip(int, Path) Path
        +processDepartmentPayroll(Department, boolean, Path) DepartmentPayrollSummary
    }

    class PayslipGenerator {
        +formatPayslip(Employee) String
        +displayPayslip(Employee) void
        +savePayslipToFile(Employee, Path) Path
    }

    class PayrollTask {
        <<Thread>>
        -Department department
        -List~Employee~ employees
        -double departmentTotalGross
        -double departmentTotalNet
        +run() void
        +getDepartmentTotalGross() double
        +getDepartmentTotalNet() double
    }

    class SalaryBreakdown {
        +fromEmployee(Employee)$ SalaryBreakdown
    }

    class Validator {
        +parseEmployeeId(String)$ int
        +validateName(String)$ String
        +validateSalaryOrStipend(double, String)$ double
        +validateHourlyRate(double)$ double
        +validateHoursWorked(double)$ double
        +validateDepartment(String)$ Department
        +validateDesignation(String)$ Designation
        +validateEmployeeType(String)$ EmployeeType
        +validateJoiningDate(String)$ LocalDate
    }

    class PayrollConfig {
        +HRA_RATE$ double
        +DA_RATE$ double
        +PF_RATE$ double
        +round(double)$ double
        +calculateProfessionalTax(double)$ double
        +calculateMonthlyIncomeTax(double)$ double
    }

    class PayrollApp {
        -PayrollService payrollService
        -Scanner scanner
        +main(String[])$ void
        +run() void
    }

    Payable <|.. Employee
    Employee <|-- FullTimeEmployee
    FullTimeEmployee <|-- Manager
    Employee <|-- PartTimeEmployee
    Employee <|-- Intern

    Employee --> Department
    Employee --> Designation
    Employee --> EmployeeType

    Repository o-- Employee
    PayrollService --> Repository
    PayrollService --> PayslipGenerator
    PayrollService ..> PayrollTask : spawns & joins
    PayrollTask --> PayslipGenerator
    PayslipGenerator ..> SalaryBreakdown : uses
    PayrollApp --> PayrollService
    PayrollApp ..> Validator : validates input
    Employee ..> PayrollConfig : reads rates
```

---

## 2. Package Dependency Diagram

```mermaid
flowchart TD
    main["payroll.main (PayrollApp)"] --> service["payroll.service (Payable, PayrollService, PayslipGenerator, PayrollTask, SalaryBreakdown)"]
    main --> util["payroll.util (Validator, PayrollConfig)"]
    main --> model["payroll.model (Employee, FullTimeEmployee, PartTimeEmployee, Manager, Intern)"]
    main --> enums["payroll.enums (Department, Designation, EmployeeType)"]
    main --> exceptions["payroll.exceptions (InvalidEmployeeDataException, EmployeeNotFoundException, DuplicateEmployeeException)"]

    service --> repository["payroll.repository (Repository&lt;T extends Employee&gt;)"]
    service --> model
    service --> enums
    service --> exceptions
    service --> util

    repository --> model
    repository --> enums
    repository --> exceptions

    model --> enums
    model --> service
    model --> util

    util --> enums
    util --> exceptions
```
