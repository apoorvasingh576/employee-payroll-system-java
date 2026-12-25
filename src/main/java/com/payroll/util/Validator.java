package com.payroll.util;

import com.payroll.enums.Department;
import com.payroll.enums.Designation;
import com.payroll.enums.EmployeeType;
import com.payroll.enums.LoanStatus;
import com.payroll.exceptions.InvalidEmployeeDataException;
import com.payroll.model.Employee;
import com.payroll.model.FullTimeEmployee;
import com.payroll.model.Intern;
import com.payroll.model.LeaveDetails;
import com.payroll.model.LoanRecord;
import com.payroll.model.Manager;
import com.payroll.model.PartTimeEmployee;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public final class Validator {

    private static final LocalDate MIN_JOINING_DATE = LocalDate.of(1970, 1, 1);
    private static final Pattern INTEGER_PATTERN = Pattern.compile("^-?\\d+$");
    private static final Pattern NAME_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z .'-]*$");
    private static final Pattern ISO_DATE_PATTERN = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");

    private Validator() {
    }

    public record LoanCreateInput(
            String label,
            double principal,
            double annualInterestRate,
            double monthlyEmi,
            double remainingBalance,
            String startDate
    ) {
    }

    public static int parseEmployeeId(Object rawId) throws InvalidEmployeeDataException {
        String str = rawId == null ? "" : String.valueOf(rawId).trim();
        if (str.isEmpty()) {
            throw new InvalidEmployeeDataException("Employee ID cannot be blank.");
        }
        if (!INTEGER_PATTERN.matcher(str).matches()) {
            throw new InvalidEmployeeDataException(
                    "Invalid Employee ID '" + rawId + "'. Please enter a valid numeric ID."
            );
        }
        int parsed;
        try {
            parsed = Integer.parseInt(str);
        } catch (NumberFormatException ex) {
            throw new InvalidEmployeeDataException(
                    "Invalid Employee ID '" + rawId + "'. Number is out of range."
            );
        }
        validateEmployeeId(parsed);
        return parsed;
    }

    public static void validateEmployeeId(int employeeId) throws InvalidEmployeeDataException {
        if (employeeId <= 0) {
            throw new InvalidEmployeeDataException(
                    "Employee ID must be a positive integer (received: " + employeeId + ")."
            );
        }
    }

    public static String validateName(String name) throws InvalidEmployeeDataException {
        if (name == null || name.isBlank()) {
            throw new InvalidEmployeeDataException("Employee name cannot be blank.");
        }
        String cleaned = name.trim();
        if (cleaned.length() < 2 || cleaned.length() > 60) {
            throw new InvalidEmployeeDataException("Employee name must be between 2 and 60 characters.");
        }
        if (!NAME_PATTERN.matcher(cleaned).matches()) {
            throw new InvalidEmployeeDataException(
                    "Employee name must start with a letter and contain only letters, spaces, dots, apostrophes, or hyphens."
            );
        }
        return cleaned;
    }

    public static String validateOrganization(String organization) throws InvalidEmployeeDataException {
        if (organization == null || organization.isBlank()) {
            throw new InvalidEmployeeDataException("Organization name cannot be blank.");
        }
        String cleaned = organization.trim();
        if (cleaned.length() < 2 || cleaned.length() > 80) {
            throw new InvalidEmployeeDataException("Organization name must be between 2 and 80 characters.");
        }
        return cleaned;
    }

    public static double validateSalaryOrStipend(Object rawAmount, String fieldName)
            throws InvalidEmployeeDataException {
        double amount = parseNumber(rawAmount, fieldName);
        if (!Double.isFinite(amount) || amount <= 0.0) {
            throw new InvalidEmployeeDataException(
                    fieldName + " must be greater than zero (received: " + rawAmount + ")."
            );
        }
        return PayrollConfig.roundCurrency(amount);
    }

    public static double validateNonNegativeAmount(Object rawAmount, String fieldName)
            throws InvalidEmployeeDataException {
        double amount = parseNumber(rawAmount, fieldName);
        if (!Double.isFinite(amount) || amount < 0.0) {
            throw new InvalidEmployeeDataException(
                    fieldName + " cannot be negative (received: " + rawAmount + ")."
            );
        }
        return PayrollConfig.roundCurrency(amount);
    }

    public static double validateHourlyRate(Object rawRate) throws InvalidEmployeeDataException {
        return validateSalaryOrStipend(rawRate, "Hourly rate");
    }

    public static double validateHoursWorked(Object rawHours) throws InvalidEmployeeDataException {
        double hours = parseNumber(rawHours, "Hours worked");
        if (!Double.isFinite(hours) || hours <= 0.0 || hours > PayrollConfig.MAX_MONTHLY_HOURS) {
            throw new InvalidEmployeeDataException(
                    "Hours worked must be between 1 and " + PayrollConfig.MAX_MONTHLY_HOURS + " (received: " + rawHours + ")."
            );
        }
        return PayrollConfig.roundCurrency(hours);
    }

    public static Department validateDepartment(String rawDepartment) throws InvalidEmployeeDataException {
        String validList = Arrays.toString(Department.values());
        if (rawDepartment == null || rawDepartment.isBlank()) {
            throw new InvalidEmployeeDataException("Department cannot be blank. Valid options: " + validList);
        }
        try {
            return Department.valueOf(rawDepartment.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new InvalidEmployeeDataException(
                    "Invalid department '" + rawDepartment + "'. Valid options: " + validList
            );
        }
    }

    public static Designation validateDesignation(String rawDesignation) throws InvalidEmployeeDataException {
        String validList = Arrays.toString(Designation.values());
        if (rawDesignation == null || rawDesignation.isBlank()) {
            throw new InvalidEmployeeDataException("Designation cannot be blank. Valid options: " + validList);
        }
        String normalized = rawDesignation.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", "_");
        try {
            return Designation.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new InvalidEmployeeDataException(
                    "Invalid designation '" + rawDesignation + "'. Valid options: " + validList
            );
        }
    }

    public static EmployeeType validateEmployeeType(String rawType) throws InvalidEmployeeDataException {
        String validList = Arrays.toString(EmployeeType.values());
        if (rawType == null || rawType.isBlank()) {
            throw new InvalidEmployeeDataException("Employee type cannot be blank. Valid options: " + validList);
        }
        String normalized = rawType.trim().toUpperCase(Locale.ROOT).replaceAll("[-\\s]+", "_");
        try {
            return EmployeeType.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new InvalidEmployeeDataException(
                    "Invalid employee category '" + rawType + "'. Valid options: " + validList
            );
        }
    }

    public static String validateJoiningDate(String rawDate) throws InvalidEmployeeDataException {
        if (rawDate == null || rawDate.isBlank()) {
            throw new InvalidEmployeeDataException("Joining date cannot be blank.");
        }
        String cleaned = rawDate.trim();
        if (!ISO_DATE_PATTERN.matcher(cleaned).matches()) {
            throw new InvalidEmployeeDataException(
                    "Invalid date format '" + rawDate + "'. Expected YYYY-MM-DD (e.g., 2025-07-15)."
            );
        }
        LocalDate parsed;
        try {
            parsed = LocalDate.parse(cleaned);
        } catch (DateTimeParseException ex) {
            throw new InvalidEmployeeDataException(
                    "Invalid date '" + rawDate + "'. Expected a valid calendar date in YYYY-MM-DD format."
            );
        }
        if (parsed.isBefore(MIN_JOINING_DATE)) {
            throw new InvalidEmployeeDataException("Joining date cannot be earlier than " + MIN_JOINING_DATE + ".");
        }
        if (parsed.isAfter(LocalDate.now())) {
            throw new InvalidEmployeeDataException("Joining date cannot be in the future (" + cleaned + ").");
        }
        return cleaned;
    }

    public static double validateLeaveDays(Object value, String fieldName) throws InvalidEmployeeDataException {
        if (value == null || String.valueOf(value).isBlank()) {
            throw new InvalidEmployeeDataException(
                    fieldName + " must be between 0 and " + PayrollConfig.MAX_LEAVE_DAYS_PER_MONTH + " days."
            );
        }
        double num = parseNumber(value, fieldName);
        if (!Double.isFinite(num) || num < 0.0 || num > PayrollConfig.MAX_LEAVE_DAYS_PER_MONTH) {
            throw new InvalidEmployeeDataException(
                    fieldName + " must be between 0 and " + PayrollConfig.MAX_LEAVE_DAYS_PER_MONTH + " days."
            );
        }
        long doubled = Math.round(num * 2.0);
        if (Math.abs(num * 2.0 - doubled) > 1e-6) {
            throw new InvalidEmployeeDataException(
                    fieldName + " must be in whole or half days (e.g., 0, 0.5, 1, 2)."
            );
        }
        return PayrollConfig.roundCurrency(doubled / 2.0);
    }

    @SuppressWarnings("unchecked")
    public static LeaveDetails validateLeaveDetails(Object rawLeave, EmployeeType employeeType, LeaveDetails fallback)
            throws InvalidEmployeeDataException {
        LeaveDetails base = fallback != null ? fallback : LeaveDetails.defaultsFor(employeeType);
        if (!(rawLeave instanceof Map<?, ?> rawMap)) {
            return base.copy();
        }
        Map<String, Object> map = (Map<String, Object>) rawMap;

        double paidAllowance = map.containsKey("paidLeaveAllowance")
                ? validateLeaveDays(map.get("paidLeaveAllowance"), "Paid leave allowance")
                : base.paidLeaveAllowance();
        double sickAllowance = map.containsKey("sickLeaveAllowance")
                ? validateLeaveDays(map.get("sickLeaveAllowance"), "Sick leave allowance")
                : base.sickLeaveAllowance();
        double paidTaken = map.containsKey("paidLeaveTaken")
                ? validateLeaveDays(map.get("paidLeaveTaken"), "Paid leave taken")
                : base.paidLeaveTaken();
        double sickTaken = map.containsKey("sickLeaveTaken")
                ? validateLeaveDays(map.get("sickLeaveTaken"), "Sick leave taken")
                : base.sickLeaveTaken();
        double unpaidTaken = map.containsKey("unpaidLeaveTaken")
                ? validateLeaveDays(map.get("unpaidLeaveTaken"), "Unpaid leave taken")
                : base.unpaidLeaveTaken();

        double totalTaken = PayrollConfig.roundCurrency(paidTaken + sickTaken + unpaidTaken);
        if (totalTaken > PayrollConfig.MAX_LEAVE_DAYS_PER_MONTH) {
            throw new InvalidEmployeeDataException(
                    "Total leave taken (" + totalTaken + " days) cannot exceed "
                            + PayrollConfig.MAX_LEAVE_DAYS_PER_MONTH + " days in a month."
            );
        }

        return new LeaveDetails(paidAllowance, sickAllowance, paidTaken, sickTaken, unpaidTaken);
    }

    public static String validateLoanLabel(Object rawLabel) throws InvalidEmployeeDataException {
        if (rawLabel == null || String.valueOf(rawLabel).isBlank()) {
            throw new InvalidEmployeeDataException("Loan name / purpose cannot be blank.");
        }
        String cleaned = String.valueOf(rawLabel).trim();
        if (cleaned.length() < 2 || cleaned.length() > 60) {
            throw new InvalidEmployeeDataException("Loan name / purpose must be between 2 and 60 characters.");
        }
        return cleaned;
    }

    public static double validateLoanInterestRate(Object rawRate) throws InvalidEmployeeDataException {
        if (rawRate == null || String.valueOf(rawRate).isBlank()) {
            return 0.0;
        }
        double num = parseNumber(rawRate, "Annual interest rate");
        if (!Double.isFinite(num) || num < 0.0 || num > PayrollConfig.MAX_LOAN_INTEREST_RATE) {
            throw new InvalidEmployeeDataException(
                    "Annual interest rate must be between 0% and " + PayrollConfig.MAX_LOAN_INTEREST_RATE + "%."
            );
        }
        return PayrollConfig.roundCurrency(num);
    }

    public static String validateLoanDate(Object rawDate) throws InvalidEmployeeDataException {
        if (rawDate == null || String.valueOf(rawDate).isBlank()) {
            return LocalDate.now().toString();
        }
        String cleaned = String.valueOf(rawDate).trim();
        if (!ISO_DATE_PATTERN.matcher(cleaned).matches()) {
            throw new InvalidEmployeeDataException(
                    "Invalid loan start date '" + cleaned + "'. Expected YYYY-MM-DD."
            );
        }
        try {
            LocalDate.parse(cleaned);
        } catch (DateTimeParseException ex) {
            throw new InvalidEmployeeDataException(
                    "Invalid loan start date '" + cleaned + "'. Expected a valid calendar date."
            );
        }
        return cleaned;
    }

    public static LoanStatus validateLoanStatus(Object rawStatus, double remainingBalance)
            throws InvalidEmployeeDataException {
        if (remainingBalance <= 0.0) {
            return LoanStatus.PAID_OFF;
        }
        if (rawStatus == null || String.valueOf(rawStatus).isBlank()) {
            return LoanStatus.ACTIVE;
        }
        String upper = String.valueOf(rawStatus).trim().toUpperCase(Locale.ROOT);
        if ("ACTIVE".equals(upper)) {
            return LoanStatus.ACTIVE;
        }
        if ("PAUSED".equals(upper)) {
            return LoanStatus.PAUSED;
        }
        throw new InvalidEmployeeDataException(
                "Invalid loan status '" + rawStatus + "'. Valid options: [ACTIVE, PAUSED]."
        );
    }

    public static LoanCreateInput validateLoanCreatePayload(Map<String, Object> payload)
            throws InvalidEmployeeDataException {
        String label = validateLoanLabel(payload.get("label"));
        double principal = validateSalaryOrStipend(payload.get("principal"), "Loan principal amount");
        double annualInterestRate = validateLoanInterestRate(payload.get("annualInterestRate"));
        double monthlyEmi = validateSalaryOrStipend(payload.get("monthlyEmi"), "Monthly EMI amount");

        Object rawRemaining = payload.get("remainingBalance");
        double remainingBalance = (rawRemaining != null && !String.valueOf(rawRemaining).isBlank())
                ? validateNonNegativeAmount(rawRemaining, "Remaining balance")
                : principal;

        if (remainingBalance > principal) {
            throw new InvalidEmployeeDataException(
                    "Remaining balance cannot exceed the original loan principal amount."
            );
        }

        String startDate = validateLoanDate(payload.get("startDate"));
        return new LoanCreateInput(label, principal, annualInterestRate, monthlyEmi, remainingBalance, startDate);
    }

    public static LoanRecord validateLoanUpdatePayload(Map<String, Object> payload, LoanRecord existing)
            throws InvalidEmployeeDataException {
        String label = payload.containsKey("label")
                ? validateLoanLabel(payload.get("label"))
                : existing.label();
        double principal = payload.containsKey("principal")
                ? validateSalaryOrStipend(payload.get("principal"), "Loan principal amount")
                : existing.principal();
        double annualInterestRate = payload.containsKey("annualInterestRate")
                ? validateLoanInterestRate(payload.get("annualInterestRate"))
                : existing.annualInterestRate();
        double monthlyEmi = payload.containsKey("monthlyEmi")
                ? validateSalaryOrStipend(payload.get("monthlyEmi"), "Monthly EMI amount")
                : existing.monthlyEmi();
        double remainingBalance = payload.containsKey("remainingBalance")
                ? validateNonNegativeAmount(payload.get("remainingBalance"), "Remaining balance")
                : existing.remainingBalance();

        if (remainingBalance > principal) {
            throw new InvalidEmployeeDataException(
                    "Remaining balance cannot exceed the original loan principal amount."
            );
        }

        String startDate = payload.containsKey("startDate")
                ? validateLoanDate(payload.get("startDate"))
                : existing.startDate();
        Object statusInput = payload.containsKey("status") ? payload.get("status") : existing.status().name();
        LoanStatus status = validateLoanStatus(statusInput, remainingBalance);

        return new LoanRecord(
                existing.id(),
                label,
                principal,
                annualInterestRate,
                monthlyEmi,
                remainingBalance,
                startDate,
                status,
                existing.paymentsCount(),
                existing.lastPaymentDate()
        );
    }

    public static Employee validateEmployeePayload(
            Map<String, Object> payload,
            LeaveDetails existingLeave,
            List<LoanRecord> existingLoans
    ) throws InvalidEmployeeDataException {
        String organization = validateOrganization(asString(payload.get("organization")));
        int employeeId = parseEmployeeId(payload.get("employeeId"));
        String name = validateName(asString(payload.get("name")));
        Department department = validateDepartment(asString(payload.get("department")));
        Designation designation = validateDesignation(asString(payload.get("designation")));
        String joiningDate = validateJoiningDate(asString(payload.get("joiningDate")));
        EmployeeType employeeType = validateEmployeeType(asString(payload.get("employeeType")));
        LeaveDetails leave = validateLeaveDetails(payload.get("leave"), employeeType, existingLeave);
        List<LoanRecord> loans = existingLoans == null
                ? List.of()
                : existingLoans.stream().map(LoanRecord::copy).toList();

        return switch (employeeType) {
            case FULL_TIME -> {
                double basicSalary = validateSalaryOrStipend(payload.get("basicSalary"), "Basic salary");
                yield new FullTimeEmployee(
                        employeeId, organization, name, department, designation, joiningDate,
                        basicSalary, leave, loans
                );
            }
            case MANAGER -> {
                double basicSalary = validateSalaryOrStipend(payload.get("basicSalary"), "Basic salary");
                Object rawAllowance = payload.get("managementAllowance");
                double managementAllowance = rawAllowance == null
                        ? 0.0
                        : validateNonNegativeAmount(rawAllowance, "Management allowance");
                Object rawBonus = payload.get("performanceBonus");
                double performanceBonus = rawBonus == null
                        ? 0.0
                        : validateNonNegativeAmount(rawBonus, "Performance bonus");
                yield new Manager(
                        employeeId, organization, name, department, designation, joiningDate,
                        basicSalary, managementAllowance, performanceBonus, leave, loans
                );
            }
            case PART_TIME -> {
                double hourlyRate = validateHourlyRate(payload.get("hourlyRate"));
                double hoursWorked = validateHoursWorked(payload.get("hoursWorked"));
                yield new PartTimeEmployee(
                        employeeId, organization, name, department, designation, joiningDate,
                        hourlyRate, hoursWorked, leave, loans
                );
            }
            case INTERN -> {
                double monthlyStipend = validateSalaryOrStipend(payload.get("monthlyStipend"), "Monthly stipend");
                yield new Intern(
                        employeeId, organization, name, department, designation, joiningDate,
                        monthlyStipend, leave, loans
                );
            }
        };
    }

    private static String asString(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static double parseNumber(Object value, String fieldName) throws InvalidEmployeeDataException {
        if (value == null) {
            throw new InvalidEmployeeDataException(fieldName + " must be a valid number.");
        }
        if (value instanceof Number num) {
            return num.doubleValue();
        }
        String str = String.valueOf(value).trim();
        if (str.isEmpty()) {
            throw new InvalidEmployeeDataException(fieldName + " must be a valid number.");
        }
        try {
            return Double.parseDouble(str);
        } catch (NumberFormatException ex) {
            throw new InvalidEmployeeDataException(fieldName + " must be a valid number (received: " + value + ").");
        }
    }
}
