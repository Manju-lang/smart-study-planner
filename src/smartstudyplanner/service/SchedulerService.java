package smartstudyplanner.service;

import smartstudyplanner.model.BalanceInsight;
import smartstudyplanner.model.Priority;
import smartstudyplanner.model.Prioritizable;
import smartstudyplanner.model.Recommendation;
import smartstudyplanner.model.ScheduledBlock;
import smartstudyplanner.model.Student;
import smartstudyplanner.model.StudySession;
import smartstudyplanner.model.StudyTask;
import smartstudyplanner.model.Subject;
import smartstudyplanner.model.TaskStatus;
import smartstudyplanner.util.DateTimeUtil;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Rule-based, explainable study scheduler. The service is stateless: callers supply current data.
 *
 * Scoring factors for an open task:
 *   - task priority (High 40 / Medium 27 / Low 14)
 *   - deadline urgency (overdue up to 60, today 40, tomorrow 32, 2-3 days 24, 4-7 days 12, later 4)
 *   - In Progress status (+8)
 *   - subject priority (High 10 / Medium 6 / Low 3)
 *   - study-balance boost (up to +10 when the subject is below its weekly target)
 */
public class SchedulerService {
    public static final int DUE_SOON_DAYS = 3;
    public static final int MIN_BLOCK_MINUTES = 15;
    public static final int MAX_BLOCK_MINUTES = 90;

