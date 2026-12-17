package smartstudyplanner.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * One focused study block in a generated daily schedule.
 */
public final class ScheduledBlock {
    private final LocalDateTime start;
    private final LocalDateTime end;
    private final Subject subject;
    private final StudyTask task;
    private final String reason;

    public ScheduledBlock(LocalDateTime start, LocalDateTime end, Subject subject, StudyTask task, String reason) {
        this.start = Objects.requireNonNull(start, "start");
        this.end = Objects.requireNonNull(end, "end");
        this.subject = Objects.requireNonNull(subject, "subject");
        this.task = Objects.requireNonNull(task, "task");
        this.reason = reason == null ? "" : reason;
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("Schedule block cannot end before it starts.");
        }
    }

    public LocalDateTime getStart() {
        return start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    public Subject getSubject() {
        return subject;
    }

    public StudyTask getTask() {
        return task;
    }

    public String getReason() {
        return reason;
    }

    public int getDurationMinutes() {
        return (int) Duration.between(start, end).toMinutes();
    }
}
