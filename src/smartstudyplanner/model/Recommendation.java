package smartstudyplanner.model;

import java.util.List;
import java.util.Objects;

/**
 * A ranked, explained study recommendation produced by the scheduling engine.
 */
public final class Recommendation {
    private final Subject subject;
    private final StudyTask task;
    private final double score;
    private final int suggestedMinutes;
    private final List<String> explanations;

    public Recommendation(Subject subject, StudyTask task, double score, int suggestedMinutes,
                          List<String> explanations) {
        this.subject = Objects.requireNonNull(subject, "subject");
        this.task = Objects.requireNonNull(task, "task");
        this.score = score;
        this.suggestedMinutes = suggestedMinutes;
        this.explanations = List.copyOf(Objects.requireNonNull(explanations, "explanations"));
    }

    public Subject getSubject() {
        return subject;
    }

    public StudyTask getTask() {
        return task;
    }

    public double getScore() {
        return score;
    }

    public int getSuggestedMinutes() {
        return suggestedMinutes;
    }

    public List<String> getExplanations() {
        return explanations;
    }

    public String getPrimaryReason() {
        return explanations.isEmpty() ? "" : explanations.get(0);
    }

    @Override
    public String toString() {
        return task.getTitle() + " (" + String.format("%.1f", score) + ")";
    }
}
