package smartstudyplanner.service;

import smartstudyplanner.model.ProductivityScore;
import smartstudyplanner.model.Student;
import smartstudyplanner.model.StudySession;
import smartstudyplanner.model.StudyTask;
import smartstudyplanner.model.Subject;
import smartstudyplanner.model.SubjectProgress;
import smartstudyplanner.model.TaskStatus;
import smartstudyplanner.util.DateTimeUtil;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Stateless analytics for completion, study time, subject progress and productivity.
 * "Last 7 days" is a rolling window of today-6 through today (inclusive).
 * "This week" runs from Monday through today.
 */
public class ProgressService {

    public double getOverallCompletion(List<StudyTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return 0.0;
        }
        long completed = tasks.stream().filter(t -> t.getStatus().isCompleted()).count();
        return (completed * 100.0) / tasks.size();
    }

    public Map<TaskStatus, Integer> getStatusCounts(List<StudyTask> tasks) {
        EnumMap<TaskStatus, Integer> counts = new EnumMap<>(TaskStatus.class);
        for (TaskStatus status : TaskStatus.values()) {
            counts.put(status, 0);
        }
        if (tasks != null) {
            for (StudyTask task : tasks) {
                counts.merge(task.getStatus(), 1, Integer::sum);
            }
        }
        return counts;
    }

    public int countOpenTasks(List<StudyTask> tasks) {
        if (tasks == null) {
            return 0;
        }
        return (int) tasks.stream().filter(t -> t.getStatus().isOpen()).count();
    }

    public int countOverdueTasks(List<StudyTask> tasks, LocalDate today) {
        if (tasks == null) {
            return 0;
        }
        return (int) tasks.stream().filter(t -> t.isOverdue(today)).count();
    }

    public int countDueWithin(List<StudyTask> tasks, LocalDate today, int days) {
        if (tasks == null) {
            return 0;
        }
        return (int) tasks.stream().filter(t -> t.isDueWithin(today, days)).count();
    }

    public double getHoursOn(List<StudySession> sessions, LocalDate day) {
        return getHoursInRange(sessions, null, day, day);
    }

    public double getHoursInLast7Days(List<StudySession> sessions, LocalDate today) {
        return getHoursInRange(sessions, null, today.minusDays(6), today);
    }

    public double getHoursThisWeek(List<StudySession> sessions, LocalDate today) {
        return getHoursInRange(sessions, null, DateTimeUtil.startOfWeek(today), today);
    }

    public double getHoursForSubjectInLast7Days(List<StudySession> sessions, String subjectId, LocalDate today) {
        return getHoursInRange(sessions, subjectId, today.minusDays(6), today);
    }

    public double getHoursInRange(List<StudySession> sessions, String subjectId, LocalDate start, LocalDate end) {
        if (sessions == null || start == null || end == null || end.isBefore(start)) {
            return 0.0;
        }
        long seconds = 0;
        for (StudySession session : sessions) {
            if (subjectId != null && !subjectId.equals(session.getSubjectId())) {
                continue;
            }
            LocalDate day = session.getStartTime().toLocalDate();
            if (!day.isBefore(start) && !day.isAfter(end)) {
                seconds += session.getDurationSeconds();
            }
        }
        return seconds / 3600.0;
    }

    /**
     * Index 0 is today-6 and index 6 is today.
     */
    public double[] getDailyHoursLast7Days(List<StudySession> sessions, LocalDate today) {
        double[] hours = new double[7];
        for (int i = 0; i < 7; i++) {
            hours[i] = getHoursOn(sessions, today.minusDays(6 - i));
        }
        return hours;
    }

    /**
     * Index 0 is today-6 and index 6 is today. Counts tasks whose completion timestamp falls on that day.
     */
    public int[] getTasksCompletedLast7Days(List<StudyTask> tasks, LocalDate today) {
        int[] counts = new int[7];
        if (tasks == null) {
            return counts;
        }
        for (StudyTask task : tasks) {
            if (task.getStatus().isCompleted() && task.getCompletedAt() != null) {
                LocalDate day = task.getCompletedAt().toLocalDate();
                for (int i = 0; i < 7; i++) {
                    if (day.equals(today.minusDays(6 - i))) {
                        counts[i]++;
                    }
                }
            }
        }
        return counts;
    }

    public int countTasksCompletedThisWeek(List<StudyTask> tasks, LocalDate today) {
        if (tasks == null) {
            return 0;
        }
        LocalDate start = DateTimeUtil.startOfWeek(today);
        int count = 0;
        for (StudyTask task : tasks) {
            if (task.getStatus().isCompleted() && task.getCompletedAt() != null) {
                LocalDate day = task.getCompletedAt().toLocalDate();
                if (!day.isBefore(start) && !day.isAfter(today)) {
                    count++;
                }
            }
        }
        return count;
    }

    public int countSessionsOn(List<StudySession> sessions, LocalDate day) {
        if (sessions == null) {
            return 0;
        }
        return (int) sessions.stream().filter(s -> s.getStartTime().toLocalDate().equals(day)).count();
    }

    public double getTotalStudyHours(List<StudySession> sessions) {
        if (sessions == null) {
            return 0.0;
        }
        long seconds = sessions.stream().mapToLong(StudySession::getDurationSeconds).sum();
        return seconds / 3600.0;
    }

    public List<SubjectProgress> getSubjectProgress(List<Subject> subjects, List<StudyTask> tasks,
                                                    List<StudySession> sessions, LocalDate today) {
        List<SubjectProgress> progress = new ArrayList<>();
        if (subjects == null) {
            return progress;
        }
        List<StudyTask> safeTasks = tasks == null ? List.of() : tasks;
        Map<String, Double> hoursBySubject = new HashMap<>();
        for (Subject subject : subjects) {
            hoursBySubject.put(subject.getId(),
                    getHoursForSubjectInLast7Days(sessions, subject.getId(), today));
        }
        for (Subject subject : subjects) {
            int total = 0;
            int completed = 0;
            for (StudyTask task : safeTasks) {
                if (subject.getId().equals(task.getSubjectId())) {
                    total++;
                    if (task.getStatus().isCompleted()) {
                        completed++;
                    }
                }
            }
            progress.add(new SubjectProgress(subject, total, completed,
                    hoursBySubject.getOrDefault(subject.getId(), 0.0)));
        }
        return progress;
    }

    public int getActiveDaysLast7Days(List<StudySession> sessions, LocalDate today) {
        if (sessions == null) {
            return 0;
        }
        LocalDate start = today.minusDays(6);
        Set<LocalDate> days = new HashSet<>();
        for (StudySession session : sessions) {
            LocalDate day = session.getStartTime().toLocalDate();
            if (!day.isBefore(start) && !day.isAfter(today) && session.getDurationSeconds() > 0) {
                days.add(day);
            }
        }
        return days.size();
    }

    /**
     * Productivity score (0-100):
     *   completion 40% = completed/total tasks
     *   goal 30%       = average of min(1, daily hours / daily goal) over the last 7 days
     *   consistency 20%= active study days in the last 7 days / 7
     *   deadline 10%   = share of open tasks that are not overdue (full points when nothing is open)
     */
    public ProductivityScore calculateProductivityScore(Student student, List<Subject> subjects,
                                                        List<StudyTask> tasks, List<StudySession> sessions,
                                                        LocalDate today) {
        List<StudyTask> safeTasks = tasks == null ? List.of() : tasks;

        double completionPoints = (getOverallCompletion(safeTasks) / 100.0) * 40.0;

        double dailyGoal = student == null ? 0.0 : student.getDailyGoalHours();
        double adherenceSum = 0.0;
        if (dailyGoal > 0) {
            double[] dailyHours = getDailyHoursLast7Days(sessions, today);
            for (double hours : dailyHours) {
                adherenceSum += Math.min(1.0, hours / dailyGoal);
            }
        }
        double goalPoints = (adherenceSum / 7.0) * 30.0;

        double consistencyPoints = (getActiveDaysLast7Days(sessions, today) / 7.0) * 20.0;

        int openTasks = 0;
        int overdue = 0;
        for (StudyTask task : safeTasks) {
            if (task.getStatus().isOpen()) {
                openTasks++;
                if (task.getDeadline().isBefore(today)) {
                    overdue++;
                }
            }
        }
        double deadlinePoints = openTasks == 0 ? 10.0 : (1.0 - (double) overdue / openTasks) * 10.0;

        return new ProductivityScore(completionPoints, goalPoints, consistencyPoints, deadlinePoints);
    }
}
