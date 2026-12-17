package smartstudyplanner.util;

import smartstudyplanner.model.AppNotification;
import smartstudyplanner.model.ScheduledBlock;
import smartstudyplanner.model.Student;
import smartstudyplanner.model.StudySession;
import smartstudyplanner.model.StudyTask;
import smartstudyplanner.model.Subject;
import smartstudyplanner.service.SchedulerService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Derives timely in-application notifications from current planner data.
 * Notifications cover overdue tasks, approaching deadlines, daily goal progress and the next study block.
 */
public class NotificationManager {
    private final SchedulerService schedulerService;

    public NotificationManager(SchedulerService schedulerService) {
        this.schedulerService = schedulerService;
    }

    public List<AppNotification> buildNotifications(Student student, List<Subject> subjects, List<StudyTask> tasks,
                                                    List<StudySession> sessions, LocalDateTime now) {
        LocalDateTime effectiveNow = now == null ? LocalDateTime.now() : now;
        LocalDate today = effectiveNow.toLocalDate();
        List<Subject> safeSubjects = subjects == null ? List.of() : subjects;
        List<StudyTask> safeTasks = tasks == null ? List.of() : tasks;
        List<StudySession> safeSessions = sessions == null ? List.of() : sessions;

        Map<String, Subject> subjectById = new HashMap<>();
        for (Subject subject : safeSubjects) {
            subjectById.put(subject.getId(), subject);
        }

        List<AppNotification> notifications = new ArrayList<>();
        List<StudyTask> openTasks = new ArrayList<>();
        for (StudyTask task : safeTasks) {
            if (task.getStatus().isOpen()) {
                openTasks.add(task);
            }
        }
        openTasks.sort(Comparator.comparing(StudyTask::getDeadline).thenComparing(StudyTask::getTitle));

        for (StudyTask task : openTasks) {
            Subject subject = subjectById.get(task.getSubjectId());
            String subjectName = subject == null ? "Unknown subject" : subject.getName();
            long days = task.getDaysUntil(today);
            if (days < 0) {
                long overdueDays = -days;
                notifications.add(new AppNotification(AppNotification.Level.DANGER, "Deadline",
                        "Overdue: " + task.getTitle(),
                        subjectName + " · overdue by " + overdueDays + (overdueDays == 1 ? " day" : " days")
                                + ". Complete it as soon as possible.",
                        effectiveNow));
            } else if (days == 0) {
                notifications.add(new AppNotification(AppNotification.Level.WARNING, "Deadline",
                        "Due today: " + task.getTitle(),
                        subjectName + " · due today. Prioritise this task.",
                        effectiveNow));
            } else if (days <= SchedulerService.DUE_SOON_DAYS) {
                String dueText = days == 1 ? "due tomorrow" : "due in " + days + " days";
                notifications.add(new AppNotification(AppNotification.Level.WARNING, "Deadline",
                        "Deadline approaching: " + task.getTitle(),
                        subjectName + " · " + dueText + " (" + DateTimeUtil.formatDate(task.getDeadline()) + ").",
                        effectiveNow));
            }
        }

        double goalHours = student == null ? 0.0 : student.getDailyGoalHours();
        long goalSeconds = Math.round(goalHours * 3600.0);
        long studiedSeconds = 0;
        for (StudySession session : safeSessions) {
            if (session.getStartTime().toLocalDate().equals(today)) {
                studiedSeconds += session.getDurationSeconds();
            }
        }
        double studiedHours = studiedSeconds / 3600.0;
        if (goalSeconds > 0 && studiedSeconds >= goalSeconds) {
            notifications.add(new AppNotification(AppNotification.Level.SUCCESS, "Goal", "Daily goal reached",
                    "You have studied " + DateTimeUtil.formatHours(studiedHours) + " of your "
                            + DateTimeUtil.formatHours(goalHours) + " goal today. Excellent consistency!",
                    effectiveNow));
        } else if (goalHours > 0) {
            long remainingSeconds = Math.max(0, goalSeconds - studiedSeconds);
            int remainingMinutes = (int) Math.ceil(remainingSeconds / 60.0);
            String message = studiedSeconds == 0
                    ? "Start your first focus session to move toward your "
                    + DateTimeUtil.formatHours(goalHours) + " daily goal."
                    : "You have studied " + DateTimeUtil.formatHours(studiedHours) + " of "
                    + DateTimeUtil.formatHours(goalHours) + " today — "
                    + DateTimeUtil.formatMinutes(remainingMinutes) + " to go.";
            notifications.add(new AppNotification(AppNotification.Level.INFO, "Goal",
                    "Daily goal in progress", message, effectiveNow));
        }

        if (student != null) {
            List<ScheduledBlock> blocks = schedulerService.generateDailySchedule(
                    safeSubjects, safeTasks, safeSessions, student, effectiveNow);
            if (!blocks.isEmpty()) {
                ScheduledBlock next = blocks.get(0);
                String message = DateTimeUtil.formatTime(next.getStart()) + "–" + DateTimeUtil.formatTime(next.getEnd())
                        + " · " + next.getSubject().getName() + " — " + next.getTask().getTitle()
                        + " (" + DateTimeUtil.formatMinutes(next.getDurationMinutes()) + ").";
                if (blocks.size() > 1) {
                    message += " " + (blocks.size() - 1) + " more block"
                            + (blocks.size() - 1 == 1 ? "" : "s") + " planned today.";
                }
                notifications.add(new AppNotification(AppNotification.Level.INFO, "Schedule",
                        "Next study block", message, effectiveNow));
            }
        }

        notifications.sort(Comparator.comparingInt(n -> n.getLevel().getSortOrder()));
        return notifications;
    }
}
