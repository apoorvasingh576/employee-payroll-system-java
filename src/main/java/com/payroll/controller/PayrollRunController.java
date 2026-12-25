package com.payroll.controller;

import com.payroll.enums.Department;
import com.payroll.exceptions.EmployeeNotFoundException;
import com.payroll.exceptions.InvalidEmployeeDataException;
import com.payroll.service.PayrollService;
import com.payroll.service.PayslipGenerator;
import com.payroll.util.Validator;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class PayrollRunController {

    private final PayrollService service;

    public PayrollRunController(PayrollService service) {
        this.service = service;
    }

    @GetMapping("/employees/{id}/payslip")
    public PayrollService.PayslipResult getPayslip(@PathVariable("id") String rawId)
            throws InvalidEmployeeDataException, EmployeeNotFoundException {
        int id = Validator.parseEmployeeId(rawId);
        return service.generateIndividualPayslip(id);
    }

    @PostMapping("/employees/{id}/payslip/save")
    public Map<String, String> savePayslip(@PathVariable("id") String rawId)
            throws InvalidEmployeeDataException, EmployeeNotFoundException, IOException {
        int id = Validator.parseEmployeeId(rawId);
        PayrollService.PayslipResult slip = service.generateIndividualPayslip(id);
        String savedPath = PayslipGenerator.saveToDisk(service.getPayslipsDir(), slip.fileName(), slip.text());
        return Map.of(
                "fileName", slip.fileName(),
                "savedPath", savedPath,
                "text", slip.text()
        );
    }

    @GetMapping("/employees/{id}/payslip/download")
    public ResponseEntity<byte[]> downloadPayslip(@PathVariable("id") String rawId)
            throws InvalidEmployeeDataException, EmployeeNotFoundException {
        int id = Validator.parseEmployeeId(rawId);
        PayrollService.PayslipResult slip = service.generateIndividualPayslip(id);
        byte[] bytes = slip.text().getBytes(StandardCharsets.UTF_8);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "plain", StandardCharsets.UTF_8));
        headers.setContentDisposition(ContentDisposition.attachment().filename(slip.fileName()).build());
        return ResponseEntity.ok().headers(headers).body(bytes);
    }

    @PostMapping("/payroll/department")
    public PayrollService.DepartmentPayrollSummary runDepartmentPayroll(
            @RequestBody(required = false) Map<String, Object> body,
            Authentication authentication
    ) throws InvalidEmployeeDataException {
        Map<String, Object> payload = body == null ? Map.of() : body;
        boolean saveFiles = Boolean.TRUE.equals(payload.get("saveFiles"));
        boolean postLoans = Boolean.TRUE.equals(payload.get("postLoans"));

        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (!isAdmin && (saveFiles || postLoans)) {
            throw new AccessDeniedException(
                    "Read-only access: admin role required to save payslip files or post loan EMIs."
            );
        }

        Department dept = null;
        Object rawDept = payload.get("department");
        if (rawDept != null) {
            String text = String.valueOf(rawDept).trim();
            if (!text.isEmpty() && !"ALL".equalsIgnoreCase(text)) {
                dept = Validator.validateDepartment(text);
            }
        }
        return service.processDepartmentPayroll(dept, saveFiles, postLoans);
    }
}
