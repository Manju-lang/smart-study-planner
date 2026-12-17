package smartstudyplanner.util;

/**
 * Raised when user input or a domain rule fails validation.
 */
public class ValidationException extends Exception {
    public ValidationException(String message) {
        super(message);
    }
}
