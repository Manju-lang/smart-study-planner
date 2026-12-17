package smartstudyplanner.ui;

import smartstudyplanner.model.Student;
import smartstudyplanner.model.StudySession;
import smartstudyplanner.model.Subject;
import smartstudyplanner.service.PlannerContext;
import smartstudyplanner.service.ProgressService;
import smartstudyplanner.util.DataAccessException;
import smartstudyplanner.util.DateTimeUtil;
import smartstudyplanner.util.IdGenerator;
import smartstudyplanner.util.MeowSound;
import smartstudyplanner.util.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Focus session timer and study log. The timer keeps running while the user visits other pages; it
 * can be paused, resumed, stopped early (with a confirmation) or auto-completed when it reaches zero.
 */
public class StudySessionPanel extends AppPanel {
    private static final int[] QUICK_MINUTES = {1, 25, 45, 60, 90};
    private static final int MIN_MINUTES = 1;
    private static final int MAX_MINUTES = 240;
    private static final int RECENT_LIMIT = 8;
    private static volatile boolean sessionActive = false;

    private final JPanel pageHost;
    private final Timer tickTimer;

    private boolean active;
    private boolean paused;
    private String activeSubjectId;
    private String activeSubjectName;
    private String activeSubjectColorHex;
    private int plannedMinutes;
    private int plannedSeconds;
    private LocalDateTime sessionStartTime;
    private long startMillis;
    private long pausedAccumMillis;
    private long pauseStartMillis;

    private int lastDurationMinutes = 1;
    private String lastSubjectId;

    // Setup view components (rebuilt whenever the setup view is shown).
    private JComboBox<Subject> subjectCombo;
    private JSpinner durationSpinner;
    private JPanel chipRow;
    private JLabel summaryLabel;

    // Active view components.
    private TimerRing timerRing;
    private ModernButton pauseResumeButton;

    public StudySessionPanel(PlannerContext context, DashboardFrame frame) {
        super(context, frame);
        pageHost = UIHelper.transparent(new BorderLayout());
        add(pageHost, BorderLayout.CENTER);
        tickTimer = new Timer(1000, e -> onTick());
    }

    /**
     * True while a session is in progress (running or paused). Used by the frame to guard theme,
     * profile and subject deletion actions that would disrupt an in-progress session.
     */
    public static boolean isSessionActive() {
        return sessionActive;
    }

    @Override
    public void refreshData() {
        pageHost.removeAll();
        if (active) {
            buildActiveView();
            if (!paused && !tickTimer.isRunning()) {
                tickTimer.start();
            }
        } else {
            timerRing = null;
            pauseResumeButton = null;
            buildSetupView();
        }
        pageHost.revalidate();
        pageHost.repaint();
    }

    /**
     * Prefills the setup form from the scheduler. Ignored while a session is already running.
     */
    public void prepareSession(String subjectId, int minutes) {
        if (active) {
            frame.showInfo("A focus session is already in progress.");
            return;
        }
        if (durationSpinner != null) {
            int target = minutes > 0 ? clampDuration(minutes) : lastDurationMinutes;
            if (((Number) durationSpinner.getValue()).intValue() != target) {
                durationSpinner.setValue(target);
            }
        } else if (minutes > 0) {
            lastDurationMinutes = clampDuration(minutes);
        }
        if (subjectCombo != null && subjectId != null) {
            for (int i = 0; i < subjectCombo.getItemCount(); i++) {
                Subject candidate = subjectCombo.getItemAt(i);
                if (candidate.getId().equals(subjectId)) {
                    subjectCombo.setSelectedIndex(i);
                    break;
                }
            }
            Subject selected = (Subject) subjectCombo.getSelectedItem();
            if (selected != null) {
                lastSubjectId = selected.getId();
            }
        }
        updateDurationUi();
    }

    // ------------------------------------------------------------------ setup view

