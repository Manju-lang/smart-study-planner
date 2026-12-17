package smartstudyplanner.ui;

import smartstudyplanner.model.ProductivityScore;
import smartstudyplanner.model.Student;
import smartstudyplanner.model.StudySession;
import smartstudyplanner.model.StudyTask;
import smartstudyplanner.model.Subject;
import smartstudyplanner.model.SubjectProgress;
import smartstudyplanner.model.TaskStatus;
import smartstudyplanner.service.PlannerContext;
import smartstudyplanner.service.ProgressService;
import smartstudyplanner.ui.charts.BarChartPanel;
import smartstudyplanner.ui.charts.DonutChartPanel;
import smartstudyplanner.util.DateTimeUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Progress and insights page: headline metrics, per-subject completion, weekly charts, task status
 * breakdown, productivity score breakdown and daily goal tracking.
 */
public class ProgressPanel extends AppPanel {
    private static final DateTimeFormatter WEEKDAY = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH);

    private final JPanel content;

    public ProgressPanel(PlannerContext context, DashboardFrame frame) {
        super(context, frame);
        content = UIHelper.verticalPanel();
        content.setBorder(BorderFactory.createEmptyBorder(8, 28, 28, 28));
        add(UIHelper.pageScroll(content), BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        content.removeAll();

        LocalDate today = LocalDate.now();
        Student student = context.getStudentService().getStudent();
        List<Subject> subjects = context.getSubjectService().getAll();
        List<StudyTask> tasks = context.getTaskService().getAll();
        List<StudySession> sessions = context.getSessionService().getAll();
        ProgressService progress = context.getProgressService();

        Map<TaskStatus, Integer> counts = progress.getStatusCounts(tasks);
        int completed = counts.getOrDefault(TaskStatus.COMPLETED, 0);
        int inProgress = counts.getOrDefault(TaskStatus.IN_PROGRESS, 0);
        int pending = counts.getOrDefault(TaskStatus.PENDING, 0);
        int total = tasks.size();
        int percent = (int) Math.round(progress.getOverallCompletion(tasks));
        double totalHours = progress.getTotalStudyHours(sessions);
        double weekHours = progress.getHoursThisWeek(sessions, today);
        ProductivityScore score = progress.calculateProductivityScore(student, subjects, tasks, sessions, today);
        Color gradeAccent = gradeColor(score.getGrade());

        // Headline metric cards.
        JPanel stats = UIHelper.transparent(new GridLayout(1, 4, 14, 0));
        stats.add(new StatCard("OVERALL COMPLETION", percent + "%",
                completed + " of " + total + (total == 1 ? " task done" : " tasks done"),
                IconFactory.Glyph.TARGET, UITheme.success()));
        stats.add(new StatCard("PRODUCTIVITY SCORE", score.getScore() + "/100", score.getGrade(),
                IconFactory.Glyph.TROPHY, gradeAccent));
        stats.add(new StatCard("TOTAL STUDY TIME", DateTimeUtil.formatHours(totalHours),
                sessions.size() + (sessions.size() == 1 ? " session logged" : " sessions logged"),
                IconFactory.Glyph.CLOCK, UITheme.info()));
        stats.add(new StatCard("THIS WEEK", DateTimeUtil.formatHours(weekHours), "Since Monday",
                IconFactory.Glyph.CALENDAR, UITheme.primary()));
        content.add(row(stats));
        content.add(Box.createVerticalStrut(16));

        // Left column: subject progress, weekly hours, weekly tasks completed.
        JPanel left = UIHelper.verticalPanel();
        left.add(row(buildSubjectProgressCard(subjects, tasks, sessions, today)));
        left.add(Box.createVerticalStrut(16));
        left.add(row(buildWeeklyHoursCard(student, sessions, today)));
        left.add(Box.createVerticalStrut(16));
        left.add(row(buildWeeklyTasksCard(tasks, today)));

        // Right column: task status donut, productivity breakdown, daily goal tracker.
        JPanel right = UIHelper.verticalPanel();
        right.add(row(buildStatusCard(tasks, today, completed, inProgress, pending)));
        right.add(Box.createVerticalStrut(16));
        right.add(row(buildProductivityCard(score, gradeAccent)));
        right.add(Box.createVerticalStrut(16));
        right.add(row(buildGoalCard(student, tasks, sessions, today, gradeAccent)));

        content.add(new TwoColumnPanel(0.55, 16, left, right));
        content.add(Box.createVerticalStrut(8));
        content.revalidate();
        content.repaint();
    }

    // ------------------------------------------------------------------ subject progress

    private JComponent buildSubjectProgressCard(List<Subject> subjects, List<StudyTask> tasks,
                                                List<StudySession> sessions, LocalDate today) {
        List<SubjectProgress> progressList = context.getProgressService()
                .getSubjectProgress(subjects, tasks, sessions, today);
        JPanel body = UIHelper.verticalPanel();
        if (progressList.isEmpty()) {
            body.add(hintBox("Add subjects and tasks to see completion and study time for each subject.",
                    UITheme.primary()));
            return card("Subject Progress", "Completion and last-7-day study hours for every subject",
                    IconFactory.Glyph.BOOK, UITheme.primary(), null, body);
        }
        for (int i = 0; i < progressList.size(); i++) {
            body.add(subjectProgressRow(progressList.get(i)));
            if (i < progressList.size() - 1) {
                body.add(Box.createVerticalStrut(13));
            }
        }
        return card("Subject Progress", "Completion and last-7-day study hours for every subject",
                IconFactory.Glyph.BOOK, UITheme.primary(), null, body);
    }

    private JComponent subjectProgressRow(SubjectProgress info) {
        Subject subject = info.getSubject();
        Color accent = UIHelper.fromHex(subject.getColorHex(), UITheme.primary());

        JPanel block = UIHelper.transparent(new BorderLayout(0, 5));
        block.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel top = UIHelper.transparent(new BorderLayout(8, 0));
        JPanel nameHolder = UIHelper.transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
        nameHolder.add(UIHelper.label("\u25CF ", UITheme.font(Font.PLAIN, 12f), accent));
        JLabel name = UIHelper.label("<html><div style='width:165px;'>" + UIHelper.escapeHtml(subject.getName())
                + "</div></html>", UITheme.font(Font.BOLD, 12.5f), UITheme.text());
        name.setToolTipText(subject.getName());
        nameHolder.add(name);
        top.add(nameHolder, BorderLayout.CENTER);
        long roundedPercent = Math.round(info.getCompletionPercent());
        top.add(UIHelper.label(roundedPercent + "% \u2022 " + info.getCompletedTasks() + "/" + info.getTotalTasks()
                + " tasks", UITheme.font(Font.BOLD, 11.5f), UITheme.text()), BorderLayout.EAST);

        ProgressBar bar = new ProgressBar(accent, 8);
        bar.setRatio(info.getCompletionPercent() / 100.0);
        bar.setAlignmentX(Component.LEFT_ALIGNMENT);
        bar.setPreferredSize(new Dimension(240, 8));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));
        JPanel barHolder = UIHelper.transparent(new BorderLayout());
        barHolder.setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));
        barHolder.add(bar, BorderLayout.CENTER);

        String captionText = DateTimeUtil.formatHours(info.getHoursLast7Days()) + " of "
                + DateTimeUtil.formatHours(subject.getWeeklyStudyHours()) + " h target (7d) \u2022 "
                + info.getOpenTasks() + " open";
        JLabel caption = UIHelper.label(captionText, UITheme.font(Font.PLAIN, 11f), UITheme.textMuted());

        block.add(top, BorderLayout.NORTH);
        block.add(barHolder, BorderLayout.CENTER);
        block.add(caption, BorderLayout.SOUTH);
        return block;
    }

    // ------------------------------------------------------------------ charts

    private JComponent buildWeeklyHoursCard(Student student, List<StudySession> sessions, LocalDate today) {
        double[] values = context.getProgressService().getDailyHoursLast7Days(sessions, today);
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            labels.add(today.minusDays(6 - i).format(WEEKDAY));
        }
        BarChartPanel chart = new BarChartPanel();
        chart.setUnit("h");
        chart.setData(labels, values, student.getDailyGoalHours(), UITheme.primary());
        chart.setEmptyMessage("No study sessions logged in the last 7 days");
        return card("Weekly Study Hours", "Hours studied each day over the last 7 days, with your daily goal line",
                IconFactory.Glyph.CHART, UITheme.info(), null, chart);
    }

    private JComponent buildWeeklyTasksCard(List<StudyTask> tasks, LocalDate today) {
        int[] counts = context.getProgressService().getTasksCompletedLast7Days(tasks, today);
        double[] values = new double[counts.length];
        List<String> labels = new ArrayList<>();
        double sum = 0.0;
        for (int i = 0; i < counts.length; i++) {
            values[i] = counts[i];
            sum += counts[i];
            labels.add(today.minusDays(6 - i).format(WEEKDAY));
        }
        BarChartPanel chart = new BarChartPanel();
        chart.setUnit("");
        chart.setData(labels, values, 0.0, UITheme.success());
        chart.setEmptyMessage("No tasks completed in the last 7 days");
        String subtitle = sum == 0 ? "Completed tasks per day over the last 7 days"
                : sum + (sum == 1 ? " task completed" : " tasks completed") + " in the last 7 days";
        return card("Weekly Tasks Completed", subtitle, IconFactory.Glyph.CHECK, UITheme.success(), null, chart);
    }

    // ------------------------------------------------------------------ task status donut

    private JComponent buildStatusCard(List<StudyTask> tasks, LocalDate today,
                                       int completed, int inProgress, int pending) {
        int total = completed + inProgress + pending;
        int percent = total == 0 ? 0 : (int) Math.round(completed * 100.0 / total);

        DonutChartPanel donut = new DonutChartPanel();
        donut.setData(new double[]{completed, inProgress, pending},
                new Color[]{UITheme.success(), UITheme.info(), UITheme.textMuted()},
                percent + "%", "completed");
        donut.setPreferredSize(new Dimension(174, 174));
        donut.setMinimumSize(new Dimension(150, 150));
        JPanel donutHolder = new JPanel(new GridBagLayout());
        donutHolder.setOpaque(false);
        donutHolder.setAlignmentX(Component.CENTER_ALIGNMENT);
        donutHolder.add(donut);
        donutHolder.setPreferredSize(new Dimension(200, 176));
        donutHolder.setMaximumSize(new Dimension(Integer.MAX_VALUE, 176));

        JPanel body = UIHelper.verticalPanel();
        body.add(donutHolder);
        body.add(Box.createVerticalStrut(8));
        body.add(legendRow(UITheme.success(), "Completed", completed, percent));
        body.add(Box.createVerticalStrut(7));
        body.add(legendRow(UITheme.info(), "In Progress", inProgress, total == 0 ? 0 : inProgress * 100 / total));
        body.add(Box.createVerticalStrut(7));
        body.add(legendRow(UITheme.textMuted(), "Pending", pending, total == 0 ? 0 : pending * 100 / total));
        body.add(Box.createVerticalStrut(11));

        int overdue = 0;
        int dueSoon = 0;
        LocalDate horizon = today.plusDays(3);
        for (StudyTask task : tasks) {
            if (!task.getStatus().isOpen()) {
                continue;
            }
            if (task.getDeadline().isBefore(today)) {
                overdue++;
            } else if (!task.getDeadline().isAfter(horizon)) {
                dueSoon++;
            }
        }
        JLabel footer = UIHelper.label("<html><div style='width:235px;'>" + total + (total == 1 ? " task" : " tasks")
                + " in total \u2022 " + overdue + " overdue \u2022 " + dueSoon + " due within 3 days</div></html>",
                UITheme.font(Font.PLAIN, 11.5f), overdue > 0 ? UITheme.danger() : UITheme.textMuted());
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(footer);

        return card("Task Status Breakdown", "Where all of your tasks stand right now",
                IconFactory.Glyph.TASKS, UITheme.primary(), null, body);
    }

    private JComponent legendRow(Color color, String label, int count, int percent) {
        JPanel row = UIHelper.transparent(new BorderLayout(8, 0));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        JPanel left = UIHelper.transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.add(UIHelper.label("\u25CF ", UITheme.font(Font.PLAIN, 12f), color));
        left.add(UIHelper.label(label, UITheme.font(Font.PLAIN, 12.5f), UITheme.text()));
        row.add(left, BorderLayout.WEST);
        row.add(UIHelper.label(count + "  \u2022  " + percent + "%", UITheme.font(Font.BOLD, 12f), UITheme.text()),
                BorderLayout.EAST);
        return row;
    }

    // ------------------------------------------------------------------ productivity breakdown

    private JComponent buildProductivityCard(ProductivityScore score, Color accent) {
        JPanel body = UIHelper.verticalPanel();

        JPanel top = UIHelper.transparent(new BorderLayout(8, 0));
        top.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        JPanel valueHolder = UIHelper.transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
        valueHolder.add(UIHelper.label(String.valueOf(score.getScore()), UITheme.font(Font.BOLD, 30f), UITheme.text()));
        valueHolder.add(UIHelper.label(" / 100", UITheme.font(Font.PLAIN, 13f), UITheme.textMuted()));
        top.add(valueHolder, BorderLayout.WEST);
        JPanel badgeHolder = UIHelper.transparent(new FlowLayout(FlowLayout.RIGHT, 0, 10));
        badgeHolder.add(new Badge(score.getGrade(), accent));
        top.add(badgeHolder, BorderLayout.EAST);
        body.add(top);
        body.add(Box.createVerticalStrut(10));

        body.add(breakdown("Completion", score.getCompletionPoints(), ProductivityScore.MAX_COMPLETION_POINTS,
                UITheme.primary()));
        body.add(Box.createVerticalStrut(10));
        body.add(breakdown("Goal adherence", score.getGoalPoints(), ProductivityScore.MAX_GOAL_POINTS,
                UITheme.info()));
        body.add(Box.createVerticalStrut(10));
        body.add(breakdown("Consistency", score.getConsistencyPoints(), ProductivityScore.MAX_CONSISTENCY_POINTS,
                UITheme.accent()));
        body.add(Box.createVerticalStrut(10));
        body.add(breakdown("Deadline health", score.getDeadlinePoints(), ProductivityScore.MAX_DEADLINE_POINTS,
                UITheme.success()));
        body.add(Box.createVerticalStrut(11));

        JLabel note = UIHelper.label("<html><div style='width:235px;'>Completion 40 + Goal adherence 30 + "
                + "Consistency 20 + Deadline health 10 = 100 points. Scores use your task history, the last 7 days of "
                + "study time against your daily goal, active days and overdue tasks.</div></html>",
                UITheme.font(Font.PLAIN, 11f), UITheme.textMuted());
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(note);

        return card("Productivity Breakdown", "How your productivity score is calculated",
                IconFactory.Glyph.TROPHY, accent, null, body);
    }

    private JComponent breakdown(String name, double points, double max, Color color) {
        JPanel block = UIHelper.transparent(new BorderLayout(0, 5));
        block.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel line = UIHelper.transparent(new BorderLayout(8, 0));
        line.add(UIHelper.label(name, UITheme.font(Font.BOLD, 12f), UITheme.text()), BorderLayout.WEST);
        line.add(UIHelper.label(formatPoints(points) + " / " + formatPoints(max) + " pts",
                UITheme.font(Font.BOLD, 11.5f), UITheme.textMuted()), BorderLayout.EAST);
        block.add(line, BorderLayout.NORTH);

        ProgressBar bar = new ProgressBar(color, 8);
        bar.setRatio(max <= 0 ? 0 : points / max);
        bar.setAlignmentX(Component.LEFT_ALIGNMENT);
        bar.setPreferredSize(new Dimension(220, 8));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));
        JPanel barHolder = UIHelper.transparent(new BorderLayout());
        barHolder.setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));
        barHolder.add(bar, BorderLayout.CENTER);
        block.add(barHolder, BorderLayout.CENTER);
        return block;
    }

    private static String formatPoints(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.05) {
            return String.valueOf((int) Math.round(value));
        }
        return String.format(Locale.ENGLISH, "%.1f", value);
    }

    // ------------------------------------------------------------------ daily goal tracker

    private JComponent buildGoalCard(Student student, List<StudyTask> tasks, List<StudySession> sessions,
                                     LocalDate today, Color accent) {
        ProgressService progress = context.getProgressService();
        double goal = student.getDailyGoalHours();
        double todayHours = progress.getHoursOn(sessions, today);
        int goalPercent = goal <= 0 ? 0 : (int) Math.min(100, Math.round(todayHours / goal * 100));
        int activeDays = progress.getActiveDaysLast7Days(sessions, today);
        int tasksThisWeek = progress.countTasksCompletedThisWeek(tasks, today);
        int sessionsToday = progress.countSessionsOn(sessions, today);

        JPanel body = UIHelper.verticalPanel();

        JPanel goalHead = UIHelper.transparent(new BorderLayout(8, 0));
        goalHead.setAlignmentX(Component.LEFT_ALIGNMENT);
        goalHead.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        goalHead.add(UIHelper.label("Today's goal", UITheme.font(Font.BOLD, 12.5f), UITheme.text()), BorderLayout.WEST);
        goalHead.add(UIHelper.label(DateTimeUtil.formatHours(todayHours) + " / " + DateTimeUtil.formatHours(goal),
                UITheme.font(Font.BOLD, 12.5f), UITheme.text()), BorderLayout.EAST);
        body.add(goalHead);
        body.add(Box.createVerticalStrut(7));

        ProgressBar bar = new ProgressBar(todayHours >= goal ? UITheme.success() : accent, 9);
        bar.setRatio(goal <= 0 ? 0 : Math.min(1.0, todayHours / goal));
        bar.setAlignmentX(Component.LEFT_ALIGNMENT);
        bar.setPreferredSize(new Dimension(220, 9));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 9));
        body.add(bar);
        body.add(Box.createVerticalStrut(8));

        String captionText = todayHours >= goal
                ? "Daily goal reached \u2014 " + goalPercent + "% complete"
                : goalPercent + "% complete \u2022 " + DateTimeUtil.formatHours(Math.max(0.0, goal - todayHours)) + " to go";
        JLabel caption = UIHelper.label(captionText, UITheme.font(Font.PLAIN, 11.5f),
                todayHours >= goal ? UITheme.success() : UITheme.textMuted());
        caption.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(caption);
        body.add(Box.createVerticalStrut(12));

        body.add(miniRow("Active days (last 7)", activeDays + " / 7"));
        body.add(Box.createVerticalStrut(8));
        body.add(miniRow("Tasks completed this week", String.valueOf(tasksThisWeek)));
        body.add(Box.createVerticalStrut(8));
        body.add(miniRow("Sessions logged today", String.valueOf(sessionsToday)));

        return card("Daily Goal Tracker", "Keep your streak alive with consistent daily study",
                IconFactory.Glyph.TARGET, accent, null, body);
    }

    private JComponent miniRow(String label, String value) {
        JPanel row = UIHelper.transparent(new BorderLayout(8, 0));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        row.add(UIHelper.label(label, UITheme.font(Font.PLAIN, 12f), UITheme.textMuted()), BorderLayout.WEST);
        row.add(UIHelper.label(value, UITheme.font(Font.BOLD, 12.5f), UITheme.text()), BorderLayout.EAST);
        return row;
    }

    // ------------------------------------------------------------------ building blocks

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

    private RoundedPanel card(String title, String subtitle, IconFactory.Glyph glyph, Color accent,
                              JComponent headerExtra, JComponent body) {
        RoundedPanel card = new RoundedPanel(18, UITheme.surface(), UITheme.border(), true);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel titles = UIHelper.verticalPanel();
        titles.add(UIHelper.label(title, UITheme.font(Font.BOLD, 15f), UITheme.text()));
        if (subtitle != null && !subtitle.isEmpty()) {
            titles.add(Box.createVerticalStrut(3));
            JLabel subtitleLabel = UIHelper.label("<html><div style='width:260px;'>" + UIHelper.escapeHtml(subtitle)
                    + "</div></html>", UITheme.font(Font.PLAIN, 11.5f), UITheme.textMuted());
            titles.add(subtitleLabel);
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
        JLabel text = UIHelper.label("<html><div style='width:260px;'>" + UIHelper.escapeHtml(message) + "</div></html>",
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
