package com.payroll.controller;

import com.payroll.service.PayrollService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PayrollApiMockMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PayrollService payrollService;

    @BeforeEach
    void resetState() {
        payrollService.clearAll();
    }

    @Test
    void unauthenticatedRequestsAreProtected() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Employee Payroll System")));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void authenticatedUserMetadataAndSampleFlow() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"));

        mockMvc.perform(post("/api/employees/load-samples").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.added").value(6))
                .andExpect(jsonPath("$.totalCount").value(6));

        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employees", hasSize(6)));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void fullCrudLeaveLoanPayslipAndDepartmentLifecycle() throws Exception {
        String createBody = """
                {
                  "employeeId": 501,
                  "organization": "Aurora Labs",
                  "name": "Ananya Joshi",
                  "department": "CSE",
                  "designation": "SOFTWARE_ENGINEER",
                  "joiningDate": "2025-01-15",
                  "employeeType": "FULL_TIME",
                  "basicSalary": 40000
                }
                """;

        mockMvc.perform(post("/api/employees")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.employee.employeeId").value(501))
                .andExpect(jsonPath("$.breakdown.grossSalary").value(52000.0));

        // Duplicate returns 409
        mockMvc.perform(post("/api/employees")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_EMPLOYEE"));

        // Update leave
        mockMvc.perform(patch("/api/employees/501/leave")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"unpaidLeaveTaken\": 1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.breakdown.totalUnpaidLeaveDays").value(1.0));

        // Add loan
        mockMvc.perform(post("/api/employees/501/loans")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "label": "Medical Advance",
                                  "principal": 10000,
                                  "annualInterestRate": 0,
                                  "monthlyEmi": 2500,
                                  "startDate": "2026-11-01"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.loan.status").value("ACTIVE"))
                .andExpect(jsonPath("$.breakdown.loanDeduction").value(2500.0));

        // Update employee preserves leave & loans
        String updateBody = """
                {
                  "organization": "Aurora Labs",
                  "name": "Ananya Joshi",
                  "department": "CSE",
                  "designation": "SENIOR_ENGINEER",
                  "joiningDate": "2025-01-15",
                  "basicSalary": 45000
                }
                """;
        mockMvc.perform(put("/api/employees/501")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employee.loans", hasSize(1)))
                .andExpect(jsonPath("$.employee.leave.unpaidLeaveTaken").value(1.0));

        // Payslip preview & download
        mockMvc.perform(get("/api/employees/501/payslip"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text", containsString("Medical Advance")));

        mockMvc.perform(get("/api/employees/501/payslip/download"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("payslip_501_Ananya_Joshi.txt")));

        // Run department payroll with postLoans=true
        mockMvc.perform(post("/api/payroll/department")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"department\": \"CSE\", \"saveFiles\": false, \"postLoans\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEmployeesProcessed").value(1))
                .andExpect(jsonPath("$.totalLoansPosted").value(1))
                .andExpect(jsonPath("$.totalLoanAmountPosted").value(2500.0));

        // Delete employee
        mockMvc.perform(delete("/api/employees/501").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deleted.employeeId").value(501));

        mockMvc.perform(get("/api/employees/501"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "user", roles = {"USER"})
    void viewerRoleHasReadOnlyAccessAndCannotModifyRecords() throws Exception {
        payrollService.loadSampleEmployees();

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("user"))
                .andExpect(jsonPath("$.roles", contains("ROLE_USER")));

        // Read endpoints succeed
        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employees", hasSize(6)));
        mockMvc.perform(get("/api/employees/101"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/employees/101/payslip"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/employees/101/payslip/download"))
                .andExpect(status().isOk());

        // Dry-run department summary succeeds
        mockMvc.perform(post("/api/payroll/department")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"department\": \"CSE\", \"saveFiles\": false, \"postLoans\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEmployeesProcessed").value(2));

        // Side-effecting department payroll flags are blocked
        mockMvc.perform(post("/api/payroll/department")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"department\": \"CSE\", \"saveFiles\": true, \"postLoans\": false}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mockMvc.perform(post("/api/payroll/department")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"department\": \"CSE\", \"saveFiles\": false, \"postLoans\": true}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        // Mutating endpoints return 403 Forbidden
        mockMvc.perform(post("/api/employees/load-samples").with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mockMvc.perform(post("/api/employees")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeId\": 999}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/employees/101")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/employees/101/leave")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"unpaidLeaveTaken\": 1}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/employees/101").with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/employees/101/payslip/save").with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/employees/101/loans")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/employees/101/loans/LN-101-A/post").with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/employees/101/loans/post-all").with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/employees/101/loans/LN-101-A")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"PAUSED\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/employees/101/loans/LN-101-A").with(csrf()))
                .andExpect(status().isForbidden());
    }
}
