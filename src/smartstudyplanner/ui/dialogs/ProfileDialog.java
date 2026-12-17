package smartstudyplanner.ui.dialogs;

import smartstudyplanner.model.Student;
import smartstudyplanner.service.PlannerContext;
import smartstudyplanner.ui.ModernButton;
import smartstudyplanner.ui.RoundedTextField;
import smartstudyplanner.ui.UIHelper;
import smartstudyplanner.ui.UITheme;
import smartstudyplanner.util.DataAccessException;
import smartstudyplanner.util.ValidationException;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Edits the student name and daily study goal, and offers a guarded reset to fresh demo data.
 */
public class ProfileDialog extends FormDialog {
    public enum Result { SAVED, RESET, CANCELLED }

    private final PlannerContext context;
    private final RoundedTextField nameField;
    private final JSpinner goalSpinner;
    private Result result = Result.CANCELLED;

    private ProfileDialog(Window owner, PlannerContext context) {
        super(owner, "Study profile", "Personalise your greeting and set the daily study-hours target used by the scheduler and progress score.",
                "Save profile");
        this.context = context;
        Student student = context.getStudentService().getStudent();

        nameField = new RoundedTextField(24).withPlaceholder("Your name");
        nameField.setText(student.getName());
        goalSpinner = new JSpinner(new SpinnerNumberModel(student.getDailyGoalHours(), 0.5, 16.0, 0.5));
        UIHelper.styleSpinner(goalSpinner);

        JLabel hint = UIHelper.label("<html><div style='width:200px;'>The scheduler plans blocks until this goal is reached. A typical target is 1.5–3 hours.</div></html>",
                UITheme.font(Font.PLAIN, 12f), UITheme.textMuted());

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 12, 0);
        gbc.gridy = 0;
        form.add(UIHelper.fieldGroup("Your name", nameField), gbc);
        gbc.gridy = 1;
        form.add(UIHelper.fieldGroup("Daily study goal (hours)", goalSpinner), gbc);
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 0, 0);
        form.add(hint, gbc);

        ModernButton resetButton = new ModernButton("Reset demo data", ModernButton.Style.GHOST).compact(7, 10, 12f);
        resetButton.setToolTipText("Replace all data with fresh sample subjects, tasks and sessions");
        resetButton.addActionListener(e -> confirmReset());
        addLeadingButton(resetButton);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                nameField.requestFocusInWindow();
            }
        });
        setForm(form);
    }

    public static Result open(Window owner, PlannerContext context) {
        ProfileDialog dialog = new ProfileDialog(owner, context);
        dialog.setVisible(true);
        return dialog.result;
    }

    @Override
    protected void onSave() {
        try {
            context.getStudentService().updateProfile(nameField.getText(),
                    ((Number) goalSpinner.getValue()).doubleValue());
            result = Result.SAVED;
            closeSuccessfully();
        } catch (ValidationException e) {
            setError(e.getMessage());
        } catch (DataAccessException e) {
            setError("Could not save your profile. " + e.getMessage());
        }
    }

    private void confirmReset() {
        int choice = JOptionPane.showConfirmDialog(this,
                "This replaces all subjects, tasks and study sessions with fresh sample data.\nContinue?",
                "Reset demo data", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            context.resetDemoData();
            result = Result.RESET;
            dispose();
        } catch (Exception e) {
            setError("Could not reset demo data. " + e.getMessage());
        }
    }
}
