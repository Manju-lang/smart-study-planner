package smartstudyplanner.ui;

import smartstudyplanner.model.Priority;
import smartstudyplanner.model.StudyTask;
import smartstudyplanner.model.Subject;
import smartstudyplanner.model.TaskStatus;
import smartstudyplanner.service.PlannerContext;
import smartstudyplanner.ui.dialogs.TaskDialog;
import smartstudyplanner.util.DataAccessException;
import smartstudyplanner.util.DateTimeUtil;
import smartstudyplanner.util.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Task and assignment manager: searchable, filterable and sortable table with inline row actions.
 */
public class TaskPanel extends AppPanel {
    private static final String ALL_STATUSES = "All statuses";
    private static final String ALL_SUBJECTS = "All subjects";
    private static final String ALL_PRIORITIES = "All priorities";
    private static final int ACTIONS_COLUMN = 5;

    private final JPanel tableHost;
    private final JLabel countLabel;
    private final RoundedTextField searchField;
    private final JComboBox<String> statusFilter;
    private final JComboBox<String> subjectFilter;
    private final JComboBox<String> priorityFilter;

    private boolean updatingFilters;
    private ActionsRenderer actionsRenderer;

    public TaskPanel(PlannerContext context, DashboardFrame frame) {
        super(context, frame);

        searchField = new RoundedTextField(16).withPlaceholder("Search tasks...");
        searchField.setPreferredSize(new Dimension(185, 40));
        searchField.getAccessibleContext().setAccessibleName("Search tasks");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                filterChanged();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filterChanged();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filterChanged();
            }
        });

        statusFilter = new JComboBox<>(new String[]{ALL_STATUSES, TaskStatus.PENDING.getLabel(),
                TaskStatus.IN_PROGRESS.getLabel(), TaskStatus.COMPLETED.getLabel()});
        UIHelper.styleCombo(statusFilter);
        statusFilter.setPreferredSize(new Dimension(122, 40));
        statusFilter.setToolTipText("Filter by task status");
        statusFilter.addActionListener(e -> filterChanged());

        subjectFilter = new JComboBox<>(new String[]{ALL_SUBJECTS});
        UIHelper.styleCombo(subjectFilter);
        subjectFilter.setPreferredSize(new Dimension(162, 40));
        subjectFilter.setToolTipText("Filter by subject");
        subjectFilter.addActionListener(e -> filterChanged());

        priorityFilter = new JComboBox<>(new String[]{ALL_PRIORITIES, Priority.HIGH.getLabel(),
                Priority.MEDIUM.getLabel(), Priority.LOW.getLabel()});
        UIHelper.styleCombo(priorityFilter);
        priorityFilter.setPreferredSize(new Dimension(140, 40));
        priorityFilter.setToolTipText("Filter by priority");
        priorityFilter.addActionListener(e -> filterChanged());

        ModernButton addButton = new ModernButton("Add Task", ModernButton.Style.PRIMARY,
                IconFactory.icon(IconFactory.Glyph.PLUS, 16, Color.WHITE));
        addButton.addActionListener(e -> addTask());

        JPanel filters = UIHelper.transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.add(searchField);
        filters.add(statusFilter);
        filters.add(subjectFilter);
        filters.add(priorityFilter);

        JPanel toolbar = UIHelper.transparent(new BorderLayout(10, 0));
        toolbar.add(filters, BorderLayout.WEST);
        toolbar.add(addButton, BorderLayout.EAST);

        countLabel = UIHelper.label("", UITheme.font(Font.PLAIN, 12f), UITheme.textMuted());

        JPanel top = UIHelper.verticalPanel();
        top.setBorder(BorderFactory.createEmptyBorder(8, 28, 10, 28));
        JPanel toolbarHolder = UIHelper.transparent(new BorderLayout());
        toolbarHolder.add(toolbar, BorderLayout.CENTER);
        toolbarHolder.setAlignmentX(Component.LEFT_ALIGNMENT);
        toolbarHolder.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        top.add(toolbarHolder);
        top.add(Box.createVerticalStrut(10));
        countLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(countLabel);

        tableHost = UIHelper.transparent(new BorderLayout());
        tableHost.setBorder(BorderFactory.createEmptyBorder(0, 28, 24, 28));

        add(top, BorderLayout.NORTH);
        add(tableHost, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        reloadSubjectFilter();
        rebuildTable();
    }

    private void filterChanged() {
        if (!updatingFilters) {
            rebuildTable();
        }
    }

    private void reloadSubjectFilter() {
        String previous = (String) subjectFilter.getSelectedItem();
        updatingFilters = true;
        subjectFilter.removeAllItems();
        subjectFilter.addItem(ALL_SUBJECTS);
        for (Subject subject : context.getSubjectService().getAll()) {
            subjectFilter.addItem(subject.getName());
        }
        if (previous != null) {
            for (int i = 0; i < subjectFilter.getItemCount(); i++) {
                if (previous.equals(subjectFilter.getItemAt(i))) {
                    subjectFilter.setSelectedIndex(i);
                    break;
                }
            }
        }
        updatingFilters = false;
    }

    private void rebuildTable() {
        List<Subject> subjects = context.getSubjectService().getAll();
        List<StudyTask> allTasks = context.getTaskService().getAll();
        LocalDate today = LocalDate.now();

        Map<String, Subject> subjectById = new LinkedHashMap<>();
        for (Subject subject : subjects) {
            subjectById.put(subject.getId(), subject);
        }

        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ENGLISH);
        Object selectedStatus = statusFilter.getSelectedItem();
        Object selectedSubject = subjectFilter.getSelectedItem();
        Object selectedPriority = priorityFilter.getSelectedItem();
        boolean hasActiveFilters = !query.isEmpty()
                || (selectedStatus != null && !ALL_STATUSES.equals(selectedStatus))
                || (selectedSubject != null && !ALL_SUBJECTS.equals(selectedSubject))
                || (selectedPriority != null && !ALL_PRIORITIES.equals(selectedPriority));

        List<StudyTask> visible = new ArrayList<>();
        for (StudyTask task : allTasks) {
            Subject subject = subjectById.get(task.getSubjectId());
            String subjectName = subject == null ? "" : subject.getName();
            boolean matchesQuery = query.isEmpty()
                    || task.getTitle().toLowerCase(Locale.ENGLISH).contains(query)
                    || task.getDescription().toLowerCase(Locale.ENGLISH).contains(query)
                    || subjectName.toLowerCase(Locale.ENGLISH).contains(query);
            boolean matchesStatus = selectedStatus == null || ALL_STATUSES.equals(selectedStatus)
                    || task.getStatus().getLabel().equals(selectedStatus);
            boolean matchesSubject = selectedSubject == null || ALL_SUBJECTS.equals(selectedSubject)
                    || subjectName.equals(selectedSubject);
            boolean matchesPriority = selectedPriority == null || ALL_PRIORITIES.equals(selectedPriority)
                    || task.getPriority().getLabel().equals(selectedPriority);
            if (matchesQuery && matchesStatus && matchesSubject && matchesPriority) {
                visible.add(task);
            }
        }
        visible.sort(Comparator.comparing((StudyTask task) -> task.getStatus().isCompleted())
                .thenComparing(StudyTask::getDeadline)
                .thenComparing(Comparator.comparingInt(StudyTask::getPriorityWeight).reversed())
                .thenComparing(StudyTask::getTitle, String.CASE_INSENSITIVE_ORDER));

        if (allTasks.isEmpty()) {
            countLabel.setText("No tasks yet");
        } else if (visible.size() == allTasks.size()) {
            countLabel.setText(allTasks.size() + (allTasks.size() == 1 ? " task" : " tasks"));
        } else {
            countLabel.setText("Showing " + visible.size() + " of " + allTasks.size() + " tasks");
        }

        tableHost.removeAll();
        if (visible.isEmpty()) {
            tableHost.add(buildEmptyState(subjects.isEmpty(), allTasks.isEmpty()), BorderLayout.CENTER);
        } else {
            tableHost.add(buildTableCard(visible, subjectById), BorderLayout.CENTER);
        }
        tableHost.revalidate();
        tableHost.repaint();
    }

    private JComponent buildTableCard(List<StudyTask> visible, Map<String, Subject> subjectById) {
        TaskTableModel model = new TaskTableModel(visible, subjectById);
        JTable table = new JTable(model) {
            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                Component component = super.prepareRenderer(renderer, row, column);
                if (!isRowSelected(row)) {
                    component.setBackground(row % 2 == 0 ? UITheme.surface()
                            : UIHelper.mix(UITheme.surfaceAlt(), UITheme.surface(), 0.5));
                    component.setForeground(UITheme.text());
                } else {
                    component.setBackground(getSelectionBackground());
                    component.setForeground(getSelectionForeground());
                }
                return component;
            }
        };
        UIHelper.styleTable(table);
        table.setRowHeight(54);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
        table.getAccessibleContext().setAccessibleName("Tasks table");

        TaskTitleRenderer titleRenderer = new TaskTitleRenderer(model);
        TextCellRenderer subjectRenderer = new TextCellRenderer();
        BadgeCellRenderer badgeRenderer = new BadgeCellRenderer();
        DeadlineCellRenderer deadlineRenderer = new DeadlineCellRenderer(model);
        actionsRenderer = new ActionsRenderer();

        TableColumnModel columns = table.getColumnModel();
        columns.getColumn(0).setCellRenderer(titleRenderer);
        columns.getColumn(1).setCellRenderer(subjectRenderer);
        columns.getColumn(2).setCellRenderer(badgeRenderer);
        columns.getColumn(3).setCellRenderer(deadlineRenderer);
        columns.getColumn(4).setCellRenderer(badgeRenderer);
        columns.getColumn(ACTIONS_COLUMN).setCellRenderer(actionsRenderer);

        int[] widths = {250, 128, 96, 118, 118, 112};
        int[] minimums = {170, 84, 82, 96, 94, 112};
        for (int i = 0; i < widths.length; i++) {
            columns.getColumn(i).setPreferredWidth(widths[i]);
            columns.getColumn(i).setMinWidth(minimums[i]);
        }

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int viewCol = table.columnAtPoint(e.getPoint());
                int viewRow = table.rowAtPoint(e.getPoint());
                if (viewCol < 0 || viewRow < 0) {
                    return;
                }
                int modelCol = table.convertColumnIndexToModel(viewCol);
                int modelRow = table.convertRowIndexToModel(viewRow);
                StudyTask task = model.getTaskAt(modelRow);
                if (modelCol == ACTIONS_COLUMN && actionsRenderer != null) {
                    if (e.getButton() == MouseEvent.BUTTON1) {
                        Rectangle cellRect = table.getCellRect(viewRow, viewCol, false);
                        int relativeX = e.getX() - cellRect.x;
                        if (actionsRenderer.isEditClick(cellRect, relativeX)) {
                            editTask(task);
                        } else {
                            deleteTask(task);
                        }
                    }
                } else if (e.getClickCount() == 2 && e.getButton() == MouseEvent.BUTTON1) {
                    editTask(task);
                }
            }
        });
        table.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int viewCol = table.columnAtPoint(e.getPoint());
                boolean overActions = viewCol >= 0 && table.convertColumnIndexToModel(viewCol) == ACTIONS_COLUMN;
                Cursor wanted = Cursor.getPredefinedCursor(overActions ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR);
                if (table.getCursor() != wanted) {
                    table.setCursor(wanted);
                }
            }
        });

        JScrollPane scroll = UIHelper.roundedScroll(table);
        scroll.getViewport().setBackground(UITheme.surface());
        scroll.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.border(), 1, true),
                BorderFactory.createEmptyBorder(4, 2, 4, 2)));
        return scroll;
    }

    private JComponent buildEmptyState(boolean noSubjects, boolean noTasks) {
        RoundedPanel wrapper = new RoundedPanel(18, UITheme.surface(), UITheme.border(), true);
        wrapper.setLayout(new BorderLayout());
        wrapper.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel holder = UIHelper.verticalPanel();
        holder.add(Box.createVerticalGlue());

        String title;
        String message;
        IconFactory.Glyph glyph;
        if (noSubjects) {
            title = "Set up subjects first";
            message = "Every task belongs to a subject. Add a subject, then come back to create your first task.";
            glyph = IconFactory.Glyph.BOOK;
        } else if (noTasks) {
            title = "No tasks yet";
            message = "Add your first assignment, project or revision task to start planning your study time.";
            glyph = IconFactory.Glyph.TASKS;
        } else {
            title = "No tasks match your filters";
            message = "Try a different keyword, or reset the filters to see all of your tasks again.";
            glyph = IconFactory.Glyph.SEARCH;
        }
        JPanel state = UIHelper.emptyState(glyph, title, message, UITheme.primary());
        state.setAlignmentX(Component.CENTER_ALIGNMENT);
        holder.add(state);
        holder.add(Box.createVerticalGlue());
        wrapper.add(holder, BorderLayout.CENTER);

        JPanel south = UIHelper.transparent(new FlowLayout(FlowLayout.CENTER, 10, 0));
        south.setBorder(BorderFactory.createEmptyBorder(0, 0, 22, 0));
        if (noSubjects) {
            ModernButton go = new ModernButton("Go to Subjects", ModernButton.Style.PRIMARY,
                    IconFactory.icon(IconFactory.Glyph.ARROW_RIGHT, 15, Color.WHITE));
            go.addActionListener(e -> frame.navigateTo(DashboardFrame.PAGE_SUBJECTS));
            south.add(go);
        } else if (noTasks) {
            ModernButton add = new ModernButton("Add your first task", ModernButton.Style.PRIMARY,
                    IconFactory.icon(IconFactory.Glyph.PLUS, 15, Color.WHITE));
            add.addActionListener(e -> addTask());
            south.add(add);
        } else {
            ModernButton clear = new ModernButton("Clear filters", ModernButton.Style.SOFT);
            clear.addActionListener(e -> clearFilters());
            south.add(clear);
        }
        wrapper.add(south, BorderLayout.SOUTH);
        return wrapper;
    }

    private void clearFilters() {
        updatingFilters = true;
        searchField.setText("");
        statusFilter.setSelectedIndex(0);
        subjectFilter.setSelectedIndex(0);
        priorityFilter.setSelectedIndex(0);
        updatingFilters = false;
        rebuildTable();
    }

    // ------------------------------------------------------------------ actions

    private void addTask() {
        if (context.getSubjectService().getAll().isEmpty()) {
            frame.showInfo("Add a subject first, then create tasks for it.");
            return;
        }
        if (TaskDialog.open(window(), context, null)) {
            refreshData();
            frame.notifyDataChanged();
            frame.showSuccess("Task added.");
        }
    }

    private void editTask(StudyTask task) {
        if (TaskDialog.open(window(), context, task)) {
            refreshData();
            frame.notifyDataChanged();
            frame.showSuccess("Task updated.");
        }
    }

    private void deleteTask(StudyTask task) {
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete \"" + task.getTitle() + "\"?\n\nThis action cannot be undone.",
                "Delete task", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            context.getTaskService().delete(task.getId());
            refreshData();
            frame.notifyDataChanged();
            frame.showSuccess("Task deleted.");
        } catch (ValidationException | DataAccessException e) {
            frame.showError("Could not delete task. " + e.getMessage());
            rebuildTable();
        }
    }

    // ------------------------------------------------------------------ table model and renderers

    private record BadgeValue(String text, Color color) {
        @Override
        public String toString() {
            return text;
        }
    }

    private static final class TaskTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"Task", "Subject", "Priority", "Deadline", "Status", "Actions"};
        private final List<StudyTask> tasks;
        private final Map<String, Subject> subjectById;

        TaskTableModel(List<StudyTask> tasks, Map<String, Subject> subjectById) {
            this.tasks = new ArrayList<>(tasks);
            this.subjectById = new HashMap<>(subjectById);
        }

        StudyTask getTaskAt(int modelRow) {
            return tasks.get(modelRow);
        }

        @Override
        public int getRowCount() {
            return tasks.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return switch (columnIndex) {
                case 0, 1 -> String.class;
                case 3 -> LocalDate.class;
                default -> Object.class;
            };
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            StudyTask task = tasks.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> task.getTitle();
                case 1 -> {
                    Subject subject = subjectById.get(task.getSubjectId());
                    yield subject == null ? "Unknown subject" : subject.getName();
                }
                case 2 -> new BadgeValue(task.getPriority().getLabel(),
                        StatusStyle.priorityColor(task.getPriority()));
                case 3 -> task.getDeadline();
                case 4 -> new BadgeValue(task.getStatus().getLabel(),
                        StatusStyle.statusColor(task.getStatus()));
                case 5 -> "";
                default -> "";
            };
        }
    }

    private static final class TaskTitleRenderer extends JLabel implements TableCellRenderer {
        private final TaskTableModel model;

        TaskTitleRenderer(TaskTableModel model) {
            this.model = model;
            setOpaque(true);
            setVerticalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            StudyTask task = model.getTaskAt(table.convertRowIndexToModel(row));
            String title = ellipsize(task.getTitle(), 40);
            setText("<html><b>" + UIHelper.escapeHtml(title) + "</b><br/>"
                    + "<span style='color:" + UITheme.hex(UITheme.textMuted()) + ";'>Est. "
                    + DateTimeUtil.formatMinutes(task.getEstimatedMinutes()) + "</span></html>");
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 8));
            return this;
        }
    }

    private static final class TextCellRenderer extends DefaultTableCellRenderer {
        TextCellRenderer() {
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            label.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 8));
            label.setFont(UITheme.font(Font.PLAIN, 13f));
            return label;
        }
    }

    private static final class BadgeCellRenderer extends JPanel implements TableCellRenderer {
        private final Badge badge = new Badge("", UITheme.primary());

        BadgeCellRenderer() {
            super(new FlowLayout(FlowLayout.LEFT, 0, 15));
            setOpaque(true);
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 6));
            badge.setFont(UITheme.font(Font.BOLD, 11f));
            add(badge);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            if (value instanceof BadgeValue badgeValue) {
                badge.setBadge(badgeValue.text(), badgeValue.color());
            } else {
                badge.setBadge(value == null ? "" : value.toString(), UITheme.textMuted());
            }
            return this;
        }
    }

    private static final class DeadlineCellRenderer extends JLabel implements TableCellRenderer {
        private final TaskTableModel model;

        DeadlineCellRenderer(TaskTableModel model) {
            this.model = model;
            setOpaque(true);
            setVerticalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            StudyTask task = model.getTaskAt(table.convertRowIndexToModel(row));
            LocalDate deadline = task.getDeadline();
            long days = task.getDaysUntil(LocalDate.now());
            Color accent = days < 0 ? UITheme.danger() : days == 0 ? UITheme.warning()
                    : days <= 3 ? UITheme.info() : UITheme.textMuted();
            setText("<html><span style='color:" + UITheme.hex(accent) + ";'><b>"
                    + UIHelper.escapeHtml(DateTimeUtil.relativeDayLabel(deadline, LocalDate.now()))
                    + "</b></span><br/><span style='color:" + UITheme.hex(UITheme.textMuted()) + ";'>"
                    + DateTimeUtil.formatDate(deadline) + "</span></html>");
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 8));
            return this;
        }
    }

    private static final class ActionsRenderer extends JPanel implements TableCellRenderer {
        private static final int GAP = 4;
        private final ModernButton editButton;
        private final ModernButton deleteButton;

        ActionsRenderer() {
            super(new FlowLayout(FlowLayout.CENTER, GAP, 14));
            setOpaque(true);
            editButton = new ModernButton("Edit", ModernButton.Style.SOFT).compact(4, 8, 11.5f);
            deleteButton = new ModernButton("Delete", ModernButton.Style.DANGER).compact(4, 8, 11.5f);
            editButton.setFocusable(false);
            deleteButton.setFocusable(false);
            add(editButton);
            add(deleteButton);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            return this;
        }

        boolean isEditClick(Rectangle cellRect, int relativeX) {
            int editWidth = editButton.getPreferredSize().width;
            int deleteWidth = deleteButton.getPreferredSize().width;
            int total = editWidth + GAP + deleteWidth;
            int start = (cellRect.width - total) / 2;
            return relativeX >= start && relativeX < start + editWidth;
        }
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
}
