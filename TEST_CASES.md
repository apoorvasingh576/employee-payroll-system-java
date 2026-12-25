# Test Cases and Execution Results – Employee Payroll System

## Test Environment

- **Build & Test Tool:** Apache Maven `3.9.9` via wrapper (`.\mvnw.cmd -o test`)
- **Framework:** Spring Boot `3.5.16` (Java `21` bytecode target, verified on JDK `27.0.1.0.3`)
- **Automated Suites:**
  - `src/test/java/com/payroll/service/PayrollServiceTest.java` (**7 tests**)
  - `src/test/java/com/payroll/controller/PayrollApiMockMvcTest.java` (**4 tests**)
- **Latest Result:** **11 / 11 tests passed** (`BUILD SUCCESS`)
- **Frontend Check:** `npm.cmd --prefix frontend run lint` (`tsc --noEmit`) and `npm.cmd --prefix frontend run build` passed with zero errors.
- **Historical CLI Output:** [`docs/SAMPLE_CONSOLE_OUTPUT.txt`](docs/SAMPLE_CONSOLE_OUTPUT.txt) preserves the original Java console execution log.

---

## Automated JUnit 5 & Spring MockMvc Matrix

| Test ID | Class | Test Method | Scenario Verified | Status |
|---|---|---|---|---|
| **AT-01** | `PayrollServiceTest` | `startsEmptyAndLoadsSamplesIdempotently` | Repository starts empty (`0`), `loadSampleEmployees()` adds `6` (`101`–`106`), re-run adds `0`. | **PASS** |
| **AT-02** | `PayrollServiceTest` | `computesFullTimeManagerPartTimeAndInternBreakdowns` | Polymorphic Basic, HRA, DA, PF, PT, progressive IT, Gross, and Net across all 4 employee categories. | **PASS** |
| **AT-03** | `PayrollServiceTest` | `rollsExcessPaidAndSickLeaveIntoUnpaidDeduction` | Excess Paid/Sick days roll into unpaid days; rounded daily rate (`65000 / 30 = 2166.67`) × `2.5` = `5416.68`. | **PASS** |
| **AT-04** | `PayrollServiceTest` | `capsMultipleLoansOldestFirstAndComputesReducingBalanceInterest` | Reducing-balance monthly interest (`12%/yr`), deterministic oldest-first capping to available net pay (`0.00` floor), shortfall tracking, and single EMI posting. | **PASS** |
| **AT-05** | `PayrollServiceTest` | `clampsFinalLoanPaymentAndMarksPaidOff` | Final payment clamped to remaining balance + interest; loan transitions to `PAID_OFF` with balance `0.00`. | **PASS** |
| **AT-06** | `PayrollServiceTest` | `rejectsDuplicateMissingAndInvalidRecords` | Throws `DuplicateEmployeeException`, `EmployeeNotFoundException`, and `InvalidEmployeeDataException` on bad IDs, hours (`> 744`), and non-half-day leave (`1.25`). | **PASS** |
| **AT-07** | `PayrollServiceTest` | `processesDepartmentPayrollConcurrentlyAndSavesPayslips` | `PayrollTask` worker threads process all 5 departments concurrently, save 60-col `.txt` payslips, keep balances untouched on dry run, and commit EMIs when `postLoans=true`. | **PASS** |
| **AT-08** | `PayrollApiMockMvcTest` | `unauthenticatedRequestsAreProtected` | `GET /` redirects (`302`) to `/login`; `GET /api/employees` returns `401`; `GET /login` renders `200`. | **PASS** |
| **AT-09** | `PayrollApiMockMvcTest` | `authenticatedUserMetadataAndSampleFlow` | `ADMIN` accesses `GET /api/auth/me`, loads samples (`6`), and lists `6` employees. | **PASS** |
| **AT-10** | `PayrollApiMockMvcTest` | `fullCrudLeaveLoanPayslipAndDepartmentLifecycle` | Full CSRF-protected lifecycle: create (`201`), duplicate (`409`), leave patch, loan add, employee update preserving leave & loans, payslip JSON/download, department payroll w/ `postLoans=true`, delete (`200`), lookup after delete (`404`). | **PASS** |
| **AT-11** | `PayrollApiMockMvcTest` | `viewerRoleHasReadOnlyAccessAndCannotModifyRecords` | `USER` (`ROLE_USER`) reads directory, employee, payslip JSON/download, and dry-run department summary (`200`), while `saveFiles=true`, `postLoans=true`, and every mutating endpoint return `403 FORBIDDEN`. | **PASS** |

---

## Live Browser QA Summary (`http://localhost:8080`)

All **13 end-to-end flows** passed with zero console errors and zero unexpected HTTP `4xx`/`5xx` errors:
1. Unauthenticated redirect from `/` to `/login` (`GSKSJTI` footer branding, `P` badge, demo account hints).
2. Invalid password inline error alert (`Invalid username or password. Please try again.`).
3. Valid `admin` / `admin123` sign-in to initially empty directory.
4. Load Sample Data (`101`–`106`, `Gross INR 317500.00`, `Net INR 262600.00`).
5. Search by ID (`105` Vikram Rao), clear, and department filter (`CSE`).
6. Add employee (`#501` Ananya Joshi) and KPI refresh (`Employees = 7`).
7. Edit employee (`#501` Basic Salary `45000 -> 50000`).
8. Leave update (`#501` Unpaid Leave = `1`, live preview & saved deduction).
9. Loan add, Pause/Resume (including paused balance subtitle), and Post EMI (`10000 -> 7500`).
10. Payslip Structured View, 60-col raw `.txt` view, and Save to `payslips/`.
11. Department Payroll dry run (`ALL`, 5 worker threads) and `CSE` run with `postLoans=true` (`#101` loan balance `40000 -> 35000`).
12. Delete `#501` (`Confirm`) and verify KPIs restore to `6` employees.
13. Sign Out redirects to `/login?logout=true` with confirmation alert.

*Read-only `user` / `user123` UI controls and API restrictions are verified by `AT-11` (`PayrollApiMockMvcTest`).*
