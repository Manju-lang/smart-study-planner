package smartstudyplanner.ui.dialogs;

import smartstudyplanner.model.Priority;
import smartstudyplanner.model.StudyTask;
import smartstudyplanner.model.Subject;
import smartstudyplanner.model.TaskStatus;
import smartstudyplanner.service.PlannerContext;
import smartstudyplanner.ui.RoundedTextField;
import smartstudyplanner.ui.UIHelper;
import smartstudyplanner.ui.UITheme;
import smartstudyplanner.util.DataAccessException;
import smartstudyplanner.util.DateTimeUtil;
import smartstudyplanner.util.IdGenerator;
import smartstudyplanner.util.ValidationException;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Modal form for creating or editing a study task or assignment.
 */
public class TaskDialog extends FormDialog {
    private final PlannerContext context;
    private final StudyTask existing;
    private final RoundedTextField titleField;
    private final JComboBox<Subject> subjectCombo;
    private final RoundedTextField deadlineField;
    private final JComboBox<Priority> priorityCombo;
    private final JComboBox<TaskStatus> statusCombo;
    private final JSpinner estimateSpinner;
    private final JTextArea descriptionArea;
    private boolean saved;

    private TaskDialog(Window owner, PlannerContext context, StudyTask existing) {
        super(owner, existing == null ? "Add task" : "Edit task",
                "Capture the assignment, its subject, deadline, priority and current status.",
                existing == null ? "Add task" : "Save changes");
        this.context = context;
        this.existing = existing;

        titleField = new RoundedTextField(30).withPlaceholder("e.g. Graph traversal assignment");
        List<Subject> subjects = context.getSubjectService().getAll();
        subjectCombo = new JComboBox<>(subjects.toArray(new Subject[0]));
        UIHelper.styleCombo(subjectCombo);
        deadlineField = new RoundedTextField(12).withPlaceholder("dd-mm-yyyy");
        priorityCombo = new JComboBox<>(Priority.values());
        UIHelper.styleCombo(priorityCombo);
        statusCombo = new JComboBox<>(TaskStatus.values());
        UIHelper.styleCombo(statusCombo);
        estimateSpinner = new JSpinner(new SpinnerNumberModel(60, 15, 480, 5));
        UIHelper.styleSpinner(estimateSpinner);
        descriptionArea = new JTextArea(3, 30);
        UIHelper.styleTextArea(descriptionArea);

        if (existing == null) {
            priorityCombo.setSelectedItem(Priority.MEDIUM);
            statusCombo.setSelectedItem(TaskStatus.PENDING);
            deadlineField.setText(DateTimeUtil.formatInputDate(LocalDate.now().plusDays(3)));
        } else {
            titleField.setText(existing.getTitle());
            descriptionArea.setText(existing.getDescription());
            deadlineField.setText(DateTimeUtil.formatInputDate(existing.getDeadline()));
            priorityCombo.setSelectedItem(existing.getPriority());
            statusCombo.setSelectedItem(existing.getStatus());
            estimateSpinner.setValue(existing.getEstimatedMinutes());
            for (int i = 0; i < subjectCombo.getItemCount(); i++) {
                if (subjectCombo.getItemAt(i).getId().equals(existing.getSubjectId())) {
                    subjectCombo.setSelectedIndex(i);
                    break;
                }
            }
        }
        descriptionArea.setCaretPosition(0);

        JPanel subjectAndDeadline = new JPanel(new GridBagLayout());
        subjectAndDeadline.setOpaque(false);
        GridBagConstraints column = new GridBagConstraints();
        column.gridy = 0;
        column.fill = GridBagConstraints.HORIZONTAL;
        column.gridx = 0;
        column.weightx = 0.62;
        column.insets = new Insets(0, 0, 0, 8);
        subjectAndDeadline.add(UIHelper.fieldGroup("Subject", subjectCombo), column);
        column.gridx = 1;
        column.weightx = 0.38;
        column.insets = new Insets(0, 8, 0, 0);
        subjectAndDeadline.add(UIHelper.fieldGroup("Deadline (dd-mm-yyyy)", deadlineField), column);

        JPanel threeColumns = UIHelper.transparent(new GridLayout(1, 3, 12, 0));
        threeColumns.add(UIHelper.fieldGroup("Priority", priorityCombo));
        threeColumns.add(UIHelper.fieldGroup("Status", statusCombo));
        threeColumns.add(UIHelper.fieldGroup("Estimated minutes", estimateSpinner));

        JScrollPane descriptionScroll = UIHelper.roundedScroll(descriptionArea);
        descriptionScroll.setPreferredSize(new Dimension(470, 76));

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 12, 0);
        gbc.gridy = 0;
        form.add(UIHelper.fieldGroup("Task title", titleField), gbc);
        gbc.gridy = 1;
        form.add(subjectAndDeadline, gbc);
        gbc.gridy = 2;
        form.add(threeColumns, gbc);
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 2, 0);
        form.add(UIHelper.fieldGroup("Description (optional)", descriptionScroll), gbc);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                titleField.requestFocusInWindow();
            }
        });
        setForm(form);
    }

    public static boolean open(Window owner, PlannerContext context, StudyTask existing) {
        TaskDialog dialog = new TaskDialog(owner, context, existing);
        dialog.setVisible(true);
        return dialog.saved;
    }

    @Override
    protected void onSave() {
        try {
            Subject subject = (Subject) subjectCombo.getSelectedItem();
            if (subject == null) {
                setError("Create a subject before adding a task.");
                return;
            }
            LocalDate deadline = DateTimeUtil.parseInputDate(deadlineField.getText());
            Priority priority = (Priority) priorityCombo.getSelectedItem();
            TaskStatus status = (TaskStatus) statusCombo.getSelectedItem();
            int estimate = ((Number) estimateSpinner.getValue()).intValue();
            String id = existing == null ? IdGenerator.nextId("TSK") : existing.getId();
            LocalDateTime createdAt = existing == null ? LocalDateTime.now() : existing.getCreatedAt();
            LocalDateTime completedAt = existing == null ? null : existing.getCompletedAt();
            StudyTask candidate = new StudyTask(id, subject.getId(), titleField.getText(), descriptionArea.getText(),
                    priority, deadline, status, estimate, completedAt, createdAt);
            if (existing == null) {
                context.getTaskService().add(candidate);
            } else {
                context.getTaskService().update(candidate);
            }
            saved = true;
            closeSuccessfully();
        } catch (ValidationException e) {
            setError(e.getMessage());
        } catch (DataAccessException e) {
            setError("Could not save the task. " + e.getMessage());
        }
    }
}
