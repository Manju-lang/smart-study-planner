package smartstudyplanner.ui;

import smartstudyplanner.model.Priority;
import smartstudyplanner.model.Student;
import smartstudyplanner.model.StudySession;
import smartstudyplanner.model.StudyTask;
import smartstudyplanner.model.Subject;
import smartstudyplanner.service.PlannerContext;
import smartstudyplanner.service.ProgressService;
import smartstudyplanner.ui.dialogs.SubjectDialog;
import smartstudyplanner.util.DataAccessException;
import smartstudyplanner.util.DateTimeUtil;
import smartstudyplanner.util.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Subject management page: searchable, filterable card grid with add, edit and guarded cascade delete.
 */
public class SubjectPanel extends AppPanel {
    private static final String ALL_PRIORITIES = "All priorities";

    private final JPanel cardsHost;
    private final JLabel countLabel;
    private final RoundedTextField searchField;
    private final JComboBox<String> priorityFilter;
    private final JPanel content;

    public SubjectPanel(PlannerContext context, DashboardFrame frame) {
        super(context, frame);

        content = UIHelper.verticalPanel();
        content.setBorder(BorderFactory.createEmptyBorder(8, 28, 28, 28));

        searchField = new RoundedTextField(22).withPlaceholder("Search subjects by name or description...");
        searchField.setPreferredSize(new Dimension(330, 40));
        searchField.getAccessibleContext().setAccessibleName("Search subjects");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                rebuildList();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                rebuildList();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                rebuildList();
            }
        });

        priorityFilter = new JComboBox<>(new String[]{ALL_PRIORITIES, Priority.HIGH.getLabel(),
                Priority.MEDIUM.getLabel(), Priority.LOW.getLabel()});
        UIHelper.styleCombo(priorityFilter);
        priorityFilter.setPreferredSize(new Dimension(170, 40));
        priorityFilter.setToolTipText("Filter subjects by priority");
        priorityFilter.addActionListener(e -> rebuildList());

        ModernButton addButton = new ModernButton("Add Subject", ModernButton.Style.PRIMARY,
                IconFactory.icon(IconFactory.Glyph.PLUS, 16, Color.WHITE));
        addButton.addActionListener(e -> addSubject());

        JPanel filters = UIHelper.transparent(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filters.add(searchField);
        filters.add(priorityFilter);

        JPanel toolbar = UIHelper.transparent(new BorderLayout(12, 0));
        toolbar.add(filters, BorderLayout.WEST);
        toolbar.add(addButton, BorderLayout.EAST);

        countLabel = UIHelper.label("", UITheme.font(Font.PLAIN, 12f), UITheme.textMuted());

        cardsHost = UIHelper.transparent(new BorderLayout());

        JPanel top = UIHelper.verticalPanel();
        top.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel toolbarHolder = UIHelper.transparent(new BorderLayout());
        toolbarHolder.add(toolbar, BorderLayout.CENTER);
        toolbarHolder.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(toolbarHolder);
        top.add(Box.createVerticalStrut(12));
        countLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(countLabel);
        top.add(Box.createVerticalStrut(10));

        JPanel topHolder = UIHelper.transparent(new BorderLayout());
        topHolder.add(top, BorderLayout.CENTER);
        topHolder.setMaximumSize(new Dimension(Integer.MAX_VALUE, top.getPreferredSize().height));
        topHolder.setAlignmentX(Component.LEFT_ALIGNMENT);

        cardsHost.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(topHolder);
        content.add(cardsHost);
        add(UIHelper.pageScroll(content), BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        rebuildList();
    }

    private void rebuildList() {
        if (cardsHost == null) {
            return;
        }
        List<Subject> subjects = context.getSubjectService().getAll();
        List<StudyTask> tasks = context.getTaskService().getAll();
        List<StudySession> sessions = context.getSessionService().getAll();
        LocalDate today = LocalDate.now();

        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ENGLISH);
        Object selectedPriority = priorityFilter.getSelectedItem();
        boolean priorityFiltered = selectedPriority != null && !ALL_PRIORITIES.equals(selectedPriority);

        List<Subject> visible = new ArrayList<>();
        for (Subject subject : subjects) {
            boolean matchesQuery = query.isEmpty()
                    || subject.getName().toLowerCase(Locale.ENGLISH).contains(query)
                    || subject.getDescription().toLowerCase(Locale.ENGLISH).contains(query);
            boolean matchesPriority = !priorityFiltered
                    || subject.getPriority().getLabel().equals(selectedPriority);
            if (matchesQuery && matchesPriority) {
                visible.add(subject);
            }
        }

        if (subjects.isEmpty()) {
            countLabel.setText("No subjects yet");
        } else if (visible.size() == subjects.size()) {
            countLabel.setText(subjects.size() + (subjects.size() == 1 ? " subject" : " subjects"));
        } else {
            countLabel.setText("Showing " + visible.size() + " of " + subjects.size() + " subjects");
        }

        cardsHost.removeAll();
        if (subjects.isEmpty()) {
            cardsHost.add(buildEmptyState("No subjects yet",
                    "Add your first subject to start organising tasks, targets and study sessions.", true), BorderLayout.CENTER);
        } else if (visible.isEmpty()) {
            cardsHost.add(buildEmptyState("No subjects match your filters",
                    "Try a different search term or choose another priority.", false), BorderLayout.CENTER);
        } else {
            int rows = (int) Math.ceil(visible.size() / 2.0);
            JPanel grid = UIHelper.transparent(new GridLayout(rows, 2, 16, 16));
            for (Subject subject : visible) {
                grid.add(subjectCard(subject, tasks, sessions, today));
            }
            cardsHost.add(grid, BorderLayout.CENTER);
        }
        cardsHost.revalidate();
        cardsHost.repaint();
        content.revalidate();
        content.repaint();
    }

    private JComponent buildEmptyState(String title, String message, boolean noSubjects) {
        RoundedPanel wrapper = new RoundedPanel(18, UITheme.surface(), UITheme.border(), true);
        wrapper.setLayout(new BorderLayout());
        wrapper.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JPanel holder = UIHelper.verticalPanel();
        holder.add(Box.createVerticalGlue());
        JPanel state = UIHelper.emptyState(noSubjects ? IconFactory.Glyph.BOOK : IconFactory.Glyph.SEARCH,
                title, message, UITheme.primary());
        state.setAlignmentX(Component.CENTER_ALIGNMENT);
        holder.add(state);
        holder.add(Box.createVerticalGlue());
        wrapper.add(holder, BorderLayout.CENTER);

        JPanel south = UIHelper.transparent(new FlowLayout(FlowLayout.CENTER, 10, 0));
        if (noSubjects) {
            ModernButton add = new ModernButton("Add your first subject", ModernButton.Style.PRIMARY,
                    IconFactory.icon(IconFactory.Glyph.PLUS, 15, Color.WHITE));
            add.addActionListener(e -> addSubject());
            south.add(add);
        } else {
            ModernButton clear = new ModernButton("Clear filters", ModernButton.Style.SOFT);
            clear.addActionListener(e -> clearFilters());
            south.add(clear);
        }
        wrapper.add(south, BorderLayout.SOUTH);
        wrapper.setPreferredSize(new Dimension(600, 340));
        return wrapper;
    }

    private void clearFilters() {
        searchField.setText("");
        priorityFilter.setSelectedIndex(0);
    }

    private JComponent subjectCard(Subject subject, List<StudyTask> allTasks, List<StudySession> allSessions,
                                   LocalDate today) {
        ProgressService progress = context.getProgressService();
        Color accent = UIHelper.fromHex(subject.getColorHex(), UITheme.primary());

        RoundedPanel card = new RoundedPanel(18, UITheme.surface(), UITheme.border(), true);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        // Header: icon tile, name + priority badge, edit/delete actions.
        JPanel header = UIHelper.transparent(new BorderLayout(10, 0));
        RoundedPanel tile = new RoundedPanel(12, UIHelper.softTint(accent));
        tile.setLayout(new BorderLayout());
        tile.setPreferredSize(new Dimension(40, 40));
        tile.add(new JLabel(IconFactory.icon(IconFactory.Glyph.BOOK, 19, accent)), BorderLayout.CENTER);
        JPanel tileHolder = UIHelper.transparent(new BorderLayout());
        tileHolder.setPreferredSize(new Dimension(40, 40));
        tileHolder.add(tile, BorderLayout.NORTH);
        header.add(tileHolder, BorderLayout.WEST);

        JPanel titles = UIHelper.verticalPanel();
        JLabel name = UIHelper.label("<html><div style='width:180px;'>" + UIHelper.escapeHtml(subject.getName())
                + "</div></html>", UITheme.font(Font.BOLD, 15f), UITheme.text());
        name.setToolTipText(subject.getName());
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        titles.add(name);
        titles.add(Box.createVerticalStrut(4));
        JPanel badges = UIHelper.transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
        badges.setAlignmentX(Component.LEFT_ALIGNMENT);
        badges.add(new Badge(subject.getPriority().getLabel() + " priority",
                StatusStyle.priorityColor(subject.getPriority())));
        titles.add(badges);
        header.add(titles, BorderLayout.CENTER);

        RoundIconButton edit = new RoundIconButton(IconFactory.icon(IconFactory.Glyph.EDIT, 16, UITheme.primary()),
                32, "Edit " + subject.getName());
        edit.addActionListener(e -> editSubject(subject));
        RoundIconButton delete = new RoundIconButton(IconFactory.icon(IconFactory.Glyph.TRASH, 16, UITheme.danger()),
                32, "Delete " + subject.getName());
        delete.addActionListener(e -> deleteSubject(subject));
        JPanel actions = UIHelper.transparent(new FlowLayout(FlowLayout.RIGHT, 2, 2));
        actions.add(edit);
        actions.add(delete);
        JPanel actionHolder = UIHelper.transparent(new BorderLayout());
        actionHolder.add(actions, BorderLayout.NORTH);
        header.add(actionHolder, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        // Body: description, weekly target usage, task completion and open-task summary.
        JPanel body = UIHelper.verticalPanel();
        String description = subject.getDescription() == null || subject.getDescription().isBlank()
                ? "No description added." : subject.getDescription();
        JLabel desc = UIHelper.label("<html><div style='width:285px;'>" + UIHelper.escapeHtml(description)
                + "</div></html>", UITheme.font(Font.PLAIN, 12f), UITheme.textMuted());
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(desc);
        body.add(Box.createVerticalStrut(12));

        double actualHours = progress.getHoursForSubjectInLast7Days(allSessions, subject.getId(), today);
        double targetHours = subject.getWeeklyStudyHours();
        body.add(metricHeader("Weekly study (last 7 days)",
                DateTimeUtil.formatHours(actualHours) + " / " + DateTimeUtil.formatHours(targetHours)));
        body.add(Box.createVerticalStrut(6));
        ProgressBar weeklyBar = new ProgressBar(accent, 8);
        weeklyBar.setRatio(targetHours <= 0 ? 0 : actualHours / targetHours);
        weeklyBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        weeklyBar.setPreferredSize(new Dimension(240, 8));
        weeklyBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));
        body.add(weeklyBar);
        body.add(Box.createVerticalStrut(11));

        int totalTasks = 0;
        int completedTasks = 0;
        int openOverdue = 0;
        for (StudyTask task : allTasks) {
            if (!task.getSubjectId().equals(subject.getId())) {
                continue;
            }
            totalTasks++;
            if (task.getStatus().isCompleted()) {
                completedTasks++;
            } else if (task.getDeadline().isBefore(today)) {
                openOverdue++;
            }
        }
        body.add(metricHeader("Task completion", completedTasks + " / " + totalTasks + " done"));
        body.add(Box.createVerticalStrut(6));
        ProgressBar taskBar = new ProgressBar(UITheme.success(), 8);
        taskBar.setRatio(totalTasks == 0 ? 0 : (double) completedTasks / totalTasks);
        taskBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        taskBar.setPreferredSize(new Dimension(240, 8));
        taskBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));
        body.add(taskBar);
        body.add(Box.createVerticalStrut(11));

        int openTasks = totalTasks - completedTasks;
        String openSummary = openTasks == 0
                ? (totalTasks == 0 ? "No tasks yet for this subject" : "All tasks completed")
                : openTasks + (openTasks == 1 ? " open task" : " open tasks");
        if (openOverdue > 0) {
            openSummary += " \u2022 " + openOverdue + " overdue";
        }
        JPanel footer = UIHelper.transparent(new BorderLayout(8, 0));
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel summaryLabel = UIHelper.label(openSummary, UITheme.font(Font.PLAIN, 11.5f),
                openOverdue > 0 ? UITheme.danger() : UITheme.textMuted());
        footer.add(summaryLabel, BorderLayout.WEST);
        footer.add(UIHelper.label("Created " + DateTimeUtil.formatShortDate(subject.getCreatedAt().toLocalDate()),
                UITheme.font(Font.PLAIN, 11f), UITheme.textMuted()), BorderLayout.EAST);
        footer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
        body.add(footer);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JComponent metricHeader(String title, String value) {
        JPanel row = UIHelper.transparent(new BorderLayout(8, 0));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
        row.add(UIHelper.label(title, UITheme.font(Font.PLAIN, 11.5f), UITheme.textMuted()), BorderLayout.WEST);
        row.add(UIHelper.label(value, UITheme.font(Font.BOLD, 11.5f), UITheme.text()), BorderLayout.EAST);
        return row;
    }

    // ------------------------------------------------------------------ actions

    private void addSubject() {
        Window owner = window();
        if (SubjectDialog.open(owner, context, null)) {
            refreshData();
            frame.notifyDataChanged();
            frame.showSuccess("Subject added.");
        }
    }

    private void editSubject(Subject subject) {
        if (SubjectDialog.open(window(), context, subject)) {
            refreshData();
            frame.notifyDataChanged();
            frame.showSuccess("Subject updated.");
        }
    }

    private void deleteSubject(Subject subject) {
        if (StudySessionPanel.isSessionActive()) {
            frame.showInfo("Finish or stop the active study session before deleting a subject.");
            return;
        }
        int taskCount = context.getTaskService().getBySubject(subject.getId()).size();
        int sessionCount = 0;
        for (StudySession session : context.getSessionService().getAll()) {
            if (session.getSubjectId().equals(subject.getId())) {
                sessionCount++;
            }
        }
        StringBuilder message = new StringBuilder();
        message.append("Delete \"").append(subject.getName()).append("\"?\n\n");
        if (taskCount > 0 || sessionCount > 0) {
            message.append("This will also permanently remove:\n");
            if (taskCount > 0) {
                message.append("  \u2022 ").append(taskCount).append(taskCount == 1 ? " task" : " tasks").append("\n");
            }
            if (sessionCount > 0) {
                message.append("  \u2022 ").append(sessionCount)
                        .append(sessionCount == 1 ? " study session" : " study sessions").append("\n");
            }
            message.append("\n");
        }
        message.append("This action cannot be undone.");

        int choice = JOptionPane.showConfirmDialog(this, message.toString(), "Delete subject",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            context.deleteSubjectCascade(subject.getId());
            refreshData();
            frame.notifyDataChanged();
            frame.showSuccess("Subject \"" + subject.getName() + "\" was deleted.");
        } catch (ValidationException | DataAccessException e) {
            frame.showError("Could not delete subject. " + e.getMessage());
            rebuildList();
        }
    }
}