    private void buildSetupView() {
        subjectCombo = null;
        durationSpinner = null;
        chipRow = null;
        summaryLabel = null;

        Student student = context.getStudentService().getStudent();
        List<Subject> subjects = context.getSubjectService().getAll();
        List<StudySession> sessions = context.getSessionService().getAll();
        LocalDate today = LocalDate.now();

        JPanel content = UIHelper.verticalPanel();
        content.setBorder(BorderFactory.createEmptyBorder(8, 28, 28, 28));

        JPanel left = UIHelper.verticalPanel();
        left.add(row(buildSetupCard(subjects)));
        JPanel right = UIHelper.verticalPanel();
        right.add(row(buildSummaryCard(student, sessions, today)));

        content.add(new TwoColumnPanel(0.54, 16, left, right));
        content.add(Box.createVerticalStrut(16));
        content.add(row(buildRecentCard(sessions, subjects)));
        content.add(Box.createVerticalStrut(6));

        pageHost.add(UIHelper.pageScroll(content), BorderLayout.CENTER);
    }

    private JComponent buildSetupCard(List<Subject> subjects) {
        JPanel body = UIHelper.verticalPanel();
        if (subjects.isEmpty()) {
            body.add(hintBox("Add a subject before starting a focus session. Every logged session is linked to a subject.", UITheme.warning()));
            body.add(Box.createVerticalStrut(14));
            ModernButton go = new ModernButton("Go to Subjects", ModernButton.Style.PRIMARY,
                    IconFactory.icon(IconFactory.Glyph.ARROW_RIGHT, 15, Color.WHITE));
            go.addActionListener(e -> frame.navigateTo(DashboardFrame.PAGE_SUBJECTS));
            JPanel goRow = UIHelper.transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
            goRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            goRow.add(go);
            body.add(goRow);
            return card("Start a Focus Session", "Choose a subject and a duration, then start the timer",
                    IconFactory.Glyph.TIMER, UITheme.primary(), body);
        }

        subjectCombo = new JComboBox<>(subjects.toArray(new Subject[0]));
        UIHelper.styleCombo(subjectCombo);
        subjectCombo.setPreferredSize(new Dimension(220, 42));
        subjectCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        int defaultIndex = 0;
        if (lastSubjectId != null) {
            for (int i = 0; i < subjects.size(); i++) {
                if (subjects.get(i).getId().equals(lastSubjectId)) {
                    defaultIndex = i;
                    break;
                }
            }
        }
        subjectCombo.setSelectedIndex(defaultIndex);
        lastSubjectId = subjects.get(defaultIndex).getId();
        subjectCombo.addActionListener(e -> {
            Subject selected = (Subject) subjectCombo.getSelectedItem();
            if (selected != null) {
                lastSubjectId = selected.getId();
            }
            updateDurationUi();
        });
        JPanel subjectGroup = UIHelper.fieldGroup("Subject", subjectCombo);
        subjectGroup.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(subjectGroup);
        body.add(Box.createVerticalStrut(12));

        JLabel durationTitle = UIHelper.label("Duration", UITheme.font(Font.BOLD, 12f), UITheme.textMuted());
        durationTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(durationTitle);
        body.add(Box.createVerticalStrut(6));

        chipRow = UIHelper.transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
        chipRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(chipRow);
        body.add(Box.createVerticalStrut(8));

        JPanel customRow = UIHelper.transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
        customRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        customRow.add(UIHelper.label("Custom", UITheme.font(Font.PLAIN, 12f), UITheme.textMuted()));
        durationSpinner = new JSpinner(new SpinnerNumberModel(clampDuration(lastDurationMinutes), MIN_MINUTES, MAX_MINUTES, 1));
        UIHelper.styleSpinner(durationSpinner);
        durationSpinner.setPreferredSize(new Dimension(96, 38));
        durationSpinner.setToolTipText("Choose any duration from " + MIN_MINUTES + " to " + MAX_MINUTES + " minutes");
        customRow.add(durationSpinner);
        customRow.add(UIHelper.label("minutes (" + MIN_MINUTES + "\u2013" + MAX_MINUTES + ")",
                UITheme.font(Font.PLAIN, 12f), UITheme.textMuted()));
        body.add(customRow);
        body.add(Box.createVerticalStrut(7));

        summaryLabel = UIHelper.label("", UITheme.font(Font.PLAIN, 12f), UITheme.textMuted());
        summaryLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(summaryLabel);
        body.add(Box.createVerticalStrut(14));

        durationSpinner.addChangeListener(e -> updateDurationUi());
        updateDurationUi();

        ModernButton start = new ModernButton("Start Focus Session", ModernButton.Style.PRIMARY,
                IconFactory.icon(IconFactory.Glyph.PLAY, 16, Color.WHITE));
        start.setPreferredSize(new Dimension(220, 42));
        start.setToolTipText("Start counting down and log the time when the session ends");
        start.addActionListener(e -> startSession());
        JPanel startRow = UIHelper.transparent(new BorderLayout());
        startRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        startRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        startRow.add(start, BorderLayout.CENTER);
        body.add(startRow);
        body.add(Box.createVerticalStrut(10));

        JLabel tip = UIHelper.label("<html><div style='width:310px;'>You can keep the timer running while you browse "
                + "other pages. Theme and profile changes wait until the session ends.</div></html>",
                UITheme.font(Font.PLAIN, 11f), UITheme.textMuted());
        tip.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(tip);

        return card("Start a Focus Session", "Choose a subject and a duration, then start the timer",
                IconFactory.Glyph.TIMER, UITheme.primary(), body);
    }

