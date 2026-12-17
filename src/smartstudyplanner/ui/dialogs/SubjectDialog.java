package smartstudyplanner.ui.dialogs;

import smartstudyplanner.model.Priority;
import smartstudyplanner.model.Subject;
import smartstudyplanner.service.PlannerContext;
import smartstudyplanner.ui.RoundedTextField;
import smartstudyplanner.ui.UIHelper;
import smartstudyplanner.ui.UITheme;
import smartstudyplanner.util.DataAccessException;
import smartstudyplanner.util.IdGenerator;
import smartstudyplanner.util.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Modal form for adding or editing a subject.
 */
public class SubjectDialog extends FormDialog {
    public static final String[][] PALETTE = {
            {"#6366F1", "Indigo"}, {"#8B5CF6", "Violet"}, {"#0EA5E9", "Sky"}, {"#10B981", "Emerald"},
            {"#F59E0B", "Amber"}, {"#F43F5E", "Rose"}, {"#EC4899", "Pink"}, {"#14B8A6", "Teal"}
    };

    private final PlannerContext context;
    private final Subject existing;
    private final RoundedTextField nameField;
    private final JTextArea descriptionArea;
    private final JComboBox<Priority> priorityCombo;
    private final JSpinner hoursSpinner;
    private final List<ColorSwatch> swatches = new ArrayList<>();
    private String selectedColor;
    private boolean saved;

    private SubjectDialog(Window owner, PlannerContext context, Subject existing) {
        super(owner, existing == null ? "Add subject" : "Edit subject",
                "Set the subject details, weekly study allocation and a color accent for charts.",
                existing == null ? "Add subject" : "Save changes");
        this.context = context;
        this.existing = existing;

        nameField = new RoundedTextField(30).withPlaceholder("e.g. Data Structures");
        descriptionArea = new JTextArea(3, 30);
        UIHelper.styleTextArea(descriptionArea);
        priorityCombo = new JComboBox<>(Priority.values());
        UIHelper.styleCombo(priorityCombo);
        hoursSpinner = new JSpinner(new SpinnerNumberModel(2.0, 0.5, 60.0, 0.5));
        UIHelper.styleSpinner(hoursSpinner);

        if (existing == null) {
            priorityCombo.setSelectedItem(Priority.MEDIUM);
            selectedColor = PALETTE[0][0];
        } else {
            nameField.setText(existing.getName());
            descriptionArea.setText(existing.getDescription());
            priorityCombo.setSelectedItem(existing.getPriority());
            hoursSpinner.setValue(existing.getWeeklyStudyHours());
            selectedColor = existing.getColorHex();
        }
        descriptionArea.setCaretPosition(0);

        JScrollPane descriptionScroll = UIHelper.roundedScroll(descriptionArea);
        descriptionScroll.setPreferredSize(new Dimension(460, 78));

        JPanel twoColumns = UIHelper.transparent(new GridLayout(1, 2, 14, 0));
        twoColumns.add(UIHelper.fieldGroup("Priority", priorityCombo));
        twoColumns.add(UIHelper.fieldGroup("Weekly study target (hours)", hoursSpinner));

        JPanel swatchPanel = UIHelper.transparent(new FlowLayout(FlowLayout.LEFT, 6, 0));
        for (String[] entry : PALETTE) {
            ColorSwatch swatch = new ColorSwatch(entry[0], entry[1]);
            swatch.setSelected(entry[0].equalsIgnoreCase(selectedColor));
            swatch.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    selectedColor = swatch.hex;
                    for (ColorSwatch other : swatches) {
                        other.setSelected(other == swatch);
                    }
                }
            });
            swatches.add(swatch);
            swatchPanel.add(swatch);
        }
        // Preserve a custom color loaded from a hand-edited file.
        boolean known = false;
        for (String[] entry : PALETTE) {
            if (entry[0].equalsIgnoreCase(selectedColor)) {
                known = true;
                break;
            }
        }
        if (!known) {
            ColorSwatch custom = new ColorSwatch(selectedColor, "Custom");
            custom.setSelected(true);
            custom.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    selectedColor = custom.hex;
                    for (ColorSwatch other : swatches) {
                        other.setSelected(other == custom);
                    }
                }
            });
            swatches.add(custom);
            swatchPanel.add(custom);
        }

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 12, 0);

        gbc.gridy = 0;
        form.add(UIHelper.fieldGroup("Subject name", nameField), gbc);
        gbc.gridy = 1;
        form.add(UIHelper.fieldGroup("Description (optional)", descriptionScroll), gbc);
        gbc.gridy = 2;
        form.add(twoColumns, gbc);
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 2, 0);
        form.add(UIHelper.fieldGroup("Accent color", swatchPanel), gbc);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                nameField.requestFocusInWindow();
            }
        });
        setForm(form);
    }

    public static boolean open(Window owner, PlannerContext context, Subject existing) {
        SubjectDialog dialog = new SubjectDialog(owner, context, existing);
        dialog.setVisible(true);
        return dialog.saved;
    }

    @Override
    protected void onSave() {
        try {
            String name = nameField.getText();
            String description = descriptionArea.getText();
            Priority priority = (Priority) priorityCombo.getSelectedItem();
            double hours = ((Number) hoursSpinner.getValue()).doubleValue();
            if (existing == null) {
                Subject created = new Subject(IdGenerator.nextId("SUB"), name, description, priority, hours,
                        selectedColor);
                context.getSubjectService().add(created);
            } else {
                Subject updated = new Subject(existing.getId(), name, description, priority, hours, selectedColor,
                        existing.getCreatedAt());
                context.getSubjectService().update(updated);
            }
            saved = true;
            closeSuccessfully();
        } catch (ValidationException e) {
            setError(e.getMessage());
        } catch (DataAccessException e) {
            setError("Could not save the subject. " + e.getMessage());
        }
    }

    private static final class ColorSwatch extends JComponent {
        private final String hex;
        private boolean selected;

        private ColorSwatch(String hex, String name) {
            this.hex = hex;
            setPreferredSize(new Dimension(34, 32));
            setMinimumSize(new Dimension(34, 32));
            setMaximumSize(new Dimension(34, 32));
            setToolTipText(name);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        private void setSelected(boolean selected) {
            this.selected = selected;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (selected) {
                g2.setColor(UITheme.primary());
                g2.setStroke(new BasicStroke(2f));
                g2.drawOval(2, 1, 28, 28);
            }
            Color color = UIHelper.fromHex(hex, UITheme.primary());
            g2.setColor(color);
            g2.fillOval(6, 5, 20, 20);
            g2.setColor(UIHelper.withAlpha(UITheme.text(), 45));
            g2.setStroke(new BasicStroke(1f));
            g2.drawOval(6, 5, 20, 20);
            g2.dispose();
        }
    }
}