    public List<Recommendation> getRecommendations(List<Subject> subjects, List<StudyTask> tasks,
                                                   List<StudySession> sessions, LocalDate today) {
        List<Subject> safeSubjects = subjects == null ? List.of() : subjects;
        List<StudyTask> safeTasks = tasks == null ? List.of() : tasks;
        List<StudySession> safeSessions = sessions == null ? List.of() : sessions;

        Map<String, Subject> subjectById = new LinkedHashMap<>();
        for (Subject subject : safeSubjects) {
            subjectById.put(subject.getId(), subject);
        }
        Map<String, BalanceInsight> balanceBySubject = new LinkedHashMap<>();
        for (BalanceInsight insight : analyzeBalance(safeSubjects, safeSessions, today)) {
            balanceBySubject.put(insight.getSubject().getId(), insight);
        }

        List<Recommendation> recommendations = new ArrayList<>();
        for (StudyTask task : safeTasks) {
            if (!task.getStatus().isOpen()) {
                continue;
            }
            Subject subject = subjectById.get(task.getSubjectId());
            if (subject == null) {
                continue;
            }
            BalanceInsight balance = balanceBySubject.get(subject.getId());
            recommendations.add(buildRecommendation(subject, task, balance, today));
        }

        recommendations.sort(Comparator
                .comparingDouble(Recommendation::getScore).reversed()
                .thenComparing(r -> r.getTask().getDeadline())
                .thenComparing(Comparator.comparingInt(
                        (Recommendation r) -> r.getTask().getPriorityWeight()).reversed())
                .thenComparing(r -> r.getTask().getTitle(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(r -> r.getTask().getId()));
        return recommendations;
    }

    public Optional<Recommendation> recommendNext(List<Subject> subjects, List<StudyTask> tasks,
                                                   List<StudySession> sessions, LocalDate today) {
        List<Recommendation> recommendations = getRecommendations(subjects, tasks, sessions, today);
        return recommendations.isEmpty() ? Optional.empty() : Optional.of(recommendations.get(0));
    }

    private Recommendation buildRecommendation(Subject subject, StudyTask task, BalanceInsight balance,
                                                LocalDate today) {
        List<String> reasons = new ArrayList<>();
        double score = 0.0;

        int taskPriorityPoints = priorityBase(task);
        score += taskPriorityPoints;
        reasons.add(task.getPriority().getLabel() + " priority task (+" + taskPriorityPoints + ")");

        long days = task.getDaysUntil(today);
        int deadlinePoints;
        String deadlineReason;
        if (days < 0) {
            long overdueDays = -days;
            deadlinePoints = 50 + (int) Math.min(10, overdueDays);
            deadlineReason = "Overdue by " + overdueDays + (overdueDays == 1 ? " day" : " days")
                    + " — needs immediate attention";
        } else if (days == 0) {
            deadlinePoints = 40;
            deadlineReason = "Due today — finish it before the day ends";
        } else if (days == 1) {
            deadlinePoints = 32;
            deadlineReason = "Due tomorrow — make steady progress now";
        } else if (days <= DUE_SOON_DAYS) {
            deadlinePoints = 24;
            deadlineReason = "Due in " + days + " days — within the urgent window";
        } else if (days <= 7) {
            deadlinePoints = 12;
            deadlineReason = "Due in " + days + " days — worth starting this week";
        } else {
            deadlinePoints = 4;
            deadlineReason = "Due in " + days + " days — lower urgency, but keep it moving";
        }
        score += deadlinePoints;
        reasons.add(deadlineReason + " (+" + deadlinePoints + ")");

        if (task.getStatus() == TaskStatus.IN_PROGRESS) {
            score += 8;
            reasons.add("Already in progress — finish the momentum (+8)");
        }

        int subjectPriorityPoints = switch (subject.getPriority()) {
            case HIGH -> 10;
            case MEDIUM -> 6;
            case LOW -> 3;
        };
        score += subjectPriorityPoints;
        reasons.add(subject.getName() + " is a " + subject.getPriority().getLabel().toLowerCase()
                + "-priority subject (+" + subjectPriorityPoints + ")");

        if (balance != null && balance.getTargetHours() > 0) {
            double shortfallRatio = (balance.getTargetHours() - balance.getActualHours()) / balance.getTargetHours();
            shortfallRatio = Math.max(0.0, Math.min(1.0, shortfallRatio));
            double balancePoints = 10.0 * shortfallRatio;
            if (balancePoints >= 0.05) {
                score += balancePoints;
                reasons.add(subject.getName() + " has received only "
                        + DateTimeUtil.formatHours(balance.getActualHours()) + " of its "
                        + DateTimeUtil.formatHours(balance.getTargetHours())
                        + " weekly target (+" + String.format(java.util.Locale.ENGLISH, "%.1f", balancePoints)
                        + " balance boost)");
            }
        }

        double roundedScore = Math.round(score * 10.0) / 10.0;
        return new Recommendation(subject, task, roundedScore, suggestedMinutes(task, today), reasons);
    }

    /**
     * Uses the Prioritizable interface polymorphically so tasks and any future prioritizable item share one rule.
     */
    private int priorityBase(Prioritizable item) {
        int weight = Math.max(1, Math.min(3, item.getPriorityWeight()));
        return 14 + (weight - 1) * 13;
    }

    /**
     * Suggests a focused block length in five-minute increments, between 15 and 90 minutes.
     */
    public int suggestedMinutes(StudyTask task, LocalDate today) {
        int base = switch (task.getPriority()) {
            case HIGH -> 50;
            case MEDIUM -> 40;
            case LOW -> 30;
        };
        long days = task.getDaysUntil(today);
        int urgencyBoost;
        if (days <= 0) {
            urgencyBoost = 15;
        } else if (days <= 2) {
            urgencyBoost = 10;
        } else if (days <= 5) {
            urgencyBoost = 5;
        } else {
            urgencyBoost = 0;
        }
        int estimateCap = Math.max(MIN_BLOCK_MINUTES, Math.min(MAX_BLOCK_MINUTES, task.getEstimatedMinutes()));
        int raw = Math.min(base + urgencyBoost, estimateCap);
        int rounded = (raw / 5) * 5;
        return Math.max(MIN_BLOCK_MINUTES, Math.min(MAX_BLOCK_MINUTES, rounded));
    }

    /**
     * Compares each subject's weekly target with hours logged in the rolling seven-day window ending today.
     * Results are ordered from least-covered to most-covered, so under-studied subjects appear first.
     */
    public List<BalanceInsight> analyzeBalance(List<Subject> subjects, List<StudySession> sessions,
                                               LocalDate today) {
        List<Subject> safeSubjects = subjects == null ? List.of() : subjects;
        List<StudySession> safeSessions = sessions == null ? List.of() : sessions;
        LocalDate start = today.minusDays(6);

        Map<String, Double> hoursBySubject = new LinkedHashMap<>();
        for (StudySession session : safeSessions) {
            LocalDate day = session.getStartTime().toLocalDate();
            if (!day.isBefore(start) && !day.isAfter(today)) {
                hoursBySubject.merge(session.getSubjectId(), session.getDurationSeconds() / 3600.0, Double::sum);
            }
        }

        List<BalanceInsight> insights = new ArrayList<>();
        for (Subject subject : safeSubjects) {
            insights.add(new BalanceInsight(subject, hoursBySubject.getOrDefault(subject.getId(), 0.0)));
        }
        insights.sort(Comparator.comparingDouble(BalanceInsight::getCoverageRatio)
                .thenComparing(i -> i.getSubject().getName(), String.CASE_INSENSITIVE_ORDER));
        return insights;
    }

    /**
     * Builds a focused plan for the rest of today. Blocks start at the next quarter-hour, use ranked
     * recommendations once each, never exceed the remaining daily goal, and never cross midnight.
     */
    public List<ScheduledBlock> generateDailySchedule(List<Subject> subjects, List<StudyTask> tasks,
                                                      List<StudySession> sessions, Student student,
                                                      LocalDateTime from) {
        List<ScheduledBlock> blocks = new ArrayList<>();
        if (student == null || from == null) {
            return blocks;
        }
        LocalDate today = from.toLocalDate();
        long goalSeconds = Math.round(student.getDailyGoalHours() * 3600.0);
        long studiedSeconds = 0;
        if (sessions != null) {
            for (StudySession session : sessions) {
                if (session.getStartTime().toLocalDate().equals(today)) {
                    studiedSeconds += session.getDurationSeconds();
                }
            }
        }
        long remainingSeconds = goalSeconds - studiedSeconds;
        if (remainingSeconds <= 0) {
            return blocks;
        }
        int remainingMinutes = (int) Math.ceil(remainingSeconds / 60.0);
        List<Recommendation> recommendations = getRecommendations(subjects, tasks, sessions, today);
        if (recommendations.isEmpty()) {
            return blocks;
        }

        LocalDateTime cursor = ceilToQuarterHour(from);
        LocalDateTime midnight = today.plusDays(1).atStartOfDay();
        int index = 0;
        while (index < recommendations.size() && remainingMinutes >= MIN_BLOCK_MINUTES) {
            if (!cursor.isBefore(midnight)) {
                break;
            }
            long untilMidnight = Duration.between(cursor, midnight).toMinutes();
            if (untilMidnight < MIN_BLOCK_MINUTES) {
                break;
            }
            Recommendation recommendation = recommendations.get(index);
            int minutes = Math.min(recommendation.getSuggestedMinutes(), remainingMinutes);
            minutes = (int) Math.min(minutes, untilMidnight);
            if (minutes < MIN_BLOCK_MINUTES) {
                break;
            }
            LocalDateTime end = cursor.plusMinutes(minutes);
            blocks.add(new ScheduledBlock(cursor, end, recommendation.getSubject(), recommendation.getTask(),
                    recommendation.getPrimaryReason()));
            cursor = end;
            remainingMinutes -= minutes;
            index++;
        }
        return blocks;
    }

    public LocalDateTime ceilToQuarterHour(LocalDateTime time) {
        LocalDateTime base = time.withSecond(0).withNano(0);
        int minute = base.getMinute();
        int mod = minute % 15;
        if (mod == 0 && time.getSecond() == 0 && time.getNano() == 0) {
            return base;
        }
        int add = mod == 0 ? 15 : 15 - mod;
        return base.plusMinutes(add);
    }
}
