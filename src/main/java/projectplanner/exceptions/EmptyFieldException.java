
package projectplanner.exceptions;

public class EmptyFieldException extends NullPointerException {
    public EmptyFieldException(String message) {
        super("field cannot be empty");
    }
}
