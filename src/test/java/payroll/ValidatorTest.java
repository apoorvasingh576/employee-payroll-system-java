package payroll;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import payroll.enums.Department;
import payroll.enums.Designation;
import payroll.enums.EmployeeType;
import payroll.exceptions.InvalidEmployeeDataException;
import payroll.util.Validator;

class ValidatorTest {

    @Test
    void parseEmployeeIdAcceptsPositiveIntegerAndRejectsNonNumeric() throws Exception {
        assertEquals(101, Validator.parseEmployeeId("101"));

        InvalidEmployeeDataException ex = assertThrows(
                InvalidEmployeeDataException.class,
                () -> Validator.parseEmployeeId("abc"));
        assertInstanceOf(NumberFormatException.class, ex.getCause());

        assertThrows(InvalidEmployeeDataException.class, () -> Validator.parseEmployeeId("0"));
        assertThrows(InvalidEmployeeDataException.class, () -> Validator.parseEmployeeId("-12"));
    }

    @Test
    void validateSalaryRejectsNegativeAndZeroValues() throws Exception {
        assertEquals(40000.00, Validator.validateSalaryOrStipend(40000.0, "Basic salary"), 0.01);
        assertThrows(
                InvalidEmployeeDataException.class,
                () -> Validator.validateSalaryOrStipend(-500.0, "Basic salary"));
        assertThrows(
                InvalidEmployeeDataException.class,
                () -> Validator.validateSalaryOrStipend(0.0, "Basic salary"));
        assertEquals(0.00, Validator.validateNonNegativeAmount(0.0, "Bonus"), 0.01);
        assertThrows(
                InvalidEmployeeDataException.class,
                () -> Validator.validateNonNegativeAmount(-1.0, "Bonus"));
    }

    @Test
    void validateDepartmentHandlesValidAndInvalidEnumValues() throws Exception {
        assertEquals(Department.CSE, Validator.validateDepartment("cse"));
        assertEquals(Department.ADMIN, Validator.validateDepartment("ADMIN"));

        InvalidEmployeeDataException ex = assertThrows(
                InvalidEmployeeDataException.class,
                () -> Validator.validateDepartment("CIVIL"));
        assertInstanceOf(IllegalArgumentException.class, ex.getCause());
    }

    @Test
    void validateDesignationAndEmployeeTypeWorkCaseInsensitively() throws Exception {
        assertEquals(Designation.SOFTWARE_ENGINEER, Validator.validateDesignation("software engineer"));
        assertEquals(EmployeeType.PART_TIME, Validator.validateEmployeeType("part-time"));
        assertThrows(InvalidEmployeeDataException.class, () -> Validator.validateDesignation("DIRECTOR"));
        assertThrows(InvalidEmployeeDataException.class, () -> Validator.validateEmployeeType("CONTRACTOR"));
    }

    @Test
    void validateNameAndHoursAndJoiningDateEnforceRules() throws Exception {
        assertEquals("Aarav Sharma", Validator.validateName("  Aarav Sharma  "));
        assertThrows(InvalidEmployeeDataException.class, () -> Validator.validateName(""));
        assertThrows(InvalidEmployeeDataException.class, () -> Validator.validateName("123Rahul"));

        assertEquals(80.0, Validator.validateHoursWorked(80), 0.01);
        assertThrows(InvalidEmployeeDataException.class, () -> Validator.validateHoursWorked(0));
        assertThrows(InvalidEmployeeDataException.class, () -> Validator.validateHoursWorked(800));

        assertEquals(LocalDate.of(2024, 6, 15), Validator.validateJoiningDate("2024-06-15"));
        assertThrows(InvalidEmployeeDataException.class, () -> Validator.validateJoiningDate("15-06-2024"));
        assertThrows(
                InvalidEmployeeDataException.class,
                () -> Validator.validateJoiningDate(LocalDate.now().plusDays(10).toString()));
    }
}
