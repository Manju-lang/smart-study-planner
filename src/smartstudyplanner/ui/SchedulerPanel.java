package smartstudyplanner.ui;

import smartstudyplanner.model.BalanceInsight;
import smartstudyplanner.model.Recommendation;
import smartstudyplanner.model.ScheduledBlock;
import smartstudyplanner.model.Student;
import smartstudyplanner.model.StudySession;
import smartstudyplanner.model.StudyTask;
import smartstudyplanner.model.Subject;
import smartstudyplanner.service.PlannerContext;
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
import java.awt.GridBagLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * Smart Study Scheduler page: explainable ranked recommendations on the left, today's generated
 * plan, study balance analyzer and scoring reference on the right.
 */
public class SchedulerPanel extends AppPanel {
    private final JPanel content;

    public SchedulerPanel(PlannerContext context, DashboardFrame frame) {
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
        List<Recommendation> recommendations = context.getSchedulerService()
                .getRecommendations(subjects, tasks, sessions, today);

        int openCount = 0;
        for (StudyTask task : tasks) {
            if (task.getStatus().isOpen()) {
                openCount++;
            }
        }

        // Top strip: freshness caption and a manual recalculate action.
        String captionText = "Ranked " + DateTimeUtil.formatLongDate(today) + " at " + DateTimeUtil.formatTime(now)
                + " \u2022 " + openCount + " open task" + (openCount == 1 ? "" : "s") + " considered";
        JPanel strip = UIHelper.transparent(new BorderLayout(12, 0));
        JLabel caption = UIHelper.label(captionText, UITheme.font(Font.PLAIN, 12f), UITheme.textMuted());
        strip.add(caption, BorderLayout.WEST);
        ModernButton recalc = new ModernButton("Recalculate", ModernButton.Style.SECONDARY,
                IconFactory.icon(IconFactory.Glyph.REFRESH, 15, UITheme.primary())).compact(8, 14, 12.5f);
        recalc.setToolTipText("Recompute recommendations from the latest subjects, tasks and sessions");
        recalc.addActionListener(e -> {
            refreshData();
            frame.notifyDataChanged();
            frame.showInfo("Recommendations recalculated.");
        });
        strip.add(recalc, BorderLayout.EAST);
        content.add(row(strip));
        content.add(Box.createVerticalStrut(14));

        // Left column: recommendations.
        JPanel left = UIHelper.verticalPanel();
        if (recommendations.isEmpty()) {
            left.add(row(buildEmptyRecommendationsCard(tasks, subjects)));
        } else {
            for (int i = 0; i < recommendations.size(); i++) {
                left.add(row(recommendationCard(recommendations.get(i), i + 1)));
                left.add(Box.createVerticalStrut(14));
            }
            JLabel note = UIHelper.label("Every open task is ranked once. Work through the list from the top, "
                    + "or start a session from any card.", UITheme.font(Font.PLAIN, 11.5f), UITheme.textMuted());
            note.setAlignmentX(Component.LEFT_ALIGNMENT);
            note.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 0));
            left.add(note);
        }

        // Right column: today's plan, balance analyzer, scoring reference.
        JPanel right = UIHelper.verticalPanel();
        right.add(row(buildPlanCard(student, subjects, tasks, sessions, now, openCount)));
        right.add(Box.createVerticalStrut(14));
        right.add(row(buildBalanceCard(subjects, sessions, today)));
        right.add(Box.createVerticalStrut(14));
        right.add(row(buildScoringCard()));

        content.add(new TwoColumnPanel(0.56, 16, left, right));
        content.add(Box.createVerticalStrut(8));
        content.revalidate();
        content.repaint();
    }

    // ------------------------------------------------------------------ recommendation cards

    private JComponent recommendationCard(Recommendation recommendation, int rank) {
        Subject subject = recommendation.getSubject();
        StudyTask task = recommendation.getTask();
        Color accent = UIHelper.fromHex(subject.getColorHex(), UITheme.primary());
        boolean topPick = rank == 1;

        RoundedPanel card = new RoundedPanel(18, UITheme.surface(),
                topPick ? UIHelper.mix(UITheme.primary(), UITheme.surface(), 0.55) : UITheme.border(), true);
        card.setLayout(new BorderLayout(0, 11));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        // Header: rank tile, title + subject, score badge.
        JComponent rankTile;
        if (topPick) {
            GradientPanel gradient = new GradientPanel(UITheme.primaryStrong(), UITheme.accent(), 12);
            gradient.setLayout(new BorderLayout());
            gradient.setPreferredSize(new Dimension(40, 40));
            gradient.add(UIHelper.label("#" + rank, UITheme.font(Font.BOLD, 14f), Color.WHITE), BorderLayout.CENTER);
            rankTile = gradient;
        } else {
            RoundedPanel tile = new RoundedPanel(12, UIHelper.softTint(UITheme.primary()));
            tile.setLayout(new BorderLayout());
            tile.setPreferredSize(new Dimension(40, 40));
            tile.add(UIHelper.label("#" + rank, UITheme.font(Font.BOLD, 14f), UITheme.primary()), BorderLayout.CENTER);
            rankTile = tile;
        }
        rankTile.setMaximumSize(new Dimension(40, 40));
        rankTile.setMinimumSize(new Dimension(40, 40));
        JPanel rankHolder = new JPanel(new GridBagLayout());
        rankHolder.setOpaque(false);
        rankHolder.add(rankTile);

        JPanel titles = UIHelper.verticalPanel();
        JLabel titleLabel = UIHelper.label("<html><div style='width:225px;'>"
                + UIHelper.escapeHtml(task.getTitle()) + "</div></html>", UITheme.font(Font.BOLD, 14.5f), UITheme.text());
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel subjectLine = UIHelper.transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
        subjectLine.setAlignmentX(Component.LEFT_ALIGNMENT);
        subjectLine.add(UIHelper.label("\u25CF ", UITheme.font(Font.PLAIN, 12f), accent));
        subjectLine.add(UIHelper.label(subject.getName(), UITheme.font(Font.BOLD, 12f), accent));
        if (topPick) {
            subjectLine.add(Box.createHorizontalStrut(8));
            subjectLine.add(new Badge("Top pick", UITheme.primary()));
        }
        titles.add(titleLabel);
        titles.add(Box.createVerticalStrut(3));
        titles.add(subjectLine);

        JPanel scoreHolder = UIHelper.transparent(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        scoreHolder.add(new Badge("Score " + formatScore(recommendation.getScore()), UITheme.primary()));

        JPanel header = UIHelper.transparent(new BorderLayout(10, 0));
        header.add(rankHolder, BorderLayout.WEST);
        header.add(titles, BorderLayout.CENTER);
        header.add(scoreHolder, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        // Reasons.
        JPanel reasons = UIHelper.verticalPanel();
        List<String> explanations = recommendation.getExplanations();
        for (int i = 0; i < explanations.size(); i++) {
            reasons.add(reasonPill(explanations.get(i), accent));
            if (i < explanations.size() - 1) {
                reasons.add(Box.createVerticalStrut(6));
            }
        }

        // Action row: suggested duration and start button.
        RoundedPanel durationPill = new RoundedPanel(10, UIHelper.softTint(UITheme.info()));
        durationPill.setLayout(new FlowLayout(FlowLayout.LEFT, 6, 0));
        durationPill.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 12));
        durationPill.add(new JLabel(IconFactory.icon(IconFactory.Glyph.CLOCK, 13, UITheme.info())));
        durationPill.add(UIHelper.label("Suggested focus: " + DateTimeUtil.formatMinutes(recommendation.getSuggestedMinutes()),
                UITheme.font(Font.BOLD, 11.5f), UITheme.text()));
        JPanel durationHolder = UIHelper.transparent(new FlowLayout(FlowLayout.LEFT, 0, 3));
        durationHolder.add(durationPill);

        ModernButton start = new ModernButton("Start Session", ModernButton.Style.PRIMARY,
                IconFactory.icon(IconFactory.Glyph.PLAY, 15, Color.WHITE)).compact(8, 15, 12.5f);
        start.setToolTipText("Open the study timer for " + subject.getName() + " for "
                + recommendation.getSuggestedMinutes() + " minutes");
        start.addActionListener(e -> frame.openFocusSession(subject.getId(), recommendation.getSuggestedMinutes()));

        JPanel actions = UIHelper.transparent(new BorderLayout(10, 0));
        actions.add(durationHolder, BorderLayout.WEST);
        actions.add(start, BorderLayout.EAST);

        JPanel body = UIHelper.verticalPanel();
        body.add(reasons);
        body.add(Box.createVerticalStrut(10));
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(actions);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JComponent reasonPill(String text, Color accent) {
        RoundedPanel pill = new RoundedPanel(10, UIHelper.softTint(accent));
        pill.setLayout(new BorderLayout(6, 0));
        pill.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 10));
        pill.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel iconHolder = UIHelper.transparent(new BorderLayout());
        JLabel check = new JLabel(IconFactory.icon(IconFactory.Glyph.CHECK, 13, accent));
        iconHolder.add(check, BorderLayout.NORTH);
        pill.add(iconHolder, BorderLayout.WEST);
        JLabel label = UIHelper.label("<html><div style='width:300px;'>" + UIHelper.escapeHtml(text) + "</div></html>",
                UITheme.font(Font.PLAIN, 11.5f), UITheme.text());
        pill.add(label, BorderLayout.CENTER);
        return pill;
    }

    private JComponent buildEmptyRecommendationsCard(List<StudyTask> tasks, List<Subject> subjects) {
        boolean noSubjects = subjects.isEmpty();
        boolean noOpenTasks = true;
        for (StudyTask task : tasks) {
            if (task.getStatus().isOpen()) {
                noOpenTasks = false;
                break;
            }
        }
        String title;
        String message;
        IconFactory.Glyph glyph;
        if (noSubjects) {
            title = "Add subjects and tasks first";
            message = "Recommendations are built from open tasks grouped under your subjects. Create a subject, then add a task.";
            glyph = IconFactory.Glyph.BOOK;
        } else if (noOpenTasks) {
            title = tasks.isEmpty() ? "No tasks to rank yet" : "All tasks are completed";
            message = tasks.isEmpty()
                    ? "Add assignments, projects or revision tasks and the scheduler will rank them by urgency, priority and balance."
                    : "Every task is done, so there is nothing to schedule right now. Add a new task for fresh recommendations.";
            glyph = IconFactory.Glyph.SPARKLES;
        } else {
            title = "No recommendations available";
            message = "Open tasks exist but none could be matched to a subject. Open the task manager and check each task's subject.";
            glyph = IconFactory.Glyph.TASKS;
        }

        RoundedPanel card = new RoundedPanel(18, UITheme.surface(), UITheme.border(), true);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 20, 18));

        JPanel heading = UIHelper.transparent(new BorderLayout());
        heading.add(UIHelper.label("Recommended Study Order", UITheme.font(Font.BOLD, 15f), UITheme.text()),
                BorderLayout.WEST);
        card.add(heading, BorderLayout.NORTH);

        JPanel state = UIHelper.emptyState(glyph, title, message, UITheme.primary());
        JPanel stateHolder = UIHelper.transparent(new BorderLayout());
        stateHolder.add(state, BorderLayout.CENTER);
        stateHolder.setPreferredSize(new Dimension(360, 250));
        card.add(stateHolder, BorderLayout.CENTER);

        JPanel south = UIHelper.transparent(new FlowLayout(FlowLayout.CENTER, 10, 0));
        south.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        if (noSubjects) {
            ModernButton go = new ModernButton("Go to Subjects", ModernButton.Style.PRIMARY,
                    IconFactory.icon(IconFactory.Glyph.ARROW_RIGHT, 15, Color.WHITE));
            go.addActionListener(e -> frame.navigateTo(DashboardFrame.PAGE_SUBJECTS));
            south.add(go);
        } else {
            ModernButton go = new ModernButton("Manage Tasks", ModernButton.Style.SOFT,
                    IconFactory.icon(IconFactory.Glyph.TASKS, 15, UITheme.primary()));
            go.addActionListener(e -> frame.navigateTo(DashboardFrame.PAGE_TASKS));
            south.add(go);
        }
        card.add(south, BorderLayout.SOUTH);
        return card;
    }

    // ------------------------------------------------------------------ today's plan

    private JComponent buildPlanCard(Student student, List<Subject> subjects, List<StudyTask> tasks,
                                     List<StudySession> sessions, LocalDateTime now, int openCount) {
        LocalDate today = now.toLocalDate();
        List<ScheduledBlock> blocks = context.getSchedulerService()
                .generateDailySchedule(subjects, tasks, sessions, student, now);

        JPanel body = UIHelper.verticalPanel();
        if (blocks.isEmpty()) {
            double studied = context.getProgressService().getHoursOn(sessions, today);
            String message;
            if (openCount == 0) {
                message = "Nothing to plan: every task is completed. Enjoy the free time or add a new task.";
            } else if (studied >= student.getDailyGoalHours()) {
                message = "Today's goal of " + DateTimeUtil.formatHours(student.getDailyGoalHours())
                        + " is already complete. Extra study is optional.";
            } else {
                message = "Not enough time remains before midnight to fit a 15-minute block. Try again earlier in the day.";
            }
            body.add(hintBox(message, UITheme.primary()));
        } else {
            int planned = 0;
            for (int i = 0; i < blocks.size(); i++) {
                ScheduledBlock block = blocks.get(i);
                planned += block.getDurationMinutes();
                body.add(planRow(block));
                if (i < blocks.size() - 1) {
                    body.add(Box.createVerticalStrut(8));
                }
            }
            double studied = context.getProgressService().getHoursOn(sessions, today);
            int goalMinutes = (int) Math.round(student.getDailyGoalHours() * 60);
            int coveredMinutes = (int) Math.round(studied * 60) + planned;
            int remaining = Math.max(0, goalMinutes - coveredMinutes);
            String footerText = blocks.size() + (blocks.size() == 1 ? " block" : " blocks") + " \u2022 "
                    + DateTimeUtil.formatMinutes(planned) + " planned \u2022 "
                    + (remaining == 0 ? "daily goal covered" : DateTimeUtil.formatMinutes(remaining) + " of goal still open");
            JLabel footer = UIHelper.label(footerText, UITheme.font(Font.PLAIN, 11.5f), UITheme.textMuted());
            footer.setAlignmentX(Component.LEFT_ALIGNMENT);
            footer.setBorder(BorderFactory.createEmptyBorder(10, 2, 0, 0));
            body.add(footer);
        }
        return card("Today's Plan", "Blocks start at the next quarter-hour and stop at your daily goal",
                IconFactory.Glyph.CALENDAR, UITheme.info(), null, body);
    }

    private JComponent planRow(ScheduledBlock block) {
        Color accent = UIHelper.fromHex(block.getSubject().getColorHex(), UITheme.primary());
        RoundedPanel row = new RoundedPanel(12, UITheme.surfaceAlt());
        row.setLayout(new BorderLayout(0, 5));
        row.setBorder(BorderFactory.createEmptyBorder(9, 11, 9, 11));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel top = UIHelper.transparent(new BorderLayout(6, 0));
        JLabel time = UIHelper.label(DateTimeUtil.formatTime(block.getStart()) + " \u2013 "
                + DateTimeUtil.formatTime(block.getEnd()), UITheme.font(Font.BOLD, 11.5f), UITheme.text());
        top.add(time, BorderLayout.WEST);
        top.add(new Badge(DateTimeUtil.formatMinutes(block.getDurationMinutes()), accent), BorderLayout.EAST);

        JLabel title = UIHelper.label("<html><div style='width:215px;'>" + UIHelper.escapeHtml(block.getTask().getTitle())
                + "</div></html>", UITheme.font(Font.BOLD, 12.5f), UITheme.text());
        JPanel text = UIHelper.verticalPanel();
        text.add(title);
        text.add(Box.createVerticalStrut(2));
        text.add(UIHelper.label(block.getSubject().getName(), UITheme.font(Font.PLAIN, 11f), accent));

        row.add(top, BorderLayout.NORTH);
        row.add(text, BorderLayout.CENTER);
        int height = row.getPreferredSize().height;
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        return row;
    }

    // ------------------------------------------------------------------ study balance analyzer

    private JComponent buildBalanceCard(List<Subject> subjects, List<StudySession> sessions, LocalDate today) {
        List<BalanceInsight> insights = context.getSchedulerService().analyzeBalance(subjects, sessions, today);
        JPanel body = UIHelper.verticalPanel();
        if (insights.isEmpty()) {
            body.add(hintBox("Add subjects with weekly targets to see which ones need more study time.", UITheme.info()));
        } else {
            for (int i = 0; i < insights.size(); i++) {
                body.add(balanceRow(insights.get(i)));
                if (i < insights.size() - 1) {
                    body.add(Box.createVerticalStrut(12));
                }
            }
            JLabel note = UIHelper.label("Rolling window: the last 7 days including today. Targets come from each subject's weekly hours.",
                    UITheme.font(Font.PLAIN, 11f), UITheme.textMuted());
            note.setAlignmentX(Component.LEFT_ALIGNMENT);
            note.setBorder(BorderFactory.createEmptyBorder(11, 2, 0, 0));
            body.add(note);
        }
        return card("Study Balance Analyzer", "Target vs actual hours for every subject",
                IconFactory.Glyph.TARGET, UITheme.primary(), null, body);
    }

    private JComponent balanceRow(BalanceInsight insight) {
        Subject subject = insight.getSubject();
        Color accent = UIHelper.fromHex(subject.getColorHex(), UITheme.primary());
        Color statusColor = switch (insight.getStatus()) {
            case UNDER_STUDIED -> UITheme.warning();
            case BALANCED -> UITheme.success();
            case OVER_STUDIED -> UITheme.info();
        };

        JPanel block = UIHelper.transparent(new BorderLayout(0, 5));
        block.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel top = UIHelper.transparent(new BorderLayout(6, 0));
        JPanel nameHolder = UIHelper.transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
        nameHolder.add(UIHelper.label("\u25CF ", UITheme.font(Font.PLAIN, 12f), accent));
        JLabel name = UIHelper.label("<html><div style='width:135px;'>" + UIHelper.escapeHtml(subject.getName())
                + "</div></html>", UITheme.font(Font.BOLD, 12.5f), UITheme.text());
        nameHolder.add(name);
        top.add(nameHolder, BorderLayout.CENTER);
        top.add(new Badge(insight.getStatus().getLabel(), statusColor), BorderLayout.EAST);

        ProgressBar bar = new ProgressBar(accent, 8);
        bar.setRatio(Math.min(1.0, insight.getCoverageRatio()));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));

        String actual = DateTimeUtil.formatHours(insight.getActualHours());
        String target = DateTimeUtil.formatHours(insight.getTargetHours());
        String captionText;
        if (insight.getStatus() == BalanceInsight.Status.UNDER_STUDIED) {
            captionText = actual + " of " + target + " logged \u2022 "
                    + DateTimeUtil.formatHours(insight.getShortfallHours()) + " below target";
        } else if (insight.getStatus() == BalanceInsight.Status.BALANCED) {
            captionText = actual + " of " + target + " logged \u2022 on track";
        } else {
            captionText = actual + " of " + target + " logged \u2022 above target";
        }
        JLabel caption = UIHelper.label(captionText, UITheme.font(Font.PLAIN, 11f), UITheme.textMuted());

        block.add(top, BorderLayout.NORTH);
        JPanel middle = UIHelper.transparent(new BorderLayout());
        middle.add(bar, BorderLayout.CENTER);
        block.add(middle, BorderLayout.CENTER);
        block.add(caption, BorderLayout.SOUTH);

        int height = block.getPreferredSize().height;
        block.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        return block;
    }

    // ------------------------------------------------------------------ how scoring works

    private JComponent buildScoringCard() {
        JPanel body = UIHelper.verticalPanel();
        body.add(scoringRow("Task priority", "High +40 \u2022 Medium +27 \u2022 Low +14.", UITheme.primary()));
        body.add(Box.createVerticalStrut(8));
        body.add(scoringRow("Deadline urgency", "Overdue up to +60 \u2022 today +40 \u2022 tomorrow +32 \u2022 2\u20133 days +24 \u2022 4\u20137 days +12 \u2022 later +4.", UITheme.danger()));
        body.add(Box.createVerticalStrut(8));
        body.add(scoringRow("Momentum", "+8 when a task is already In Progress.", UITheme.info()));
        body.add(Box.createVerticalStrut(8));
        body.add(scoringRow("Subject priority", "High +10 \u2022 Medium +6 \u2022 Low +3.", UITheme.accent()));
        body.add(Box.createVerticalStrut(8));
        body.add(scoringRow("Study balance", "Up to +10 when a subject is behind its rolling 7-day weekly target.", UITheme.warning()));
        body.add(Box.createVerticalStrut(8));
        body.add(scoringRow("Focus length", "Base 50 / 40 / 30 minutes for High / Medium / Low, plus an urgency boost, capped by the estimate and kept within 15\u201390 minutes.", UITheme.success()));
        body.add(Box.createVerticalStrut(8));
        body.add(scoringRow("Tie-breakers", "Earlier deadline, then higher priority, then title A\u2013Z.", UITheme.textMuted()));
        return card("How Scoring Works", "Every score on this page is rule-based and explainable",
                IconFactory.Glyph.SPARKLES, UITheme.accent(), null, body);
    }

    private JComponent scoringRow(String title, String detail, Color accent) {
        JPanel row = UIHelper.transparent(new BorderLayout(8, 0));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel dotHolder = UIHelper.transparent(new BorderLayout());
        JLabel dot = UIHelper.label("\u25CF", UITheme.font(Font.PLAIN, 11f), accent);
        dotHolder.add(dot, BorderLayout.NORTH);
        row.add(dotHolder, BorderLayout.WEST);
        JLabel text = UIHelper.label("<html><div style='width:215px;'><b>" + UIHelper.escapeHtml(title) + "</b><br/>"
                + UIHelper.escapeHtml(detail) + "</div></html>", UITheme.font(Font.PLAIN, 11.5f), UITheme.text());
        row.add(text, BorderLayout.CENTER);
        int height = row.getPreferredSize().height;
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        return row;
    }

    // ------------------------------------------------------------------ building blocks

    private static String formatScore(double score) {
        if (Math.abs(score - Math.rint(score)) < 0.05) {
            return String.valueOf((int) Math.round(score));
        }
        return String.format(Locale.ENGLISH, "%.1f", score);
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
        JLabel text = UIHelper.label("<html><div style='width:190px;'>" + UIHelper.escapeHtml(message) + "</div></html>",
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
