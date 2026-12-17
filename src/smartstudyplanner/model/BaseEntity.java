package smartstudyplanner.model;

import smartstudyplanner.util.ValidationException;
import smartstudyplanner.util.ValidationUtil;

import java.time.LocalDateTime;

/**
 * Common identity and audit fields for persisted entities.
 */
public abstract class BaseEntity {
    private final String id;
    private final LocalDateTime createdAt;

    protected BaseEntity(String id, LocalDateTime createdAt) throws ValidationException {
        this.id = ValidationUtil.requireText(id, "ID", 1, 64);
        this.createdAt = ValidationUtil.requireNotNull(createdAt, "Created time");
    }

    public String getId() {
        return id;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
