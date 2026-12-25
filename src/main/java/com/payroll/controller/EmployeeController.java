package com.payroll.controller;

import com.payroll.exceptions.DuplicateEmployeeException;
import com.payroll.exceptions.EmployeeNotFoundException;
import com.payroll.exceptions.InvalidEmployeeDataException;
import com.payroll.model.Employee;
import com.payroll.model.LeaveDetails;
import com.payroll.service.PayrollService;
import com.payroll.util.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final PayrollService service;

    public EmployeeController(PayrollService service) {
        this.service = service;
    }

    @GetMapping
    public Map<String, Object> listAll() {
        List<PayrollService.EmployeeWithSalary> rows = service.getAllEmployees();
        Map<String, Object> out = new HashMap<>();
        out.put("employees", rows);
        out.put("totalCount", rows.size());
        out.put("totalGrossPayroll", service.calculateTotalGrossPayroll());
        out.put("totalNetPayroll", service.calculateTotalNetPayroll());
        return out;
    }

    @GetMapping("/{id}")
    public PayrollService.EmployeeWithSalary findOne(@PathVariable("id") String rawId)
            throws InvalidEmployeeDataException, EmployeeNotFoundException {
        int id = Validator.parseEmployeeId(rawId);
        return service.searchEmployeeById(id);
    }

    @PostMapping
    public ResponseEntity<PayrollService.EmployeeWithSalary> create(@RequestBody(required = false) Map<String, Object> body)
            throws InvalidEmployeeDataException, DuplicateEmployeeException {
        Map<String, Object> input = body == null ? Map.of() : body;
        Employee employee = Validator.validateEmployeePayload(input, null, List.of());
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addEmployee(employee));
    }

    @PutMapping("/{id}")
    public PayrollService.EmployeeWithSalary update(
            @PathVariable("id") String rawId,
            @RequestBody(required = false) Map<String, Object> body
    ) throws InvalidEmployeeDataException, EmployeeNotFoundException {
        int id = Validator.parseEmployeeId(rawId);
        PayrollService.EmployeeWithSalary existing = service.searchEmployeeById(id);
        Map<String, Object> merged = new HashMap<>();
        if (body != null) {
            merged.putAll(body);
        }
        merged.put("employeeId", id);
        merged.put("employeeType", existing.employee().getEmployeeType().name());

        Employee updated = Validator.validateEmployeePayload(
                merged,
                existing.employee().getLeave(),
                existing.employee().getLoans()
        );
        return service.updateEmployee(updated);
    }

    @PatchMapping("/{id}/leave")
    public PayrollService.EmployeeWithSalary updateLeave(
            @PathVariable("id") String rawId,
            @RequestBody(required = false) Map<String, Object> body
    ) throws InvalidEmployeeDataException, EmployeeNotFoundException {
        int id = Validator.parseEmployeeId(rawId);
        PayrollService.EmployeeWithSalary existing = service.searchEmployeeById(id);
        LeaveDetails nextLeave = Validator.validateLeaveDetails(
                body == null ? Map.of() : body,
                existing.employee().getEmployeeType(),
                existing.employee().getLeave()
        );
        return service.updateEmployeeLeave(id, nextLeave);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> remove(@PathVariable("id") String rawId)
            throws InvalidEmployeeDataException, EmployeeNotFoundException {
        int id = Validator.parseEmployeeId(rawId);
        Employee deleted = service.deleteEmployee(id);
        return Map.of("deleted", deleted);
    }

    @PostMapping("/load-samples")
    public Map<String, Object> loadSamples() {
        int added = service.loadSampleEmployees();
        List<PayrollService.EmployeeWithSalary> rows = service.getAllEmployees();
        Map<String, Object> out = new HashMap<>();
        out.put("added", added);
        out.put("totalCount", rows.size());
        out.put("employees", rows);
        out.put("totalGrossPayroll", service.calculateTotalGrossPayroll());
        out.put("totalNetPayroll", service.calculateTotalNetPayroll());
        return out;
    }
}