    private void updateDurationUi() {
        if (durationSpinner == null || chipRow == null) {
            return;
        }
        int minutes = ((Number) durationSpinner.getValue()).intValue();
        lastDurationMinutes = minutes;

        chipRow.removeAll();
        for (int quick : QUICK_MINUTES) {
            boolean selected = minutes == quick;
            ModernButton chip = new ModernButton(DateTimeUtil.formatMinutes(quick),
                    selected ? ModernButton.Style.PRIMARY : ModernButton.Style.SECONDARY).compact(7, 13, 12f);
            chip.setToolTipText("Set a " + quick + "-minute session");
            chip.addActionListener(e -> durationSpinner.setValue(quick));
            chipRow.add(chip);
        }
        chipRow.revalidate();
        chipRow.repaint();

        if (summaryLabel != null) {
            Subject subject = (Subject) subjectCombo.getSelectedItem();
            String subjectName = subject == null ? "your subject" : subject.getName();
            String endTime = DateTimeUtil.formatTime(LocalDateTime.now().plusMinutes(minutes));
            summaryLabel.setText("<html><div style='width:300px;'>Focus on <b>" + UIHelper.escapeHtml(subjectName)
                    + "</b> for <b>" + minutes + " minutes</b>. If you start now, the timer ends around <b>"
                    + endTime + "</b>.</div></html>");
        }
    }

