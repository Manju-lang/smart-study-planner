package smartstudyplanner.model;

import smartstudyplanner.util.ValidationException;
import smartstudyplanner.util.ValidationUtil;

import java.time.LocalDateTime;

/**
 * The student using the planner. Holds profile, daily goal and theme preference.
 */
public class Student extends BaseEntity {
    private String name;
    private double dailyGoalHours;
    private ThemeMode theme;

    public Student(String id, String name, double dailyGoalHours, ThemeMode theme, LocalDateTime createdAt)
            throws ValidationException {
        super(id, createdAt);
        setName(name);
        setDailyGoalHours(dailyGoalHours);
        setTheme(theme);
    }

    public Student(String id, String name, double dailyGoalHours, ThemeMode theme) throws ValidationException {
        this(id, name, dailyGoalHours, theme, LocalDateTime.now());
    }

    public String getName() {
        return name;
    }

    public void setName(String name) throws ValidationException {
        this.name = ValidationUtil.requireText(name, "Student name", 2, 50);
    }

    public double getDailyGoalHours() {
        return dailyGoalHours;
    }

    public void setDailyGoalHours(double dailyGoalHours) throws ValidationException {
        this.dailyGoalHours = ValidationUtil.requireRange(dailyGoalHours, "Daily study goal", 0.5, 16.0);
    }

    public int getDailyGoalMinutes() {
        return (int) Math.round(dailyGoalHours * 60.0);
    }

    public ThemeMode getTheme() {
        return theme;
    }

    public void setTheme(ThemeMode theme) throws ValidationException {
        this.theme = ValidationUtil.requireNotNull(theme, "Theme");
    }

    public String getInitials() {
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 0) {
            return "?";
        }
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    public Student copy() {
        try {
            return new Student(getId(), name, dailyGoalHours, theme, getCreatedAt());
        } catch (ValidationException e) {
            throw new IllegalStateException("Stored student profile is invalid.", e);
        }
    }
}
