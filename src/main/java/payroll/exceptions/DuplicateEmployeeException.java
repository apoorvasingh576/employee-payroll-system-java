package payroll.exceptions;

/**
 * Thrown when attempting to add an employee whose ID already exists in the repository.
 */
public class DuplicateEmployeeException extends Exception {

    private static final long serialVersionUID = 1L;

    public DuplicateEmployeeException(String message) {
        super(message);
    }

    public DuplicateEmployeeException(String message, Throwable cause) {
        super(message, cause);
    }
}