    private JComponent buildSummaryCard(Student student, List<StudySession> sessions, LocalDate today) {
        ProgressService progress = context.getProgressService();
        double todayHours = progress.getHoursOn(sessions, today);
        double weekHours = progress.getHoursThisWeek(sessions, today);
        double totalHours = progress.getTotalStudyHours(sessions);
        int todayCount = progress.countSessionsOn(sessions, today);
        int activeDays = progress.getActiveDaysLast7Days(sessions, today);

        JPanel body = UIHelper.verticalPanel();
        body.add(summaryBlock("Today", DateTimeUtil.formatHours(todayHours),
                todayCount + (todayCount == 1 ? " session" : " sessions")));
        body.add(Box.createVerticalStrut(9));
        body.add(summaryBlock("This week", DateTimeUtil.formatHours(weekHours), "Since Monday"));
        body.add(Box.createVerticalStrut(9));
        body.add(summaryBlock("All time", DateTimeUtil.formatHours(totalHours),
                sessions.size() + (sessions.size() == 1 ? " session" : " sessions") + " logged"));
        body.add(Box.createVerticalStrut(13));

        double goal = student.getDailyGoalHours();
        JPanel goalHead = UIHelper.transparent(new BorderLayout());
        goalHead.setAlignmentX(Component.LEFT_ALIGNMENT);
        goalHead.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        goalHead.add(UIHelper.label("Today's goal", UITheme.font(Font.BOLD, 12.5f), UITheme.text()), BorderLayout.WEST);
        goalHead.add(UIHelper.label(DateTimeUtil.formatHours(todayHours) + " / " + DateTimeUtil.formatHours(goal),
                UITheme.font(Font.BOLD, 12.5f), UITheme.text()), BorderLayout.EAST);
        body.add(goalHead);
        body.add(Box.createVerticalStrut(7));

        ProgressBar bar = new ProgressBar(todayHours >= goal ? UITheme.success() : UITheme.primary(), 9);
        bar.setRatio(goal <= 0 ? 0 : Math.min(1.0, todayHours / goal));
        bar.setAlignmentX(Component.LEFT_ALIGNMENT);
        bar.setPreferredSize(new Dimension(240, 9));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 9));
        body.add(bar);
        body.add(Box.createVerticalStrut(8));

        int percent = goal <= 0 ? 0 : (int) Math.min(100, Math.round(todayHours / goal * 100));
        JLabel caption = UIHelper.label(percent + "% of today's goal \u2022 active on " + activeDays
                + " of the last 7 days", UITheme.font(Font.PLAIN, 11f), UITheme.textMuted());
        caption.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(caption);

        return card("Study Summary", "Your logged focus time at a glance",
                IconFactory.Glyph.CHART, UITheme.info(), body);
    }

    private JComponent summaryBlock(String title, String value, String caption) {
        JPanel block = UIHelper.transparent(new BorderLayout(0, 2));
        block.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel line = UIHelper.transparent(new BorderLayout());
        line.add(UIHelper.label(title, UITheme.font(Font.BOLD, 12.5f), UITheme.textMuted()), BorderLayout.WEST);
        line.add(UIHelper.label(value, UITheme.font(Font.BOLD, 16f), UITheme.text()), BorderLayout.EAST);
        block.add(line, BorderLayout.NORTH);
        JPanel captionRow = UIHelper.transparent(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        captionRow.add(UIHelper.label(caption, UITheme.font(Font.PLAIN, 11f), UITheme.textMuted()));
        block.add(captionRow, BorderLayout.SOUTH);
        return block;
    }

    private JComponent buildRecentCard(List<StudySession> sessions, List<Subject> subjects) {
        Map<String, Subject> subjectById = new HashMap<>();
        for (Subject subject : subjects) {
            subjectById.put(subject.getId(), subject);
        }
        List<StudySession> sorted = new ArrayList<>(sessions);
        sorted.sort(Comparator.comparing(StudySession::getStartTime).reversed());

        JPanel body = UIHelper.verticalPanel();
        if (sorted.isEmpty()) {
            body.add(hintBox("No sessions logged yet. Start your first focus timer above and it will be saved here automatically.",
                    UITheme.info()));
        } else {
            int limit = Math.min(RECENT_LIMIT, sorted.size());
            for (int i = 0; i < limit; i++) {
                StudySession session = sorted.get(i);
                body.add(recentRow(session, subjectById.get(session.getSubjectId()), i == limit - 1));
            }
            if (sorted.size() > limit) {
                JLabel more = UIHelper.label("+" + (sorted.size() - limit) + " older session"
                        + (sorted.size() - limit == 1 ? "" : "s") + " not shown", UITheme.font(Font.PLAIN, 11f),
                        UITheme.textMuted());
                more.setAlignmentX(Component.LEFT_ALIGNMENT);
                more.setBorder(BorderFactory.createEmptyBorder(10, 2, 0, 0));
                body.add(more);
            }
        }
        return card("Recent Sessions", "Most recent first \u2022 delete a record to correct your history",
                IconFactory.Glyph.BOOKMARK, UITheme.info(), body);
    }

    private JComponent recentRow(StudySession session, Subject subject, boolean last) {
        Color accent = subject == null ? UITheme.textMuted()
                : UIHelper.fromHex(subject.getColorHex(), UITheme.primary());
        JPanel row = UIHelper.transparent(new BorderLayout(10, 0));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, last ? 0 : 1, 0, UITheme.border()),
                BorderFactory.createEmptyBorder(9, 2, 9, 2)));

        JPanel text = UIHelper.verticalPanel();
        JPanel nameLine = UIHelper.transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
        nameLine.add(UIHelper.label("\u25CF ", UITheme.font(Font.PLAIN, 12f), accent));
        nameLine.add(UIHelper.label(subject == null ? "Unknown subject" : subject.getName(),
                UITheme.font(Font.BOLD, 12.5f), UITheme.text()));
        nameLine.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(nameLine);
        text.add(Box.createVerticalStrut(2));
        JLabel when = UIHelper.label(DateTimeUtil.formatDateTime(session.getStartTime()) + " \u2022 planned "
                + DateTimeUtil.formatMinutes(session.getPlannedMinutes()), UITheme.font(Font.PLAIN, 11f),
                UITheme.textMuted());
        when.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(when);
        row.add(text, BorderLayout.CENTER);

        boolean complete = session.getDurationSeconds() >= session.getPlannedMinutes() * 60;
        RoundIconButton delete = new RoundIconButton(IconFactory.icon(IconFactory.Glyph.TRASH, 15, UITheme.danger()),
                30, "Delete study session");
        delete.addActionListener(e -> deleteSession(session));

        JPanel right = UIHelper.transparent(new FlowLayout(FlowLayout.RIGHT, 8, 3));
        right.add(UIHelper.label(DateTimeUtil.formatDurationFromSeconds(session.getDurationSeconds()),
                UITheme.font(Font.BOLD, 13.5f), UITheme.text()));
        right.add(UIHelper.label("of " + DateTimeUtil.formatMinutes(session.getPlannedMinutes()),
                UITheme.font(Font.PLAIN, 11f), UITheme.textMuted()));
        right.add(new Badge(complete ? "Complete" : "Partial", complete ? UITheme.success() : UITheme.warning()));
        right.add(delete);
        JPanel rightHolder = UIHelper.transparent(new BorderLayout());
        rightHolder.add(right, BorderLayout.CENTER);
        row.add(rightHolder, BorderLayout.EAST);
        return row;
    }

    private void deleteSession(StudySession session) {
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete this study session?\n\n" + DateTimeUtil.formatDateTime(session.getStartTime()) + " \u2022 "
                        + DateTimeUtil.formatDurationFromSeconds(session.getDurationSeconds())
                        + " studied\n\nYour progress statistics will be recalculated. This cannot be undone.",
                "Delete study session", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            context.getSessionService().delete(session.getId());
            refreshData();
            frame.notifyDataChanged();
            frame.showSuccess("Study session deleted.");
        } catch (ValidationException | DataAccessException e) {
            frame.showError("Could not delete the study session. " + e.getMessage());
            refreshData();
        }
    }

    // ------------------------------------------------------------------ timer lifecycle

    private void startSession() {
        if (active || subjectCombo == null) {
            return;
        }
        Subject subject = (Subject) subjectCombo.getSelectedItem();
        if (subject == null) {
            frame.showError("Select a subject for this study session.");
            return;
        }
        int minutes = ((Number) durationSpinner.getValue()).intValue();
        if (minutes < MIN_MINUTES || minutes > MAX_MINUTES) {
            frame.showError("Choose a duration between " + MIN_MINUTES + " and " + MAX_MINUTES + " minutes.");
            return;
        }
        activeSubjectId = subject.getId();
        activeSubjectName = subject.getName();
        activeSubjectColorHex = subject.getColorHex();
        plannedMinutes = minutes;
        plannedSeconds = minutes * 60;
        lastDurationMinutes = minutes;
        lastSubjectId = subject.getId();

        sessionStartTime = LocalDateTime.now();
        startMillis = System.currentTimeMillis();
        pausedAccumMillis = 0L;
        pauseStartMillis = 0L;
        active = true;
        paused = false;
        sessionActive = true;
        if (!tickTimer.isRunning()) {
            tickTimer.start();
        }
        refreshData();
    }

    private void togglePause() {
        if (!active) {
            return;
        }
        if (!paused) {
            pauseStartMillis = System.currentTimeMillis();
            paused = true;
            tickTimer.stop();
        } else {
            pausedAccumMillis += Math.max(0L, System.currentTimeMillis() - pauseStartMillis);
            pauseStartMillis = 0L;
            paused = false;
            tickTimer.start();
        }
        updateActiveDisplay();
    }

    private void onTick() {
        if (!active || paused) {
            return;
        }
        if (elapsedSeconds() >= plannedSeconds) {
            finishSession(plannedSeconds);
            playCompletionAlarm();
        } else {
            updateActiveDisplay();
        }
    }

    private void playCompletionAlarm() {
        MeowSound.Playback alarm = MeowSound.startLoop(
                () -> frame.showError("Could not play the focus-session meow. Check your audio output."));
        try {
            JOptionPane.showMessageDialog(frame,
                    "Your focus timer has ended. Dismiss this message to stop the meow.",
                    "Focus session complete", JOptionPane.INFORMATION_MESSAGE);
        } finally {
            alarm.stop();
        }
    }

    private long elapsedMillis() {
        if (!active) {
            return 0L;
        }
        long now = System.currentTimeMillis();
        long pausedTime = pausedAccumMillis + (paused ? Math.max(0L, now - pauseStartMillis) : 0L);
        return Math.max(0L, now - startMillis - pausedTime);
    }

    private int elapsedSeconds() {
        return (int) Math.min(plannedSeconds, elapsedMillis() / 1000L);
    }

    private void stopEarly() {
        if (!active) {
            return;
        }
        int elapsed = elapsedSeconds();
        if (elapsed < 60) {
            String detail = elapsed == 0 ? "less than a second" : elapsed + (elapsed == 1 ? " second" : " seconds");
            int choice = JOptionPane.showConfirmDialog(this,
                    "You have only studied for " + detail + ".\nStop and discard this session without saving it?",
                    "Discard session", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice == JOptionPane.YES_OPTION) {
                tickTimer.stop();
                clearActive();
                refreshData();
                frame.showInfo("Session discarded. No study time was recorded.");
            }
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Stop now and save " + DateTimeUtil.formatDurationFromSeconds(elapsed) + " of study time for "
                        + activeSubjectName + "?\n\nYou can keep going to reach the full " + plannedMinutes + " minutes.",
                "Stop session early", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            finishSession(elapsed);
        }
    }

    private void finishSession(int recordedSeconds) {
        if (!active) {
            return;
        }
        tickTimer.stop();
        LocalDateTime end = LocalDateTime.now();
        try {
            StudySession session = new StudySession(IdGenerator.nextId("SES"), activeSubjectId, sessionStartTime,
                    end, plannedMinutes, recordedSeconds, end);
            context.getSessionService().add(session);
            String subjectName = activeSubjectName;
            clearActive();
            refreshData();
            frame.notifyDataChanged();
            frame.showSuccess("Session saved: " + DateTimeUtil.formatDurationFromSeconds(recordedSeconds)
                    + " of " + subjectName + ".");
        } catch (ValidationException | DataAccessException e) {
            // Keep the session alive in a paused state so the user can retry or stop later.
            if (!paused) {
                pauseStartMillis = System.currentTimeMillis();
                paused = true;
            }
            frame.showError("Could not save the study session. " + e.getMessage());
            refreshData();
        }
    }

    private void clearActive() {
        tickTimer.stop();
        active = false;
        paused = false;
        sessionActive = false;
        activeSubjectId = null;
        activeSubjectName = null;
        activeSubjectColorHex = null;
        plannedMinutes = 0;
        plannedSeconds = 0;
        sessionStartTime = null;
        startMillis = 0L;
        pausedAccumMillis = 0L;
        pauseStartMillis = 0L;
        timerRing = null;
        pauseResumeButton = null;
    }

    // ------------------------------------------------------------------ active view

    private void buildActiveView() {
        Color accent = UIHelper.fromHex(activeSubjectColorHex, UITheme.primary());

        RoundedPanel card = new RoundedPanel(22, UITheme.surface(), UITheme.border(), true);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(BorderFactory.createEmptyBorder(24, 30, 20, 30));

        JPanel header = UIHelper.verticalPanel();
        JLabel eyebrow = UIHelper.label("FOCUS SESSION", UITheme.font(Font.BOLD, 10.5f), UITheme.primary());
        eyebrow.setAlignmentX(Component.CENTER_ALIGNMENT);
        eyebrow.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel subjectLabel = UIHelper.label(activeSubjectName, UITheme.font(Font.BOLD, 20f), UITheme.text());
        subjectLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        subjectLabel.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel meta = UIHelper.label(plannedMinutes + "-minute session \u2022 started "
                + DateTimeUtil.formatTime(sessionStartTime), UITheme.font(Font.PLAIN, 12f), UITheme.textMuted());
        meta.setAlignmentX(Component.CENTER_ALIGNMENT);
        meta.setHorizontalAlignment(SwingConstants.CENTER);
        header.add(eyebrow);
        header.add(Box.createVerticalStrut(6));
        header.add(subjectLabel);
        header.add(Box.createVerticalStrut(4));
        header.add(meta);
        card.add(header, BorderLayout.NORTH);

        timerRing = new TimerRing();
        JPanel ringHolder = new JPanel(new GridBagLayout());
        ringHolder.setOpaque(false);
        ringHolder.add(timerRing);
        card.add(ringHolder, BorderLayout.CENTER);

        pauseResumeButton = new ModernButton("Pause", ModernButton.Style.SECONDARY,
                IconFactory.icon(IconFactory.Glyph.PAUSE, 15, UITheme.primary()));
        pauseResumeButton.setPreferredSize(new Dimension(132, 42));
        pauseResumeButton.setToolTipText("Pause or resume the timer");
        pauseResumeButton.addActionListener(e -> togglePause());

        ModernButton stopButton = new ModernButton("Stop Early", ModernButton.Style.DANGER,
                IconFactory.icon(IconFactory.Glyph.STOP, 14, Color.WHITE));
        stopButton.setPreferredSize(new Dimension(142, 42));
        stopButton.setToolTipText("Stop the timer now");
        stopButton.addActionListener(e -> stopEarly());

        JPanel buttonRow = UIHelper.transparent(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttonRow.add(pauseResumeButton);
        buttonRow.add(stopButton);
        JLabel note = UIHelper.label("You can visit other pages while the timer keeps running.",
                UITheme.font(Font.PLAIN, 11f), UITheme.textMuted());
        note.setAlignmentX(Component.CENTER_ALIGNMENT);
        note.setHorizontalAlignment(SwingConstants.CENTER);
        JPanel south = UIHelper.verticalPanel();
        south.add(buttonRow);
        south.add(Box.createVerticalStrut(9));
        south.add(note);
        card.add(south, BorderLayout.SOUTH);

        card.setPreferredSize(new Dimension(600, 500));
        card.setMaximumSize(new Dimension(600, 500));

        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(BorderFactory.createEmptyBorder(8, 28, 24, 28));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.fill = GridBagConstraints.NONE;
        wrapper.add(card, gbc);

        pageHost.add(UIHelper.pageScroll(wrapper), BorderLayout.CENTER);
        updateActiveDisplay();
        // Re-apply the subject accent to the ring now that the active view exists.
        if (timerRing != null) {
            timerRing.setAccent(accent);
        }
    }

    private void updateActiveDisplay() {
        if (timerRing == null) {
            return;
        }
        int elapsed = elapsedSeconds();
        int remaining = Math.max(0, plannedSeconds - elapsed);
        double ratio = plannedSeconds <= 0 ? 0.0 : Math.min(1.0, elapsed / (double) plannedSeconds);
        Color accent = UIHelper.fromHex(activeSubjectColorHex, UITheme.primary());
        Color ringColor = paused ? UITheme.warning() : accent;
        String subtitle = paused ? "Paused \u2014 resume when ready" : "Focusing on " + ellipsize(activeSubjectName, 22);
        timerRing.setState(ratio, DateTimeUtil.formatClock(remaining), subtitle, ringColor, accent);
        if (pauseResumeButton != null) {
            pauseResumeButton.setText(paused ? "Resume" : "Pause");
            pauseResumeButton.setIcon(IconFactory.icon(paused ? IconFactory.Glyph.PLAY : IconFactory.Glyph.PAUSE,
                    15, UITheme.primary()));
        }
    }

    // ------------------------------------------------------------------ building blocks

    private RoundedPanel card(String title, String subtitle, IconFactory.Glyph glyph, Color accent, JComponent body) {
        RoundedPanel card = new RoundedPanel(18, UITheme.surface(), UITheme.border(), true);
        card.setLayout(new BorderLayout(0, 13));
        card.setBorder(BorderFactory.createEmptyBorder(17, 18, 17, 18));

        JPanel titles = UIHelper.verticalPanel();
        titles.add(UIHelper.label(title, UITheme.font(Font.BOLD, 15f), UITheme.text()));
        titles.add(Box.createVerticalStrut(3));
        titles.add(UIHelper.label(subtitle, UITheme.font(Font.PLAIN, 11.5f), UITheme.textMuted()));
        JPanel header = UIHelper.transparent(new BorderLayout(8, 0));
        header.add(titles, BorderLayout.CENTER);
        if (glyph != null) {
            RoundedPanel tile = new RoundedPanel(11, UIHelper.softTint(accent));
            tile.setLayout(new BorderLayout());
            tile.setPreferredSize(new Dimension(34, 34));
            tile.add(new JLabel(IconFactory.icon(glyph, 17, accent)), BorderLayout.CENTER);
            JPanel holder = UIHelper.transparent(new FlowLayout(FlowLayout.RIGHT, 0, 3));
            holder.add(tile);
            header.add(holder, BorderLayout.EAST);
        }
        card.add(header, BorderLayout.NORTH);
        if (body != null) {
            card.add(body, BorderLayout.CENTER);
        }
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
        JLabel text = UIHelper.label("<html><div style='width:220px;'>" + UIHelper.escapeHtml(message) + "</div></html>",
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

    private static int clampDuration(int minutes) {
        return Math.max(MIN_MINUTES, Math.min(MAX_MINUTES, minutes));
    }

    private static String ellipsize(String text, int max) {
        if (text == null) {
            return "";
        }
        if (text.length() <= max) {
            return text;
        }
        return text.substring(0, Math.max(1, max - 1)).trim() + "\u2026";
    }

    /**
     * Circular countdown ring with the remaining time and a state caption painted in its center.
     */
    private static final class TimerRing extends JComponent {
        private double progress;
        private String timeText = "00:00";
        private String subtitle = "";
        private Color accent = UITheme.primary();
        private Color trackAccent = UITheme.primary();

        TimerRing() {
            setOpaque(false);
            setPreferredSize(new Dimension(266, 266));
            setMinimumSize(new Dimension(220, 220));
        }

        void setAccent(Color accent) {
            this.accent = accent == null ? UITheme.primary() : accent;
            repaint();
        }

        void setState(double progress, String timeText, String subtitle, Color accent, Color trackAccent) {
            this.progress = Math.max(0.0, Math.min(1.0, progress));
            this.timeText = timeText == null ? "" : timeText;
            this.subtitle = subtitle == null ? "" : subtitle;
            this.accent = accent == null ? UITheme.primary() : accent;
            this.trackAccent = trackAccent == null ? UITheme.primary() : trackAccent;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            int size = Math.min(width, height) - 24;
            if (size <= 30) {
                g2.dispose();
                return;
            }
            float stroke = Math.max(14f, size * 0.085f);
            double arcSize = size - stroke;
            double x = (width - arcSize) / 2.0;
            double y = (height - arcSize) / 2.0;

            g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(UITheme.track());
            g2.draw(new Arc2D.Double(x, y, arcSize, arcSize, 0, 360, Arc2D.OPEN));
            if (progress > 0.001) {
                g2.setPaint(new GradientPaint((float) x, (float) y, accent, (float) (x + arcSize),
                        (float) (y + arcSize), UIHelper.mix(accent, UITheme.accent(), 0.45)));
                g2.draw(new Arc2D.Double(x, y, arcSize, arcSize, 90, -360.0 * progress, Arc2D.OPEN));
            }

            int centerY = height / 2;
            String caption = "REMAINING";
            Font captionFont = UITheme.font(Font.BOLD, 10.5f);
            g2.setFont(captionFont);
            g2.setColor(UITheme.textMuted());
            FontMetrics captionMetrics = g2.getFontMetrics();
            g2.drawString(caption, (width - captionMetrics.stringWidth(caption)) / 2,
                    centerY - (int) (size * 0.17));

            Font timeFont = UITheme.font(Font.BOLD, Math.max(34f, size * 0.21f));
            g2.setFont(timeFont);
            g2.setColor(UITheme.text());
            FontMetrics timeMetrics = g2.getFontMetrics();
            g2.drawString(timeText, (width - timeMetrics.stringWidth(timeText)) / 2,
                    centerY + timeMetrics.getAscent() / 2 + 2);

            Font subtitleFont = UITheme.font(Font.PLAIN, 11.5f);
            g2.setFont(subtitleFont);
            g2.setColor(UITheme.textMuted());
            FontMetrics subtitleMetrics = g2.getFontMetrics();
            g2.drawString(subtitle, (width - subtitleMetrics.stringWidth(subtitle)) / 2,
                    centerY + (int) (size * 0.19));
            g2.dispose();
        }
    }
}
