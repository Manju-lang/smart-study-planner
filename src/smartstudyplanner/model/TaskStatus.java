package smartstudyplanner.model;

/**
 * Lifecycle states of a study task or assignment.
 */
public enum TaskStatus {
    PENDING("Pending"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed");

    private final String label;

    TaskStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isOpen() {
        return this != COMPLETED;
    }

    public boolean isCompleted() {
        return this == COMPLETED;
    }

    public static TaskStatus fromString(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Task status is required.");
        }
        String cleaned = value.trim();
        for (TaskStatus status : values()) {
            if (status.label.equalsIgnoreCase(cleaned) || status.name().equalsIgnoreCase(cleaned)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown task status: " + value);
    }

    @Override
    public String toString() {
        return label;
    }
}
