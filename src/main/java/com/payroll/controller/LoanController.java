package com.payroll.controller;

import com.payroll.exceptions.EmployeeNotFoundException;
import com.payroll.exceptions.InvalidEmployeeDataException;
import com.payroll.model.LoanRecord;
import com.payroll.service.PayrollService;
import com.payroll.util.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/employees/{id}/loans")
public class LoanController {

    private final PayrollService service;

    public LoanController(PayrollService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<PayrollService.AddLoanOutcome> addLoan(
            @PathVariable("id") String rawId,
            @RequestBody(required = false) Map<String, Object> body
    ) throws InvalidEmployeeDataException, EmployeeNotFoundException {
        int id = Validator.parseEmployeeId(rawId);
        Validator.LoanCreateInput input = Validator.validateLoanCreatePayload(body == null ? Map.of() : body);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addEmployeeLoan(id, input));
    }

    @PatchMapping("/{loanId}")
    public PayrollService.EmployeeWithSalary editLoan(
            @PathVariable("id") String rawId,
            @PathVariable("loanId") String loanId,
            @RequestBody(required = false) Map<String, Object> body
    ) throws InvalidEmployeeDataException, EmployeeNotFoundException {
        int id = Validator.parseEmployeeId(rawId);
        String cleanLoanId = loanId.trim();
        LoanRecord existing = service.findEmployeeLoan(id, cleanLoanId);
        LoanRecord updated = Validator.validateLoanUpdatePayload(body == null ? Map.of() : body, existing);
        return service.updateEmployeeLoan(id, updated);
    }

    @PostMapping("/{loanId}/post")
    public PayrollService.PostLoanOutcome postSingle(
            @PathVariable("id") String rawId,
            @PathVariable("loanId") String loanId
    ) throws InvalidEmployeeDataException, EmployeeNotFoundException {
        int id = Validator.parseEmployeeId(rawId);
        return service.postEmployeeLoanPayment(id, loanId.trim());
    }

    @PostMapping("/post-all")
    public PayrollService.PostAllLoansOutcome postAll(@PathVariable("id") String rawId)
            throws InvalidEmployeeDataException, EmployeeNotFoundException {
        int id = Validator.parseEmployeeId(rawId);
        return service.postAllEmployeeLoanPayments(id);
    }

    @DeleteMapping("/{loanId}")
    public PayrollService.EmployeeWithSalary deleteLoan(
            @PathVariable("id") String rawId,
            @PathVariable("loanId") String loanId
    ) throws InvalidEmployeeDataException, EmployeeNotFoundException {
        int id = Validator.parseEmployeeId(rawId);
        return service.deleteEmployeeLoan(id, loanId.trim());
    }
}
