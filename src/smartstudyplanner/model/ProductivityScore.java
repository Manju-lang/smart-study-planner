package smartstudyplanner.model;

/**
 * Transparent 0-100 productivity score with its four weighted components.
 */
public final class ProductivityScore {
    public static final double MAX_COMPLETION_POINTS = 40.0;
    public static final double MAX_GOAL_POINTS = 30.0;
    public static final double MAX_CONSISTENCY_POINTS = 20.0;
    public static final double MAX_DEADLINE_POINTS = 10.0;

    private final int score;
    private final String grade;
    private final double completionPoints;
    private final double goalPoints;
    private final double consistencyPoints;
    private final double deadlinePoints;

    public ProductivityScore(double completionPoints, double goalPoints, double consistencyPoints,
                             double deadlinePoints) {
        this.completionPoints = clamp(completionPoints, MAX_COMPLETION_POINTS);
        this.goalPoints = clamp(goalPoints, MAX_GOAL_POINTS);
        this.consistencyPoints = clamp(consistencyPoints, MAX_CONSISTENCY_POINTS);
        this.deadlinePoints = clamp(deadlinePoints, MAX_DEADLINE_POINTS);
        double total = this.completionPoints + this.goalPoints + this.consistencyPoints + this.deadlinePoints;
        this.score = (int) Math.round(Math.max(0.0, Math.min(100.0, total)));
        this.grade = gradeFor(this.score);
    }

    private static double clamp(double value, double max) {
        if (Double.isNaN(value) || value < 0) {
            return 0.0;
        }
        return Math.min(value, max);
    }

    private static String gradeFor(int score) {
        if (score >= 85) {
            return "Excellent";
        }
        if (score >= 70) {
            return "Strong";
        }
        if (score >= 50) {
            return "Building";
        }
        return "Needs focus";
    }

    public int getScore() {
        return score;
    }

    public String getGrade() {
        return grade;
    }

    public double getCompletionPoints() {
        return completionPoints;
    }

    public double getGoalPoints() {
        return goalPoints;
    }

    public double getConsistencyPoints() {
        return consistencyPoints;
    }

    public double getDeadlinePoints() {
        return deadlinePoints;
    }
}
