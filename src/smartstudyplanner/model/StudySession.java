package smartstudyplanner.model;

import smartstudyplanner.util.ValidationException;
import smartstudyplanner.util.ValidationUtil;

import java.time.LocalDateTime;

/**
 * An immutable record of time actually spent studying a subject.
 */
public class StudySession extends BaseEntity {
    private final String subjectId;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    private final int plannedMinutes;
    private final int durationSeconds;

    public StudySession(String id, String subjectId, LocalDateTime startTime, LocalDateTime endTime,
                        int plannedMinutes, int durationSeconds, LocalDateTime createdAt) throws ValidationException {
        super(id, createdAt);
        this.subjectId = ValidationUtil.requireText(subjectId, "Subject", 1, 64);
        this.startTime = ValidationUtil.requireNotNull(startTime, "Session start time");
        this.endTime = ValidationUtil.requireNotNull(endTime, "Session end time");
        if (endTime.isBefore(startTime)) {
            throw new ValidationException("Session end time cannot be before its start time.");
        }
        this.plannedMinutes = ValidationUtil.requireRange(plannedMinutes, "Planned study duration", 1, 720);
        this.durationSeconds = ValidationUtil.requireRange(durationSeconds, "Recorded study duration", 1, 43_200);
    }

    public String getSubjectId() {
        return subjectId;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public int getPlannedMinutes() {
        return plannedMinutes;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public double getDurationMinutes() {
        return durationSeconds / 60.0;
    }

    public double getHours() {
        return durationSeconds / 3600.0;
    }
}
