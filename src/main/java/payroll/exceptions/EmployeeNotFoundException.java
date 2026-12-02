package payroll.exceptions;

/**
 * Thrown when an operation attempts to access, update, or delete
 * an employee ID that does not exist in the repository.
 */
public class EmployeeNotFoundException extends Exception {

    private static final long serialVersionUID = 1L;

    public EmployeeNotFoundException(String message) {
        super(message);
    }

    public EmployeeNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
