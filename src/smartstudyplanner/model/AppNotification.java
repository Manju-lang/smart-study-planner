package smartstudyplanner.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * A single in-application notification shown in the bell popup and dashboard.
 */
public final class AppNotification {
    public enum Level {
        DANGER("Urgent", 0),
        WARNING("Reminder", 1),
        INFO("Info", 2),
        SUCCESS("Achievement", 3);

        private final String label;
        private final int sortOrder;

        Level(String label, int sortOrder) {
            this.label = label;
            this.sortOrder = sortOrder;
        }

        public String getLabel() {
            return label;
        }

        public int getSortOrder() {
            return sortOrder;
        }
    }

    private final Level level;
    private final String category;
    private final String title;
    private final String message;
    private final LocalDateTime createdAt;

    public AppNotification(Level level, String category, String title, String message, LocalDateTime createdAt) {
        this.level = Objects.requireNonNull(level, "level");
        this.category = category == null ? "" : category;
        this.title = Objects.requireNonNull(title, "title");
        this.message = message == null ? "" : message;
        this.createdAt = createdAt == null ? LocalDateTime.now() : createdAt;
    }

    public Level getLevel() {
        return level;
    }

    public String getCategory() {
        return category;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
