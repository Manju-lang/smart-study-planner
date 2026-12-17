package smartstudyplanner.ui.dialogs;

import smartstudyplanner.ui.ModernButton;
import smartstudyplanner.ui.UIHelper;
import smartstudyplanner.ui.UITheme;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.KeyEvent;

/**
 * Shared dialog shell: title, subtitle, inline validation message and Cancel/Save actions.
 * Concrete dialogs extend this class and implement onSave().
 */
public abstract class FormDialog extends JDialog {
    private final JPanel bodyHolder;
    private final JPanel buttons;
    private final ModernButton saveButton;
    protected final JLabel errorLabel;

    protected FormDialog(Window owner, String title, String subtitle, String saveText) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(UITheme.surface());
        root.setBorder(BorderFactory.createEmptyBorder(24, 26, 20, 26));

        JPanel header = UIHelper.verticalPanel();
        JLabel titleLabel = UIHelper.label(title, UITheme.font(Font.BOLD, 21f), UITheme.text());
        JLabel subtitleLabel = UIHelper.label("<html><div style='width:430px;'>" + UIHelper.escapeHtml(subtitle)
                + "</div></html>", UITheme.font(Font.PLAIN, 12.5f), UITheme.textMuted());
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);
        subtitleLabel.setAlignmentX(LEFT_ALIGNMENT);
        header.add(titleLabel);
        header.add(javax.swing.Box.createVerticalStrut(5));
        header.add(subtitleLabel);
        root.add(header, BorderLayout.NORTH);

        bodyHolder = UIHelper.transparent(new BorderLayout());
        root.add(bodyHolder, BorderLayout.CENTER);

        JPanel south = UIHelper.transparent(new BorderLayout(0, 10));
        errorLabel = UIHelper.label(" ", UITheme.font(Font.BOLD, 12.5f), UITheme.danger());
        errorLabel.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 2));
        south.add(errorLabel, BorderLayout.NORTH);

        buttons = UIHelper.transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        ModernButton cancelButton = new ModernButton("Cancel", ModernButton.Style.GHOST);
        cancelButton.addActionListener(e -> dispose());
        saveButton = new ModernButton(saveText, ModernButton.Style.PRIMARY);
        saveButton.addActionListener(e -> attemptSave());
        buttons.add(cancelButton);
        buttons.add(saveButton);
        south.add(buttons, BorderLayout.SOUTH);
        root.add(south, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(saveButton);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    /**
     * Subclasses call this once after their fields have been created.
     */
    protected final void setForm(JComponent form) {
        bodyHolder.removeAll();
        bodyHolder.add(form, BorderLayout.CENTER);
        pack();
        setLocationRelativeTo(getOwner());
    }

    protected final void addLeadingButton(JComponent component) {
        buttons.add(component, 0);
        buttons.revalidate();
    }

    protected final void setError(String message) {
        String text = message == null || message.isBlank() ? "Something went wrong." : message;
        errorLabel.setText("<html><div style='width:430px;'>" + UIHelper.escapeHtml(text) + "</div></html>");
        pack();
        setLocationRelativeTo(getOwner());
    }

    protected final void clearError() {
        errorLabel.setText(" ");
    }

    protected final void closeSuccessfully() {
        dispose();
    }

    private void attemptSave() {
        clearError();
        onSave();
    }

    /**
     * Validates and persists the form. Call closeSuccessfully() on success or setError(message) on failure.
     */
    protected abstract void onSave();
}
