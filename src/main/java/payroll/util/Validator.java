package payroll.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import payroll.enums.Department;
import payroll.enums.Designation;
import payroll.enums.EmployeeType;
import payroll.exceptions.InvalidEmployeeDataException;

/**
 * Provides static input validation and safe parsing helpers for employee data.
 * Throws {@link InvalidEmployeeDataException} with clear messages on invalid input.
 */
public final class Validator {

    private static final LocalDate MIN_JOINING_DATE = LocalDate.of(1970, 1, 1);

    private Validator() {
        // Utility class; prevent instantiation
    }

    /**
     * Parses a raw string into a valid positive employee ID using {@link Integer#valueOf(String)}.
     *
     * @param rawId user-entered ID string
     * @return parsed positive integer ID
     * @throws InvalidEmployeeDataException if the input is non-numeric or not positive
     */
    public static int parseEmployeeId(String rawId) throws InvalidEmployeeDataException {
        if (rawId == null || rawId.trim().isEmpty()) {
            throw new InvalidEmployeeDataException("Employee ID cannot be blank.");
        }
        try {
            Integer parsed = Integer.valueOf(rawId.trim());
            validateEmployeeId(parsed.intValue());
            return parsed.intValue();
        } catch (NumberFormatException ex) {
            throw new InvalidEmployeeDataException(
                    "Invalid Employee ID '" + rawId + "'. Please enter a valid numeric ID.", ex);
        }
    }

    /**
     * Validates that an integer employee ID is strictly positive.
     */
    public static void validateEmployeeId(int employeeId) throws InvalidEmployeeDataException {
        if (employeeId <= 0) {
            throw new InvalidEmployeeDataException(
                    "Employee ID must be a positive integer (received: " + employeeId + ").");
        }
    }

    /**
     * Validates an employee name (non-blank, 2 to 60 characters, valid name characters).
     */
    public static String validateName(String name) throws InvalidEmployeeDataException {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidEmployeeDataException("Employee name cannot be blank.");
        }
        String cleaned = name.trim();
        if (cleaned.length() < 2 || cleaned.length() > 60) {
            throw new InvalidEmployeeDataException(
                    "Employee name must be between 2 and 60 characters.");
        }
        if (!cleaned.matches("[A-Za-z][A-Za-z .'-]*")) {
            throw new InvalidEmployeeDataException(
                    "Employee name must start with a letter and contain only letters, spaces, dots, apostrophes, or hyphens.");
        }
        return cleaned;
    }

    /**
     * Validates a strictly positive salary or stipend amount.
     */
    public static double validateSalaryOrStipend(double amount, String fieldName)
            throws InvalidEmployeeDataException {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new InvalidEmployeeDataException(
                    fieldName + " must be greater than zero (received: " + amount + ").");
        }
        return PayrollConfig.round(amount);
    }

    /**
     * Validates a non-negative monetary amount (e.g., management allowance or bonus).
     */
    public static double validateNonNegativeAmount(double amount, String fieldName)
            throws InvalidEmployeeDataException {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount < 0) {
            throw new InvalidEmployeeDataException(
                    fieldName + " cannot be negative (received: " + amount + ").");
        }
        return PayrollConfig.round(amount);
    }

    /**
     * Validates part-time hourly rate (> 0).
     */
    public static double validateHourlyRate(double hourlyRate) throws InvalidEmployeeDataException {
        return validateSalaryOrStipend(hourlyRate, "Hourly rate");
    }

    /**
     * Validates part-time hours worked (> 0 and <= maximum monthly hours).
     */
    public static double validateHoursWorked(double hoursWorked)
            throws InvalidEmployeeDataException {
        if (Double.isNaN(hoursWorked)
                || Double.isInfinite(hoursWorked)
                || hoursWorked <= 0
                || hoursWorked > PayrollConfig.MAX_MONTHLY_HOURS) {
            throw new InvalidEmployeeDataException(
                    "Hours worked must be between 1 and "
                            + (int) PayrollConfig.MAX_MONTHLY_HOURS
                            + " (received: "
                            + hoursWorked
                            + ").");
        }
        return PayrollConfig.round(hoursWorked);
    }

    /**
     * Parses and validates a {@link Department} enum constant using {@link Department#valueOf(String)}.
     */
    public static Department validateDepartment(String rawDepartment)
            throws InvalidEmployeeDataException {
        if (rawDepartment == null || rawDepartment.trim().isEmpty()) {
            throw new InvalidEmployeeDataException(
                    "Department cannot be blank. Valid options: "
                            + Arrays.toString(Department.values()));
        }
        try {
            return Department.valueOf(rawDepartment.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new InvalidEmployeeDataException(
                    "Invalid department '"
                            + rawDepartment
                            + "'. Valid options: "
                            + Arrays.toString(Department.values()),
                    ex);
        }
    }

    /**
     * Parses and validates a {@link Designation} enum constant using {@link Designation#valueOf(String)}.
     */
    public static Designation validateDesignation(String rawDesignation)
            throws InvalidEmployeeDataException {
        if (rawDesignation == null || rawDesignation.trim().isEmpty()) {
            throw new InvalidEmployeeDataException(
                    "Designation cannot be blank. Valid options: "
                            + Arrays.toString(Designation.values()));
        }
        String normalized = rawDesignation.trim().toUpperCase().replace(' ', '_');
        try {
            return Designation.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new InvalidEmployeeDataException(
                    "Invalid designation '"
                            + rawDesignation
                            + "'. Valid options: "
                            + Arrays.toString(Designation.values()),
                    ex);
        }
    }

    /**
     * Parses and validates an {@link EmployeeType} enum constant using {@link EmployeeType#valueOf(String)}.
     */
    public static EmployeeType validateEmployeeType(String rawType)
            throws InvalidEmployeeDataException {
        if (rawType == null || rawType.trim().isEmpty()) {
            throw new InvalidEmployeeDataException(
                    "Employee type cannot be blank. Valid options: "
                            + Arrays.toString(EmployeeType.values()));
        }
        String normalized = rawType.trim().toUpperCase().replace('-', '_').replace(' ', '_');
        try {
            return EmployeeType.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new InvalidEmployeeDataException(
                    "Invalid employee category '"
                            + rawType
                            + "'. Valid options: "
                            + Arrays.toString(EmployeeType.values()),
                    ex);
        }
    }

    /**
     * Parses and validates a joining date in ISO format (YYYY-MM-DD).
     */
    public static LocalDate validateJoiningDate(String rawDate)
            throws InvalidEmployeeDataException {
        if (rawDate == null || rawDate.trim().isEmpty()) {
            throw new InvalidEmployeeDataException("Joining date cannot be blank.");
        }
        try {
            LocalDate date = LocalDate.parse(rawDate.trim(), DateTimeFormatter.ISO_LOCAL_DATE);
            if (date.isBefore(MIN_JOINING_DATE)) {
                throw new InvalidEmployeeDataException(
                        "Joining date cannot be earlier than " + MIN_JOINING_DATE + ".");
            }
            if (date.isAfter(LocalDate.now())) {
                throw new InvalidEmployeeDataException(
                        "Joining date cannot be in the future (" + date + ").");
            }
            return date;
        } catch (DateTimeParseException ex) {
            throw new InvalidEmployeeDataException(
                    "Invalid date format '" + rawDate + "'. Expected YYYY-MM-DD (e.g., 2025-07-15).",
                    ex);
        }
    }
}
