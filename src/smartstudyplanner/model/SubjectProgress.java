package smartstudyplanner.model;

import java.util.Objects;

/**
 * Per-subject completion and logged-time statistics for progress views.
 */
public final class SubjectProgress {
    private final Subject subject;
    private final int totalTasks;
    private final int completedTasks;
    private final double hoursLast7Days;

    public SubjectProgress(Subject subject, int totalTasks, int completedTasks, double hoursLast7Days) {
        this.subject = Objects.requireNonNull(subject, "subject");
        this.totalTasks = Math.max(0, totalTasks);
        this.completedTasks = Math.max(0, Math.min(completedTasks, this.totalTasks));
        this.hoursLast7Days = Math.max(0.0, hoursLast7Days);
    }

    public Subject getSubject() {
        return subject;
    }

    public int getTotalTasks() {
        return totalTasks;
    }

    public int getCompletedTasks() {
        return completedTasks;
    }

    public int getOpenTasks() {
        return totalTasks - completedTasks;
    }

    public double getHoursLast7Days() {
        return hoursLast7Days;
    }

    public double getCompletionPercent() {
        return totalTasks == 0 ? 0.0 : (completedTasks * 100.0) / totalTasks;
    }
}
