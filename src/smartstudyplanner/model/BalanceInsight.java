package smartstudyplanner.model;

import java.util.Objects;

/**
 * Comparison of a subject's weekly target against study time logged in the last seven days.
 */
public final class BalanceInsight {
    public enum Status {
        UNDER_STUDIED("Under-studied"),
        BALANCED("Balanced"),
        OVER_STUDIED("Above target");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public static final double UNDER_THRESHOLD = 0.75;
    public static final double OVER_THRESHOLD = 1.25;

    private final Subject subject;
    private final double targetHours;
    private final double actualHours;
    private final double coverageRatio;
    private final Status status;

    public BalanceInsight(Subject subject, double actualHours) {
        this.subject = Objects.requireNonNull(subject, "subject");
        this.targetHours = subject.getWeeklyStudyHours();
        this.actualHours = Math.max(0.0, actualHours);
        this.coverageRatio = targetHours <= 0 ? 0.0 : actualHours / targetHours;
        if (coverageRatio < UNDER_THRESHOLD) {
            this.status = Status.UNDER_STUDIED;
        } else if (coverageRatio > OVER_THRESHOLD) {
            this.status = Status.OVER_STUDIED;
        } else {
            this.status = Status.BALANCED;
        }
    }

    public Subject getSubject() {
        return subject;
    }

    public double getTargetHours() {
        return targetHours;
    }

    public double getActualHours() {
        return actualHours;
    }

    public double getCoverageRatio() {
        return coverageRatio;
    }

    public Status getStatus() {
        return status;
    }

    public boolean isUnderStudied() {
        return status == Status.UNDER_STUDIED;
    }

    public double getShortfallHours() {
        return Math.max(0.0, targetHours - actualHours);
    }
}
