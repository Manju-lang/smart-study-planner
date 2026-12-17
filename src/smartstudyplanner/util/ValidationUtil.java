package smartstudyplanner.util;

import java.util.regex.Pattern;

/**
 * Central input validation helpers used by models, dialogs and services.
 */
public final class ValidationUtil {
    private ValidationUtil() {
    }

    public static String requireText(String value, String fieldName, int minLength, int maxLength)
            throws ValidationException {
        String cleaned = value == null ? "" : value.trim();
        if (cleaned.isEmpty()) {
            throw new ValidationException(fieldName + " is required.");
        }
        if (cleaned.length() < minLength) {
            throw new ValidationException(fieldName + " must be at least " + minLength + " characters long.");
        }
        if (cleaned.length() > maxLength) {
            throw new ValidationException(fieldName + " must not exceed " + maxLength + " characters.");
        }
        return cleaned;
    }

    public static String optionalText(String value, String fieldName, int maxLength) throws ValidationException {
        String cleaned = value == null ? "" : value.trim();
        if (cleaned.length() > maxLength) {
            throw new ValidationException(fieldName + " must not exceed " + maxLength + " characters.");
        }
        return cleaned;
    }

    public static double requireRange(double value, String fieldName, double min, double max)
            throws ValidationException {
        if (Double.isNaN(value) || Double.isInfinite(value) || value < min || value > max) {
            throw new ValidationException(fieldName + " must be between " + formatNumber(min) + " and "
                    + formatNumber(max) + ".");
        }
        return value;
    }

    public static int requireRange(int value, String fieldName, int min, int max) throws ValidationException {
        if (value < min || value > max) {
            throw new ValidationException(fieldName + " must be between " + min + " and " + max + ".");
        }
        return value;
    }

    public static String requirePattern(String value, String pattern, String message) throws ValidationException {
        if (value == null || !Pattern.matches(pattern, value)) {
            throw new ValidationException(message);
        }
        return value;
    }

    public static <T> T requireNotNull(T value, String fieldName) throws ValidationException {
        if (value == null) {
            throw new ValidationException(fieldName + " is required.");
        }
        return value;
    }

    private static String formatNumber(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }
}
