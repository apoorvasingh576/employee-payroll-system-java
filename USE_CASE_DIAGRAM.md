# Use-Case Diagram – Employee Payroll System (Spring Boot Web App)

## 1. Actors and System Use Cases

```mermaid
flowchart LR
    Admin(["Payroll Administrator (ROLE_ADMIN)"])
    Viewer(["Viewer / Read-Only User (ROLE_USER)"])

    subgraph EPS["Employee Payroll System (Spring Boot + React)"]
        UC0(["UC-0: Sign In / Sign Out (Spring Security)"])
        UC1(["UC-1: Add / Edit / Delete Employee"])
        UC2(["UC-2: Search & Filter Directory"])
        UC3(["UC-3: Load Sample Demo Data (101-106)"])
        UC4(["UC-4: Manage Paid, Sick & Unpaid Leave"])
        UC5(["UC-5: Manage Employee Loans & Post EMIs"])
        UC5R(["UC-5a: View Loans & Deduction Preview"])
        UC6(["UC-6: View Individual Payslip"])
        UC7(["UC-7: Save .txt Payslip to Server Disk"])
        UC7D(["UC-7a: Download .txt Payslip"])
        UC8(["UC-8: Run Department Payroll (Dry Run)"])
        UC8W(["UC-8a: Run Department Payroll w/ Save or Post EMIs"])
        UC9(["UC-9: Validate Input & Enforce RBAC"])
    end

    Admin --> UC0
    Admin --> UC1
    Admin --> UC2
    Admin --> UC3
    Admin --> UC4
    Admin --> UC5
    Admin --> UC6
    Admin --> UC8
    Admin --> UC8W

    Viewer --> UC0
    Viewer --> UC2
    Viewer --> UC5R
    Viewer --> UC6
    Viewer --> UC7D
    Viewer --> UC8

    UC1 -.->|"includes"| UC9
    UC2 -.->|"includes"| UC9
    UC4 -.->|"includes"| UC9
    UC5 -.->|"includes"| UC9
    UC6 -.->|"extends"| UC7
    UC6 -.->|"extends"| UC7D
    UC8W -.->|"extends"| UC7
    UC8W -.->|"extends"| UC5
```

---

## 2. Use-Case Summary

| Use Case ID | Name | Allowed Role(s) | Primary Flow | Exception / Alternate Flow |
|---|---|---|---|---|
| UC-0 | Sign In / Sign Out | `ADMIN`, `USER` | Authenticate via styled `GSKSJTI` `/login` page (session cookie + CSRF token); sign out via header button. | Unauthenticated API requests return `401`; bad credentials show inline error banner. |
| UC-1 | Add / Edit / Delete Employee | `ADMIN` only | Manage Full-Time, Manager, Part-Time, and Intern records in `Repository<Employee>` via REST endpoints. | `USER` receives `403 Forbidden`; duplicate ID `409`; invalid input `400`; missing ID `404`. |
| UC-2 | Search & Filter Directory | `ADMIN`, `USER` | Search by numeric ID or filter by organization, department, and employee category. | Invalid or missing ID displays a descriptive inline banner. |
| UC-3 | Load Sample Demo Data | `ADMIN` only | Idempotently seeds 6 representative employees (`101`–`106`) with leave and loan fixtures. | `USER` receives `403 Forbidden`; skips IDs already present in memory. |
| UC-4 | Manage Leave | `ADMIN` only | Edit monthly Paid/Sick allowances and Paid/Sick/Unpaid days taken (whole or half days) with live payroll preview. | `USER` receives `403 Forbidden`; total `> 31` days is rejected. |
| UC-5 / UC-5a | Manage / View Loans & Post EMIs | `ADMIN` (edit/post), `USER` (view only) | Admins add, edit, pause/resume, delete, and post monthly EMIs for multiple reducing-balance loans; viewers inspect balances and live previews in read-only mode. | Net-pay safety cap prevents negative salaries; final payment marks loan `PAID_OFF`; `USER` mutations return `403`. |
| UC-6 | View Individual Payslip | `ADMIN`, `USER` | Render both structured breakdown and exact 60-column text payslip including leave and itemized loan deductions. | Missing ID returns `404`. |
| UC-7 / UC-7a | Save / Download `.txt` Payslip | Save: `ADMIN` only; Download: `ADMIN`, `USER` | Admins save payslip to `payslips/payslip_<id>_<name>.txt`; both roles can download `.txt` directly. | Path traversal is blocked; `USER` save-to-disk returns `403`. |
| UC-8 / UC-8a | Process Department Payroll | Dry run: `ADMIN`, `USER`; Save / Post EMIs: `ADMIN` only | Launch one `PayrollTask` thread per active department, `join()` threads, and merge thread-local totals. | `USER` requesting `saveFiles=true` or `postLoans=true` receives `403 Forbidden`. |
| UC-9 | Validate Input & Enforce RBAC | System | Static checks in `Validator`, custom checked exceptions in `GlobalExceptionHandler`, and Spring Security RBAC guards. | Returns structured JSON `{ error, code }` responses cleanly. |
