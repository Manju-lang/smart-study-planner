package smartstudyplanner.model;

/**
 * Importance level shared by subjects and study tasks.
 */
public enum Priority {
    HIGH("High", 3),
    MEDIUM("Medium", 2),
    LOW("Low", 1);

    private final String label;
    private final int weight;

    Priority(String label, int weight) {
        this.label = label;
        this.weight = weight;
    }

    public String getLabel() {
        return label;
    }

    public int getWeight() {
        return weight;
    }

    public static Priority fromString(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Priority is required.");
        }
        String cleaned = value.trim();
        for (Priority priority : values()) {
            if (priority.label.equalsIgnoreCase(cleaned) || priority.name().equalsIgnoreCase(cleaned)) {
                return priority;
            }
        }
        throw new IllegalArgumentException("Unknown priority: " + value);
    }

    @Override
    public String toString() {
        return label;
    }
}
