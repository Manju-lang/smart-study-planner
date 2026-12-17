package smartstudyplanner.model;

/**
 * Visual appearance preference persisted with the student profile.
 */
public enum ThemeMode {
    LIGHT,
    DARK;

    public static ThemeMode fromString(String value) {
        if (value == null) {
            return LIGHT;
        }
        String cleaned = value.trim();
        for (ThemeMode mode : values()) {
            if (mode.name().equalsIgnoreCase(cleaned)) {
                return mode;
            }
        }
        return LIGHT;
    }
}
