package smartstudyplanner.model;

import smartstudyplanner.util.ValidationException;
import smartstudyplanner.util.ValidationUtil;

import java.time.LocalDateTime;

/**
 * An academic subject with priority, weekly study allocation and accent color.
 */
public class Subject extends BaseEntity implements Prioritizable {
    private String name;
    private String description;
    private Priority priority;
    private double weeklyStudyHours;
    private String colorHex;

    public Subject(String id, String name, String description, Priority priority, double weeklyStudyHours,
                   String colorHex, LocalDateTime createdAt) throws ValidationException {
        super(id, createdAt);
        setName(name);
        setDescription(description);
        setPriority(priority);
        setWeeklyStudyHours(weeklyStudyHours);
        setColorHex(colorHex);
    }

    public Subject(String id, String name, String description, Priority priority, double weeklyStudyHours,
                   String colorHex) throws ValidationException {
        this(id, name, description, priority, weeklyStudyHours, colorHex, LocalDateTime.now());
    }

    public String getName() {
        return name;
    }

    public void setName(String name) throws ValidationException {
        this.name = ValidationUtil.requireText(name, "Subject name", 2, 60);
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) throws ValidationException {
        this.description = ValidationUtil.optionalText(description, "Description", 300);
    }

    @Override
    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) throws ValidationException {
        this.priority = ValidationUtil.requireNotNull(priority, "Priority");
    }

    public double getWeeklyStudyHours() {
        return weeklyStudyHours;
    }

    public void setWeeklyStudyHours(double weeklyStudyHours) throws ValidationException {
        this.weeklyStudyHours = ValidationUtil.requireRange(weeklyStudyHours, "Weekly study hours", 0.5, 60.0);
    }

    public String getColorHex() {
        return colorHex;
    }

    public void setColorHex(String colorHex) throws ValidationException {
        this.colorHex = ValidationUtil.requirePattern(colorHex, "^#[0-9A-Fa-f]{6}$",
                "Accent color must be a valid hex color such as #6366F1.");
    }

    public Subject copy() {
        try {
            return new Subject(getId(), name, description, priority, weeklyStudyHours, colorHex, getCreatedAt());
        } catch (ValidationException e) {
            throw new IllegalStateException("Stored subject is invalid.", e);
        }
    }

    @Override
    public String toString() {
        return name;
    }
}
