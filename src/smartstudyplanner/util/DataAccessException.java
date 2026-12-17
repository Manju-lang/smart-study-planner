package smartstudyplanner.util;

/**
 * Raised when application data cannot be read from or written to disk.
 */
public class DataAccessException extends Exception {
    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
