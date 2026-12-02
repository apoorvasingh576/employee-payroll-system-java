package payroll.exceptions;

/**
 * Thrown when an employee record violates validation rules (e.g., invalid ID,
 * blank name, negative salary, invalid hours, or unknown enum value).
 */
public class InvalidEmployeeDataException extends Exception {

    private static final long serialVersionUID = 1L;

    public InvalidEmployeeDataException(String message) {
        super(message);
    }

    public InvalidEmployeeDataException(String message, Throwable cause) {
        super(message, cause);
    }
}
