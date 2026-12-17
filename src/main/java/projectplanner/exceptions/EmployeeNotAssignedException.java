package projectplanner.exceptions;

public class EmployeeNotAssignedException extends RuntimeException {
    public EmployeeNotAssignedException(String message) {
        super(message);
    }
}
