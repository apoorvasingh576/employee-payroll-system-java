# UML Class Diagram & Package Design – Employee Payroll System (Spring Boot)

## 1. Class Hierarchy & Relationships

```mermaid
classDiagram
    class Payable {
        <<interface>>
        +calculateSalaryBreakdown() SalaryBreakdown
        +calculateGrossSalary() double
        +calculateNetSalary() double
    }

    class Employee {
        <<abstract>>
        -int employeeId
        -String organization
        -String name
        -Department department
        -Designation designation
        -String joiningDate
        -EmployeeType employeeType
        -LeaveDetails leave
        -List~LoanRecord~ loans
        +calculateBasicPay()* double
        +calculateHra() double
        +calculateDa() double
        +calculateManagementAllowance() double
        +calculatePerformanceBonus() double
        +calculatePfDeduction() double
        +calculateSalaryBreakdown() SalaryBreakdown
        +withLeave(LeaveDetails)* Employee
        +withLoans(List~LoanRecord~)* Employee
    }

    class FullTimeEmployee {
        -double basicSalary
    }

    class Manager {
        -double managementAllowance
        -double performanceBonus
    }

    class PartTimeEmployee {
        -double hourlyRate
        -double hoursWorked
    }

    class Intern {
        -double monthlyStipend
    }

    class LeaveDetails {
        <<record>>
        +paidLeaveAllowance double
        +sickLeaveAllowance double
        +paidLeaveTaken double
        +sickLeaveTaken double
        +unpaidLeaveTaken double
    }

    class LoanRecord {
        <<record>>
        +id String
        +label String
        +principal double
        +annualInterestRate double
        +monthlyEmi double
        +remainingBalance double
        +startDate String
        +status LoanStatus
        +paymentsCount int
        +lastPaymentDate String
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

    class LoanStatus {
        <<enumeration>>
        ACTIVE
        PAUSED
        PAID_OFF
    }

    class Repository~T extends Employee~ {
        -ConcurrentHashMap~Integer, T~ storage
        +add(T) void
        +find(int) T
        +update(T) void
        +remove(int) T
        +getAll() List~T~
        +findByDepartment(Department) List~T~
        +exists(int) boolean
        +size() int
        +clear() void
    }

    class PayrollService {
        -Repository~Employee~ repository
        -Object mutationLock
        -Path payslipsDir
        +addEmployee(Employee) EmployeeWithSalary
        +getAllEmployees() List~EmployeeWithSalary~
        +searchEmployeeById(int) EmployeeWithSalary
        +updateEmployee(Employee) EmployeeWithSalary
        +updateEmployeeLeave(int, LeaveDetails) EmployeeWithSalary
        +addEmployeeLoan(int, LoanCreateInput) AddLoanOutcome
        +updateEmployeeLoan(int, LoanRecord) EmployeeWithSalary
        +postEmployeeLoanPayment(int, String) PostLoanOutcome
        +postAllEmployeeLoanPayments(int) PostAllLoansOutcome
        +deleteEmployeeLoan(int, String) EmployeeWithSalary
        +deleteEmployee(int) Employee
        +generateIndividualPayslip(int) PayslipResult
        +processDepartmentPayroll(Department, boolean, boolean) DepartmentPayrollSummary
        +loadSampleEmployees() int
    }

    class PayslipGenerator {
        +getPayslipFileName(Employee)$ String
        +formatPayslipText(Employee)$ String
        +saveToDisk(Path, String, String)$ String
    }

    class PayrollTask {
        <<Thread>>
        -Department department
        -List~Employee~ employees
        -Path saveDir
        -boolean postLoans
        +run() void
        +getResult() DepartmentResult
        +getLoansPosted() int
        +getLoanAmountPosted() double
    }

    class SalaryBreakdown {
        <<record>>
    }

    class LoanDeductionItem {
        <<record>>
    }

    class Validator {
        +parseEmployeeId(Object)$ int
        +validateEmployeePayload(Map, LeaveDetails, List)$ Employee
        +validateLeaveDetails(Object, EmployeeType, LeaveDetails)$ LeaveDetails
        +validateLoanCreatePayload(Map)$ LoanCreateInput
        +validateLoanUpdatePayload(Map, LoanRecord)$ LoanRecord
    }

    class PayrollConfig {
        +roundCurrency(double)$ double
        +calculateProfessionalTax(double)$ double
        +calculateMonthlyIncomeTax(double)$ double
        +estimateLoanPayoffMonths(double, double, double)$ Integer
    }

    class EmployeeController {
        +listAll() Map
        +findOne(String) EmployeeWithSalary
        +create(Map) ResponseEntity
        +update(String, Map) EmployeeWithSalary
        +updateLeave(String, Map) EmployeeWithSalary
        +remove(String) Map
        +loadSamples() Map
    }

    class LoanController {
        +addLoan(String, Map) ResponseEntity
        +editLoan(String, String, Map) EmployeeWithSalary
        +postSingle(String, String) PostLoanOutcome
        +postAll(String) PostAllLoansOutcome
        +deleteLoan(String, String) EmployeeWithSalary
    }

    class PayrollRunController {
        +getPayslip(String) PayslipResult
        +savePayslip(String) Map
        +downloadPayslip(String) ResponseEntity
        +runDepartmentPayroll(Map, Authentication) DepartmentPayrollSummary
    }

    class AuthController {
        +currentUser(Authentication) Map
    }

    class LoginPageController {
        +showLoginPage(Model) String
    }

    class GlobalExceptionHandler {
        +handleDuplicate(DuplicateEmployeeException) ResponseEntity
        +handleNotFound(EmployeeNotFoundException) ResponseEntity
        +handleInvalid(InvalidEmployeeDataException) ResponseEntity
        +handleAccessDenied(AccessDeniedException) ResponseEntity
    }

    class SecurityConfig {
        +passwordEncoder() PasswordEncoder
        +userDetailsService(PasswordEncoder, String, String, String, String) UserDetailsService
        +securityFilterChain(HttpSecurity) SecurityFilterChain
    }

    class CsrfCookieFilter {
        #doFilterInternal(HttpServletRequest, HttpServletResponse, FilterChain) void
    }

    Payable <|.. Employee
    Employee <|-- FullTimeEmployee
    FullTimeEmployee <|-- Manager
    Employee <|-- PartTimeEmployee
    Employee <|-- Intern

    Employee --> Department
    Employee --> Designation
    Employee --> EmployeeType
    Employee o-- LeaveDetails
    Employee o-- LoanRecord
    LoanRecord --> LoanStatus

    Repository o-- Employee
    PayrollService --> Repository
    PayrollService ..> PayslipGenerator
    PayrollService ..> PayrollTask : spawns & joins
    PayrollTask --> PayslipGenerator
    PayrollTask --> PayrollService : posts EMIs
    SalaryBreakdown o-- LoanDeductionItem
    Employee ..> SalaryBreakdown : produces
    Employee ..> PayrollConfig : reads rates

    EmployeeController --> PayrollService
    LoanController --> PayrollService
    PayrollRunController --> PayrollService
    EmployeeController ..> Validator
    LoanController ..> Validator
    PayrollRunController ..> Validator
    SecurityConfig ..> CsrfCookieFilter : registers
    PayrollRunController ..> GlobalExceptionHandler : throws 403/400/404
```

---

## 2. Package Dependency Diagram

```mermaid
flowchart TD
    ui["React SPA (frontend/ -> static/)"] --> web["com.payroll.controller & config"]
    web --> service["com.payroll.service"]
    web --> util["com.payroll.util"]
    web --> exceptions["com.payroll.exceptions"]

    service --> repository["com.payroll.repository"]
    service --> model["com.payroll.model"]
    service --> enums["com.payroll.enums"]
    service --> exceptions
    service --> util

    repository --> model
    repository --> enums
    repository --> exceptions

    model --> enums
    model --> service
    model --> util

    util --> model
    util --> enums
    util --> exceptions
```
