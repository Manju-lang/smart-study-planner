package smartstudyplanner.util;

import java.util.Locale;
import java.util.UUID;

/**
 * Generates readable, practically unique identifiers for new entities.
 */
public final class IdGenerator {
    private IdGenerator() {
    }

    public static String nextId(String prefix) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
        return prefix + "-" + suffix;
    }
}
