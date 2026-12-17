package smartstudyplanner.ui;

import smartstudyplanner.model.AppNotification;
import smartstudyplanner.model.ProductivityScore;
import smartstudyplanner.model.ScheduledBlock;
import smartstudyplanner.model.Student;
import smartstudyplanner.model.StudySession;
import smartstudyplanner.model.StudyTask;
import smartstudyplanner.model.Subject;
import smartstudyplanner.model.TaskStatus;
import smartstudyplanner.service.PlannerContext;
import smartstudyplanner.service.ProgressService;
import smartstudyplanner.ui.charts.BarChartPanel;
import smartstudyplanner.ui.charts.DonutChartPanel;
import smartstudyplanner.util.DateTimeUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Landing page with a greeting banner, headline metrics, today's plan, deadlines, progress and reminders.
 */
public class DashboardPanel extends AppPanel {
    private static final DateTimeFormatter WEEKDAY = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH);

    private final JPanel content;

    public DashboardPanel(PlannerContext context, DashboardFrame frame) {
        super(context, frame);
        content = UIHelper.verticalPanel();
        content.setBorder(BorderFactory.createEmptyBorder(8, 28, 28, 28));
        add(UIHelper.pageScroll(content), BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        content.removeAll();

        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        Student student = context.getStudentService().getStudent();
        List<Subject> subjects = context.getSubjectService().getAll();
        List<StudyTask> tasks = context.getTaskService().getAll();
        List<StudySession> sessions = context.getSessionService().getAll();
        ProgressService progress = context.getProgressService();

        Map<TaskStatus, Integer> statusCounts = progress.getStatusCounts(tasks);
        int completed = statusCounts.getOrDefault(TaskStatus.COMPLETED, 0);
        int inProgress = statusCounts.getOrDefault(TaskStatus.IN_PROGRESS, 0);
        int pending = statusCounts.getOrDefault(TaskStatus.PENDING, 0);
        int open = pending + inProgress;

        content.add(row(buildHero(student, today, tasks, sessions, now, open)));
        content.add(Box.createVerticalStrut(16));
        content.add(row(buildStats(subjects, tasks, completed, open, inProgress)));

        Map<String, Subject> subjectById = new HashMap<>();
        for (Subject subject : subjects) {
            subjectById.put(subject.getId(), subject);
        }

        content.add(Box.createVerticalStrut(16));
        JPanel left = UIHelper.verticalPanel();
        left.add(row(buildScheduleCard(student, subjects, tasks, sessions, now, open)));
        left.add(Box.createVerticalStrut(16));
        left.add(row(buildDeadlinesCard(tasks, subjectById, today)));
        left.add(Box.createVerticalStrut(16));
        left.add(row(buildWeeklyCard(student, sessions, today)));

        JPanel right = UIHelper.verticalPanel();
        right.add(row(buildProgressCard(student, sessions, today, completed, inProgress, pending)));
        right.add(Box.createVerticalStrut(16));
        right.add(row(buildProductivityCard(student, subjects, tasks, sessions, today)));
        right.add(Box.createVerticalStrut(16));
        right.add(row(buildRemindersCard(student, subjects, tasks, sessions, now)));

        content.add(new TwoColumnPanel(0.575, 16, left, right));
        content.add(Box.createVerticalStrut(8));
        content.revalidate();
        content.repaint();
    }

    // ------------------------------------------------------------------ hero

    private JComponent buildHero(Student student, LocalDate today, List<StudyTask> tasks,
                                 List<StudySession> sessions, LocalDateTime now, int open) {
        ProgressService progress = context.getProgressService();
        int overdue = 0;
        int dueToday = 0;
        for (StudyTask task : tasks) {
            if (!task.getStatus().isOpen()) {
                continue;
            }
            if (task.getDeadline().isBefore(today)) {
                overdue++;
            } else if (task.getDeadline().equals(today)) {
                dueToday++;
            }
        }
        double todayHours = progress.getHoursOn(sessions, today);

        GradientPanel hero = new GradientPanel(UITheme.primaryStrong(), UITheme.accent(), 22);
        hero.setLayout(new BorderLayout(18, 0));
        hero.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 22));

        JPanel copy = UIHelper.verticalPanel();
        RoundedPanel eyebrow = new RoundedPanel(10, UIHelper.withAlpha(Color.WHITE, 42));
        eyebrow.setLayout(new FlowLayout(FlowLayout.LEFT, 0, 0));
        eyebrow.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        eyebrow.add(UIHelper.label("TODAY'S FOCUS", UITheme.font(Font.BOLD, 10f), Color.WHITE));
        eyebrow.setAlignmentX(Component.LEFT_ALIGNMENT);
        eyebrow.setMaximumSize(new Dimension(140, 24));

        JLabel greeting = UIHelper.label(DateTimeUtil.greeting(now) + ", " + student.getName() + "!",
                UITheme.font(Font.BOLD, 24f), Color.WHITE);
        greeting.setAlignmentX(Component.LEFT_ALIGNMENT);

        String summary = "You have <b>" + open + " open " + (open == 1 ? "task" : "tasks") + "</b> \u2022 "
                + dueToday + " due today \u2022 " + overdue + " overdue<br/>"
                + DateTimeUtil.formatHours(todayHours) + " of " + DateTimeUtil.formatHours(student.getDailyGoalHours())
                + " daily goal studied so far.";
        JLabel summaryLabel = UIHelper.label("<html><div style='width:355px;'>" + summary + "</div></html>",
                UITheme.font(Font.PLAIN, 12.5f), new Color(255, 255, 255, 232));
        summaryLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        copy.add(eyebrow);
        copy.add(Box.createVerticalStrut(9));
        copy.add(greeting);
        copy.add(Box.createVerticalStrut(7));
        copy.add(summaryLabel);
        hero.add(copy, BorderLayout.CENTER);

        ModernButton plan = new ModernButton("Plan my day", ModernButton.Style.SECONDARY,
                IconFactory.icon(IconFactory.Glyph.SPARKLES, 16, UITheme.primary()));
        plan.addActionListener(e -> frame.navigateTo(DashboardFrame.PAGE_SCHEDULER));
        ModernButton focus = new ModernButton("Start focus", ModernButton.Style.SECONDARY,
                IconFactory.icon(IconFactory.Glyph.PLAY, 15, UITheme.primary()));
        focus.addActionListener(e -> frame.openFocusSession(null, 0));
        JPanel actions = UIHelper.transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.add(plan);
        actions.add(focus);
        JPanel actionHolder = UIHelper.transparent(new BorderLayout());
        actionHolder.add(actions, BorderLayout.NORTH);
        hero.add(actionHolder, BorderLayout.EAST);
        return hero;
    }

    // ------------------------------------------------------------------ stats

    private JComponent buildStats(List<Subject> subjects, List<StudyTask> tasks, int completed, int open,
                                  int inProgress) {
        double weeklyTarget = 0.0;
        for (Subject subject : subjects) {
            weeklyTarget += subject.getWeeklyStudyHours();
        }
        int total = tasks.size();
        int percent = total == 0 ? 0 : (int) Math.round(completed * 100.0 / total);
        int highPriority = 0;
        for (Subject subject : subjects) {
            if (subject.getPriority() == smartstudyplanner.model.Priority.HIGH) {
                highPriority++;
            }
        }

        JPanel stats = UIHelper.transparent(new GridLayout(1, 4, 14, 0));
        stats.add(new StatCard("TOTAL SUBJECTS", String.valueOf(subjects.size()),
                DateTimeUtil.formatHours(weeklyTarget) + " weekly target", IconFactory.Glyph.BOOK, UITheme.info()));
        stats.add(new StatCard("TOTAL TASKS", String.valueOf(total),
                completed + " completed (" + percent + "%)", IconFactory.Glyph.TASKS, UITheme.primary()));
        stats.add(new StatCard("COMPLETED", String.valueOf(completed),
                "tasks finished", IconFactory.Glyph.CHECK, UITheme.success()));
        stats.add(new StatCard("PENDING", String.valueOf(open),
                inProgress + " in progress", IconFactory.Glyph.CLOCK, UITheme.warning()));
        if (highPriority > 0) {
            ((JComponent) stats.getComponent(0)).setToolTipText(highPriority + " high-priority subject"
                    + (highPriority == 1 ? "" : "s"));
        }
        return stats;
    }

    // ------------------------------------------------------------------ today's schedule

    private JComponent buildScheduleCard(Student student, List<Subject> subjects, List<StudyTask> tasks,
                                         List<StudySession> sessions, LocalDateTime now, int open) {
        List<ScheduledBlock> blocks = context.getSchedulerService()
                .generateDailySchedule(subjects, tasks, sessions, student, now);
        int totalMinutes = 0;
        for (ScheduledBlock block : blocks) {
            totalMinutes += block.getDurationMinutes();
        }
        String subtitle;
        if (blocks.isEmpty()) {
            subtitle = "Nothing left to schedule";
        } else {
            subtitle = blocks.size() + (blocks.size() == 1 ? " focused block" : " focused blocks") + " \u2022 "
                    + DateTimeUtil.formatMinutes(totalMinutes) + " planned";
        }

        JPanel body = UIHelper.verticalPanel();
        if (blocks.isEmpty()) {
            double studied = context.getProgressService().getHoursOn(sessions, now.toLocalDate());
            String message;
            if (open == 0) {
                message = "All caught up! Every open task is completed. Add a new task whenever you are ready.";
            } else if (studied >= student.getDailyGoalHours()) {
                message = "Daily goal reached. Any extra session is a bonus \u2014 great work today!";
            } else {
                message = "No blocks fit into the remaining time today. Try freeing up 15 minutes before midnight.";
            }
            body.add(hintBox(message, UITheme.primary()));
        } else {
            for (int i = 0; i < blocks.size(); i++) {
                body.add(blockRow(blocks.get(i)));
                if (i < blocks.size() - 1) {
                    body.add(Box.createVerticalStrut(8));
                }
            }
        }
        return card("Today's Study Plan", subtitle, IconFactory.Glyph.CLOCK, UITheme.primary(), null, body);
    }

    private JComponent blockRow(ScheduledBlock block) {
        Color accent = UIHelper.fromHex(block.getSubject().getColorHex(), UITheme.primary());
        RoundedPanel row = new RoundedPanel(13, UITheme.surfaceAlt());
        row.setLayout(new BorderLayout(10, 0));
        row.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel time = UIHelper.label(DateTimeUtil.formatTime(block.getStart()) + " \u2013 "
                + DateTimeUtil.formatTime(block.getEnd()), UITheme.font(Font.BOLD, 11.5f), UITheme.text());
        time.setPreferredSize(new Dimension(98, 20));
        JPanel timeHolder = UIHelper.transparent(new BorderLayout(0, 0));
        timeHolder.setPreferredSize(new Dimension(100, 20));
        timeHolder.add(time, BorderLayout.CENTER);
        row.add(timeHolder, BorderLayout.WEST);

        JPanel text = UIHelper.verticalPanel();
        JLabel title = UIHelper.label("<html><div style='width:185px;'>" + UIHelper.escapeHtml(block.getTask().getTitle())
                + "</div></html>", UITheme.font(Font.BOLD, 12.5f), UITheme.text());
        JLabel subject = UIHelper.label(block.getSubject().getName(), UITheme.font(Font.PLAIN, 11f), accent);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        subject.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(title);
        text.add(Box.createVerticalStrut(2));
        text.add(subject);
        row.add(text, BorderLayout.CENTER);

        row.add(new Badge(DateTimeUtil.formatMinutes(block.getDurationMinutes()), accent), BorderLayout.EAST);

        int height = row.getPreferredSize().height;
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        return row;
    }

    // ------------------------------------------------------------------ deadlines

    private JComponent buildDeadlinesCard(List<StudyTask> tasks, Map<String, Subject> subjectById, LocalDate today) {
        List<StudyTask> openTasks = new ArrayList<>();
        for (StudyTask task : tasks) {
            if (task.getStatus().isOpen()) {
                openTasks.add(task);
            }
        }
        openTasks.sort(Comparator.comparing(StudyTask::getDeadline)
                .thenComparing(Comparator.comparingInt(StudyTask::getPriorityWeight).reversed())
                .thenComparing(StudyTask::getTitle, String.CASE_INSENSITIVE_ORDER));

        ModernButton viewAll = new ModernButton("View all", ModernButton.Style.GHOST,
                IconFactory.icon(IconFactory.Glyph.ARROW_RIGHT, 14, UITheme.primary())).compact(6, 10, 12f);
        viewAll.setToolTipText("Open the task manager");
        viewAll.addActionListener(e -> frame.navigateTo(DashboardFrame.PAGE_TASKS));

        JPanel body = UIHelper.verticalPanel();
        if (openTasks.isEmpty()) {
            body.add(hintBox("No open tasks right now. Add an assignment or project so the scheduler can plan for it.",
                    UITheme.success()));
        } else {
            int limit = Math.min(5, openTasks.size());
            for (int i = 0; i < limit; i++) {
                StudyTask task = openTasks.get(i);
                body.add(deadlineRow(task, subjectById.get(task.getSubjectId()), today, i == limit - 1));
            }
            if (openTasks.size() > limit) {
                JLabel more = UIHelper.label("+" + (openTasks.size() - limit) + " more open task"
                        + (openTasks.size() - limit == 1 ? "" : "s") + " in the task manager",
                        UITheme.font(Font.PLAIN, 11f), UITheme.textMuted());
                more.setAlignmentX(Component.LEFT_ALIGNMENT);
                more.setBorder(BorderFactory.createEmptyBorder(10, 2, 0, 0));
                body.add(more);
            }
        }
        return card("Upcoming Deadlines", "Open tasks ordered by the nearest deadline",
                IconFactory.Glyph.CALENDAR, UITheme.warning(), viewAll, body);
    }

    private JComponent deadlineRow(StudyTask task, Subject subject, LocalDate today, boolean last) {
        JPanel row = UIHelper.transparent(new BorderLayout(8, 0));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, last ? 0 : 1, 0, UITheme.border()),
                BorderFactory.createEmptyBorder(8, 2, 8, 2)));

        JPanel text = UIHelper.verticalPanel();
        JLabel title = UIHelper.label("<html><div style='width:215px;'>" + UIHelper.escapeHtml(task.getTitle())
                + "</div></html>", UITheme.font(Font.BOLD, 12.5f), UITheme.text());
        String subjectName = subject == null ? "Unknown subject" : subject.getName();
        JLabel meta = UIHelper.label(subjectName + " \u2022 est. "
                + DateTimeUtil.formatMinutes(task.getEstimatedMinutes()), UITheme.font(Font.PLAIN, 11f),
                UITheme.textMuted());
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        meta.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(title);
        text.add(Box.createVerticalStrut(2));
        text.add(meta);
        row.add(text, BorderLayout.CENTER);

        long days = task.getDaysUntil(today);
        Color dueColor = days < 0 ? UITheme.danger() : days == 0 ? UITheme.warning()
                : days <= 3 ? UITheme.info() : UITheme.textMuted();
        JPanel badges = UIHelper.transparent(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        badges.add(new Badge(DateTimeUtil.relativeDayLabel(task.getDeadline(), today), dueColor));
        badges.add(new Badge(task.getPriority().getLabel(), StatusStyle.priorityColor(task.getPriority())));
        JPanel badgeHolder = UIHelper.transparent(new BorderLayout());
        badgeHolder.add(badges, BorderLayout.NORTH);
        row.add(badgeHolder, BorderLayout.EAST);
        return row;
    }

    // ------------------------------------------------------------------ weekly activity

    private JComponent buildWeeklyCard(Student student, List<StudySession> sessions, LocalDate today) {
        double[] values = context.getProgressService().getDailyHoursLast7Days(sessions, today);
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            labels.add(today.minusDays(6 - i).format(WEEKDAY));
        }
        BarChartPanel chart = new BarChartPanel();
        chart.setUnit("h");
        chart.setData(labels, values, student.getDailyGoalHours(), UITheme.primary());
        chart.setEmptyMessage("No study sessions logged in the last 7 days");
        return card("Weekly Study Activity", "Hours studied each day with your daily goal line",
                IconFactory.Glyph.CHART, UITheme.accent(), null, chart);
    }

    // ------------------------------------------------------------------ overall progress

    private JComponent buildProgressCard(Student student, List<StudySession> sessions, LocalDate today,
                                         int completed, int inProgress, int pending) {
        int total = completed + inProgress + pending;
        int percent = total == 0 ? 0 : (int) Math.round(completed * 100.0 / total);
        ProgressService progress = context.getProgressService();

        JPanel body = UIHelper.verticalPanel();

        DonutChartPanel donut = new DonutChartPanel();
        donut.setData(new double[]{completed, inProgress, pending},
                new Color[]{UITheme.success(), UITheme.info(), UITheme.textMuted()},
                percent + "%", "completed");
        donut.setPreferredSize(new Dimension(164, 164));
        JPanel donutHolder = UIHelper.transparent(new BorderLayout());
        donutHolder.setPreferredSize(new Dimension(164, 164));
        donutHolder.setMaximumSize(new Dimension(164, 164));
        donutHolder.add(donut, BorderLayout.CENTER);

        JPanel donutRow = UIHelper.transparent(new BorderLayout(6, 0));
        donutRow.add(donutHolder, BorderLayout.WEST);
        donutRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        donutRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 164));

        JPanel legend = UIHelper.verticalPanel();
        legend.setBorder(BorderFactory.createEmptyBorder(26, 0, 0, 0));
        legend.add(legendRow(UITheme.success(), "Completed", completed));
        legend.add(Box.createVerticalStrut(9));
        legend.add(legendRow(UITheme.info(), "In Progress", inProgress));
        legend.add(Box.createVerticalStrut(9));
        legend.add(legendRow(UITheme.textMuted(), "Pending", pending));
        legend.add(Box.createVerticalGlue());
        donutRow.add(legend, BorderLayout.CENTER);
        body.add(donutRow);
        body.add(Box.createVerticalStrut(12));

        double goal = student.getDailyGoalHours();
        double todayHours = progress.getHoursOn(sessions, today);
        JPanel goalHead = UIHelper.transparent(new BorderLayout());
        goalHead.setAlignmentX(Component.LEFT_ALIGNMENT);
        goalHead.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        goalHead.add(UIHelper.label("Today's goal", UITheme.font(Font.BOLD, 12.5f), UITheme.text()), BorderLayout.WEST);
        goalHead.add(UIHelper.label(DateTimeUtil.formatHours(todayHours) + " / " + DateTimeUtil.formatHours(goal),
                UITheme.font(Font.BOLD, 12.5f), UITheme.text()), BorderLayout.EAST);
        body.add(goalHead);
        body.add(Box.createVerticalStrut(7));

        ProgressBar goalBar = new ProgressBar(todayHours >= goal ? UITheme.success() : UITheme.primary(), 9);
        goalBar.setRatio(goal <= 0 ? 0 : todayHours / goal);
        goalBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        goalBar.setPreferredSize(new Dimension(240, 9));
        goalBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 9));
        body.add(goalBar);
        body.add(Box.createVerticalStrut(8));

        int goalPercent = goal <= 0 ? 0 : (int) Math.min(100, Math.round(todayHours / goal * 100));
        int activeDays = progress.getActiveDaysLast7Days(sessions, today);
        body.add(UIHelper.label(goalPercent + "% of today's goal \u2022 active on " + activeDays + " of the last 7 days",
                UITheme.font(Font.PLAIN, 11f), UITheme.textMuted()));

        return card("Overall Progress", "Task completion and today's study goal",
                IconFactory.Glyph.TARGET, UITheme.success(), null, body);
    }

    private JComponent legendRow(Color color, String label, int count) {
        JPanel row = UIHelper.transparent(new BorderLayout(6, 0));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        JLabel dot = UIHelper.label("\u25CF", UITheme.font(Font.PLAIN, 12f), color);
        JLabel name = UIHelper.label(label, UITheme.font(Font.PLAIN, 12f), UITheme.textMuted());
        row.add(dot, BorderLayout.WEST);
        row.add(name, BorderLayout.CENTER);
        row.add(UIHelper.label(String.valueOf(count), UITheme.font(Font.BOLD, 12.5f), UITheme.text()), BorderLayout.EAST);
        return row;
    }

    // ------------------------------------------------------------------ productivity

    private JComponent buildProductivityCard(Student student, List<Subject> subjects, List<StudyTask> tasks,
                                             List<StudySession> sessions, LocalDate today) {
        ProductivityScore score = context.getProgressService()
                .calculateProductivityScore(student, subjects, tasks, sessions, today);
        Color accent = gradeColor(score.getGrade());

        JPanel body = UIHelper.verticalPanel();

        JPanel top = UIHelper.transparent(new BorderLayout(8, 0));
        top.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        JLabel big = UIHelper.label(score.getScore() + " / 100", UITheme.font(Font.BOLD, 28f), UITheme.text());
        top.add(big, BorderLayout.WEST);
        JPanel badgeHolder = UIHelper.transparent(new FlowLayout(FlowLayout.RIGHT, 0, 8));
        badgeHolder.add(new Badge(score.getGrade(), accent));
        top.add(badgeHolder, BorderLayout.EAST);
        body.add(top);
        body.add(Box.createVerticalStrut(8));

        ProgressBar scoreBar = new ProgressBar(accent, 9);
        scoreBar.setRatio(score.getScore() / 100.0);
        scoreBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        scoreBar.setPreferredSize(new Dimension(240, 9));
        scoreBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 9));
        body.add(scoreBar);
        body.add(Box.createVerticalStrut(12));

        JPanel grid = UIHelper.transparent(new GridLayout(2, 2, 14, 7));
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        grid.add(breakdownRow("Completion", score.getCompletionPoints(), ProductivityScore.MAX_COMPLETION_POINTS));
        grid.add(breakdownRow("Goal adherence", score.getGoalPoints(), ProductivityScore.MAX_GOAL_POINTS));
        grid.add(breakdownRow("Consistency", score.getConsistencyPoints(), ProductivityScore.MAX_CONSISTENCY_POINTS));
        grid.add(breakdownRow("Deadline health", score.getDeadlinePoints(), ProductivityScore.MAX_DEADLINE_POINTS));
        body.add(grid);

        return card("Productivity Score", "Completion, goal adherence, consistency and deadlines",
                IconFactory.Glyph.TROPHY, UITheme.accent(), null, body);
    }

    private JComponent breakdownRow(String name, double points, double max) {
        JPanel row = UIHelper.transparent(new BorderLayout());
        row.add(UIHelper.label(name, UITheme.font(Font.PLAIN, 11f), UITheme.textMuted()), BorderLayout.WEST);
        row.add(UIHelper.label(formatPoints(points) + " / " + formatPoints(max),
                UITheme.font(Font.BOLD, 11.5f), UITheme.text()), BorderLayout.EAST);
        return row;
    }

    private static String formatPoints(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.05) {
            return String.valueOf((int) Math.round(value));
        }
        return String.format(Locale.ENGLISH, "%.1f", value);
    }

    private static Color gradeColor(String grade) {
        if (grade == null) {
            return UITheme.primary();
        }
        String lower = grade.toLowerCase(Locale.ENGLISH);
        if (lower.contains("excellent")) {
            return UITheme.success();
        }
        if (lower.contains("strong")) {
            return UITheme.primary();
        }
        if (lower.contains("building")) {
            return UITheme.warning();
        }
        return UITheme.danger();
    }

    // ------------------------------------------------------------------ reminders

    private JComponent buildRemindersCard(Student student, List<Subject> subjects, List<StudyTask> tasks,
                                          List<StudySession> sessions, LocalDateTime now) {
        List<AppNotification> notifications = context.getNotificationManager()
                .buildNotifications(student, subjects, tasks, sessions, now);
        JPanel body = UIHelper.verticalPanel();
        if (notifications.isEmpty()) {
            body.add(hintBox("You're all caught up. Deadline reminders, goal updates and focus suggestions will appear here.",
                    UITheme.success()));
        } else {
            int limit = Math.min(3, notifications.size());
            for (int i = 0; i < limit; i++) {
                body.add(reminderRow(notifications.get(i)));
                if (i < limit - 1) {
                    body.add(Box.createVerticalStrut(10));
                }
            }
            if (notifications.size() > limit) {
                JLabel more = UIHelper.label("+" + (notifications.size() - limit) + " more \u2014 open the bell to view all",
                        UITheme.font(Font.PLAIN, 11f), UITheme.textMuted());
                more.setAlignmentX(Component.LEFT_ALIGNMENT);
                more.setBorder(BorderFactory.createEmptyBorder(10, 2, 0, 0));
                body.add(more);
            }
        }
        return card("Reminders", "What needs your attention next", IconFactory.Glyph.BELL, UITheme.warning(),
                new Badge(String.valueOf(notifications.size()), UITheme.warning()), body);
    }

    private JComponent reminderRow(AppNotification notification) {
        Color accent = StatusStyle.notificationColor(notification.getLevel());
        JPanel row = UIHelper.transparent(new BorderLayout(10, 0));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        RoundedPanel tile = new RoundedPanel(11, UIHelper.softTint(accent));
        tile.setLayout(new BorderLayout());
        tile.setBorder(BorderFactory.createEmptyBorder(7, 7, 7, 7));
        tile.add(new JLabel(IconFactory.icon(StatusStyle.notificationGlyph(notification.getLevel()), 16, accent)),
                BorderLayout.CENTER);
        JPanel tileHolder = UIHelper.transparent(new BorderLayout());
        tileHolder.setPreferredSize(new Dimension(30, 30));
        tileHolder.add(tile, BorderLayout.CENTER);
        JPanel tileAlign = UIHelper.transparent(new BorderLayout());
        tileAlign.add(tileHolder, BorderLayout.NORTH);
        row.add(tileAlign, BorderLayout.WEST);

        JPanel text = UIHelper.verticalPanel();
        JLabel title = UIHelper.label("<html><div style='width:200px;'>" + UIHelper.escapeHtml(notification.getTitle())
                + "</div></html>", UITheme.font(Font.BOLD, 12f), UITheme.text());
        JLabel message = UIHelper.label("<html><div style='width:200px;'>" + UIHelper.escapeHtml(notification.getMessage())
                + "</div></html>", UITheme.font(Font.PLAIN, 11.5f), UITheme.textMuted());
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        message.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(title);
        text.add(Box.createVerticalStrut(2));
        text.add(message);
        row.add(text, BorderLayout.CENTER);
        return row;
    }

    // ------------------------------------------------------------------ building blocks

    private RoundedPanel card(String title, String subtitle, IconFactory.Glyph glyph, Color accent,
                              JComponent headerExtra, JComponent body) {
        RoundedPanel card = new RoundedPanel(18, UITheme.surface(), UITheme.border(), true);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel titles = UIHelper.verticalPanel();
        titles.add(UIHelper.label(title, UITheme.font(Font.BOLD, 15f), UITheme.text()));
        if (subtitle != null && !subtitle.isEmpty()) {
            titles.add(Box.createVerticalStrut(3));
            titles.add(UIHelper.label(subtitle, UITheme.font(Font.PLAIN, 11.5f), UITheme.textMuted()));
        }

        JPanel header = UIHelper.transparent(new BorderLayout(8, 0));
        header.add(titles, BorderLayout.CENTER);

        JPanel east = UIHelper.transparent(new FlowLayout(FlowLayout.RIGHT, 6, 3));
        if (headerExtra != null) {
            east.add(headerExtra);
        }
        if (glyph != null) {
            RoundedPanel tile = new RoundedPanel(11, UIHelper.softTint(accent));
            tile.setLayout(new BorderLayout());
            tile.setPreferredSize(new Dimension(34, 34));
            tile.add(new JLabel(IconFactory.icon(glyph, 17, accent)), BorderLayout.CENTER);
            east.add(tile);
        }
        if (east.getComponentCount() > 0) {
            header.add(east, BorderLayout.EAST);
        }
        card.add(header, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JComponent hintBox(String message, Color accent) {
        RoundedPanel box = new RoundedPanel(12, UITheme.surfaceAlt());
        box.setLayout(new BorderLayout(10, 0));
        box.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        box.setAlignmentX(Component.LEFT_ALIGNMENT);
        RoundedPanel tile = new RoundedPanel(9, UIHelper.softTint(accent));
        tile.setLayout(new BorderLayout());
        tile.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        tile.add(new JLabel(IconFactory.icon(IconFactory.Glyph.INFO, 15, accent)), BorderLayout.CENTER);
        JPanel tileHolder = UIHelper.transparent(new BorderLayout());
        tileHolder.add(tile, BorderLayout.NORTH);
        box.add(tileHolder, BorderLayout.WEST);
        JLabel text = UIHelper.label("<html><div style='width:265px;'>" + UIHelper.escapeHtml(message) + "</div></html>",
                UITheme.font(Font.PLAIN, 12f), UITheme.textMuted());
        box.add(text, BorderLayout.CENTER);
        return box;
    }

    private JComponent row(JComponent component) {
        JPanel holder = UIHelper.transparent(new BorderLayout());
        holder.add(component, BorderLayout.CENTER);
        int height = component.getPreferredSize().height;
        holder.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        holder.setAlignmentX(Component.LEFT_ALIGNMENT);
        return holder;
    }

}
