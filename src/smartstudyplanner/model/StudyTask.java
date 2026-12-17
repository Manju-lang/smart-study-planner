package smartstudyplanner.model;

import smartstudyplanner.util.ValidationException;
import smartstudyplanner.util.ValidationUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * A study task or assignment linked to a subject.
 */
public class StudyTask extends BaseEntity implements Prioritizable {
    private String subjectId;
    private String title;
    private String description;
    private Priority priority;
    private LocalDate deadline;
    private TaskStatus status;
    private int estimatedMinutes;
    private LocalDateTime completedAt;

    public StudyTask(String id, String subjectId, String title, String description, Priority priority,
                     LocalDate deadline, TaskStatus status, int estimatedMinutes, LocalDateTime completedAt,
                     LocalDateTime createdAt) throws ValidationException {
        super(id, createdAt);
        setSubjectId(subjectId);
        setTitle(title);
        setDescription(description);
        setPriority(priority);
        setDeadline(deadline);
        setEstimatedMinutes(estimatedMinutes);
        setStatus(status);
        this.completedAt = status == TaskStatus.COMPLETED ? completedAt : null;
    }

    public StudyTask(String id, String subjectId, String title, String description, Priority priority,
                     LocalDate deadline, TaskStatus status, int estimatedMinutes) throws ValidationException {
        this(id, subjectId, title, description, priority, deadline, status, estimatedMinutes, null,
                LocalDateTime.now());
    }

    public String getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(String subjectId) throws ValidationException {
        this.subjectId = ValidationUtil.requireText(subjectId, "Subject", 1, 64);
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) throws ValidationException {
        this.title = ValidationUtil.requireText(title, "Task title", 3, 80);
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) throws ValidationException {
        this.description = ValidationUtil.optionalText(description, "Description", 500);
    }

    @Override
    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) throws ValidationException {
        this.priority = ValidationUtil.requireNotNull(priority, "Priority");
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) throws ValidationException {
        this.deadline = ValidationUtil.requireNotNull(deadline, "Deadline");
    }

    public TaskStatus getStatus() {
        return status;
    }

    private void setStatus(TaskStatus status) throws ValidationException {
        this.status = ValidationUtil.requireNotNull(status, "Task status");
    }

    public int getEstimatedMinutes() {
        return estimatedMinutes;
    }

    public void setEstimatedMinutes(int estimatedMinutes) throws ValidationException {
        this.estimatedMinutes = ValidationUtil.requireRange(estimatedMinutes, "Estimated study time", 15, 480);
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    /**
     * Changes status while keeping the completion timestamp consistent.
     * Moving into Completed records the completion time; reopening clears it.
     */
    public void changeStatus(TaskStatus newStatus, LocalDateTime when) throws ValidationException {
        ValidationUtil.requireNotNull(newStatus, "Task status");
        if (newStatus == TaskStatus.COMPLETED) {
            if (status != TaskStatus.COMPLETED || completedAt == null) {
                completedAt = when == null ? LocalDateTime.now() : when;
            }
        } else {
            completedAt = null;
        }
        status = newStatus;
    }

    public long getDaysUntil(LocalDate today) {
        return ChronoUnit.DAYS.between(today, deadline);
    }

    public boolean isOverdue(LocalDate today) {
        return status.isOpen() && deadline.isBefore(today);
    }

    public boolean isDueToday(LocalDate today) {
        return status.isOpen() && deadline.equals(today);
    }

    /**
     * True when the task is open and its deadline is between today and today + days (inclusive).
     */
    public boolean isDueWithin(LocalDate today, int days) {
        return status.isOpen() && !deadline.isBefore(today) && !deadline.isAfter(today.plusDays(days));
    }

    public StudyTask copy() {
        try {
            return new StudyTask(getId(), subjectId, title, description, priority, deadline, status,
                    estimatedMinutes, completedAt, getCreatedAt());
        } catch (ValidationException e) {
            throw new IllegalStateException("Stored task is invalid.", e);
        }
    }

    @Override
    public String toString() {
        return title;
    }
}
