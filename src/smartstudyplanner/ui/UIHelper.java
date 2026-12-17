package smartstudyplanner.ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicSpinnerUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.regex.Pattern;

/**
 * Shared Swing styling and layout helpers.
 */
public final class UIHelper {
    private static final Pattern HEX_COLOR = Pattern.compile("^#[0-9A-Fa-f]{6}$");

    private UIHelper() {
    }

    public static Color mix(Color a, Color b, double weightA) {
        double w = Math.max(0.0, Math.min(1.0, weightA));
        return new Color(
                (int) Math.round(a.getRed() * w + b.getRed() * (1 - w)),
                (int) Math.round(a.getGreen() * w + b.getGreen() * (1 - w)),
                (int) Math.round(a.getBlue() * w + b.getBlue() * (1 - w)),
                (int) Math.round(a.getAlpha() * w + b.getAlpha() * (1 - w)));
    }

    public static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    public static Color fromHex(String hex, Color fallback) {
        if (hex == null || !HEX_COLOR.matcher(hex).matches()) {
            return fallback;
        }
        return new Color(Integer.parseInt(hex.substring(1), 16));
    }

    /**
     * Soft tinted background for icon tiles and badges, tuned for the active theme.
     */
    public static Color softTint(Color accent) {
        return mix(accent, UITheme.surface(), UITheme.isDark() ? 0.22 : 0.14);
    }

    /**
     * Readable foreground for colored badges in both themes.
     */
    public static Color badgeForeground(Color accent) {
        return UITheme.isDark() ? mix(accent, Color.WHITE, 0.9) : mix(accent, Color.BLACK, 0.82);
    }

    public static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        label.setOpaque(false);
        return label;
    }

    public static JPanel transparent(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    public static JPanel verticalPanel() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        return panel;
    }

    public static Border fieldBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.border(), 1, true),
                BorderFactory.createEmptyBorder(7, 10, 7, 10));
    }

    public static <T> void styleCombo(JComboBox<T> combo) {
        // A basic UI is used instead of the Windows look-and-feel so the field follows the dark palette.
        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton button = new JButton() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(isEnabled() ? UITheme.textMuted() : UITheme.border());
                        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        int cx = getWidth() / 2;
                        int cy = getHeight() / 2;
                        g2.drawLine(cx - 4, cy - 2, cx, cy + 2);
                        g2.drawLine(cx, cy + 2, cx + 4, cy - 2);
                        g2.dispose();
                    }
                };
                button.setOpaque(false);
                button.setContentAreaFilled(false);
                button.setBorderPainted(false);
                button.setFocusable(false);
                button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                button.setPreferredSize(new Dimension(26, 30));
                button.setToolTipText("Open the list");
                return button;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                g.setColor(UITheme.surfaceAlt());
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }
        });
        combo.setFont(UITheme.font(Font.PLAIN, 13f));
        combo.setBackground(UITheme.surfaceAlt());
        combo.setForeground(UITheme.text());
        combo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.border(), 1, true),
                BorderFactory.createEmptyBorder(3, 5, 3, 5)));
        combo.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                label.setFont(UITheme.font(Font.PLAIN, 13f));
                label.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
                if (isSelected) {
                    label.setBackground(UIHelper.mix(UITheme.primary(), UITheme.surface(), 0.22));
                    label.setForeground(UITheme.text());
                } else {
                    label.setBackground(index == -1 ? UITheme.surfaceAlt() : UITheme.surface());
                    label.setForeground(UITheme.text());
                }
                label.setOpaque(true);
                return label;
            }
        });
    }

    public static void styleSpinner(JSpinner spinner) {
        // Theme-painted arrow buttons replace the native white spinner buttons in dark mode.
        spinner.setUI(new BasicSpinnerUI() {
            @Override
            protected Component createNextButton() {
                JButton button = spinnerArrow(true);
                installNextButtonListeners(button);
                return button;
            }

            @Override
            protected Component createPreviousButton() {
                JButton button = spinnerArrow(false);
                installPreviousButtonListeners(button);
                return button;
            }
        });
        spinner.setFont(UITheme.font(Font.PLAIN, 14f));
        spinner.setBorder(BorderFactory.createLineBorder(UITheme.border(), 1, true));
        spinner.setBackground(UITheme.surfaceAlt());
        if (spinner.getEditor() instanceof JSpinner.DefaultEditor editor) {
            JTextField field = editor.getTextField();
            field.setFont(UITheme.font(Font.PLAIN, 14f));
            field.setForeground(UITheme.text());
            field.setBackground(UITheme.surfaceAlt());
            field.setCaretColor(UITheme.primary());
            field.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 6));
        }
    }

    private static JButton spinnerArrow(boolean down) {
        JButton button = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.surfaceAlt());
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(UITheme.border());
                g2.drawLine(0, 0, 0, getHeight());
                if (!down) {
                    g2.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
                }
                boolean hover = getModel().isRollover() && isEnabled();
                g2.setColor(hover ? UITheme.primary() : (isEnabled() ? UITheme.textMuted() : UITheme.border()));
                int cx = getWidth() / 2 + 1;
                int cy = getHeight() / 2;
                Polygon triangle = new Polygon();
                if (down) {
                    triangle.addPoint(cx - 4, cy - 2);
                    triangle.addPoint(cx + 4, cy - 2);
                    triangle.addPoint(cx, cy + 3);
                } else {
                    triangle.addPoint(cx - 4, cy + 2);
                    triangle.addPoint(cx + 4, cy + 2);
                    triangle.addPoint(cx, cy - 3);
                }
                g2.fillPolygon(triangle);
                g2.dispose();
            }
        };
        button.setName(down ? "Spinner.nextButton" : "Spinner.previousButton");
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder());
        button.setFocusable(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(24, 16));
        button.setToolTipText(down ? "Decrease" : "Increase");
        return button;
    }

    public static void styleTextArea(JTextArea area) {
        area.setFont(UITheme.font(Font.PLAIN, 13.5f));
        area.setForeground(UITheme.text());
        area.setBackground(UITheme.surfaceAlt());
        area.setCaretColor(UITheme.primary());
        area.setSelectionColor(mix(UITheme.primary(), UITheme.surfaceAlt(), 0.35));
        area.setSelectedTextColor(UITheme.text());
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
    }

    public static JScrollPane roundedScroll(Component view) {
        JScrollPane scroll = new JScrollPane(view);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.border(), 1, true));
        scroll.getViewport().setBackground(UITheme.surfaceAlt());
        scroll.setBackground(UITheme.surfaceAlt());
        scroll.setOpaque(true);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    /**
     * Scroll pane for a full page or card list: transparent, no border, smooth wheel scrolling.
     */
    public static JScrollPane pageScroll(Component view) {
        JScrollPane scroll = new JScrollPane(view);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    public static void styleTable(JTable table) {
        table.setFont(UITheme.font(Font.PLAIN, 13f));
        table.setForeground(UITheme.text());
        table.setBackground(UITheme.surface());
        table.setSelectionBackground(mix(UITheme.primary(), UITheme.surface(), 0.16));
        table.setSelectionForeground(UITheme.text());
        table.setGridColor(mix(UITheme.border(), UITheme.surface(), 0.6));
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setRowHeight(52);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setReorderingAllowed(false);

        JTableHeader header = table.getTableHeader();
        header.setFont(UITheme.font(Font.BOLD, 11f));
        header.setForeground(UITheme.textMuted());
        header.setBackground(UITheme.surfaceAlt());
        header.setPreferredSize(new Dimension(100, 40));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.border()));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                label.setFont(UITheme.font(Font.BOLD, 11f));
                label.setForeground(UITheme.textMuted());
                label.setBackground(UITheme.surfaceAlt());
                label.setOpaque(true);
                label.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                return label;
            }
        });
    }

    /**
     * Friendly empty-state block used in cards, tables and pages.
     */
    public static JPanel fieldGroup(String labelText, Component field) {
        JPanel group = new JPanel(new java.awt.BorderLayout(0, 6));
        group.setOpaque(false);
        group.add(label(labelText, UITheme.font(Font.BOLD, 12f), UITheme.textMuted()), java.awt.BorderLayout.NORTH);
        group.add(field, java.awt.BorderLayout.CENTER);
        return group;
    }

    public static JPanel emptyState(IconFactory.Glyph glyph, String title, String message, Color accent) {
        JPanel panel = verticalPanel();
        panel.setAlignmentX(Component.CENTER_ALIGNMENT);

        RoundedPanel iconTile = new RoundedPanel(18, softTint(accent));
        iconTile.setLayout(new javax.swing.BoxLayout(iconTile, BoxLayout.X_AXIS));
        iconTile.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        JLabel iconLabel = new JLabel(IconFactory.icon(glyph, 26, accent));
        iconTile.add(iconLabel);
        iconTile.setAlignmentX(Component.CENTER_ALIGNMENT);
        iconTile.setMaximumSize(new Dimension(56, 56));
        iconTile.setPreferredSize(new Dimension(56, 56));

        JLabel titleLabel = label(title, UITheme.font(Font.BOLD, 15f), UITheme.text());
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JLabel messageLabel = label("<html><div style='text-align:center;width:260px;'>" + escapeHtml(message)
                + "</div></html>", UITheme.font(Font.PLAIN, 12.5f), UITheme.textMuted());
        messageLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        messageLabel.setHorizontalAlignment(SwingConstants.CENTER);

        panel.add(iconTile);
        panel.add(Box.createVerticalStrut(12));
        panel.add(titleLabel);
        panel.add(Box.createVerticalStrut(5));
        panel.add(messageLabel);
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    public static JComponent roundedClip(Component component) {
        return component instanceof JComponent jComponent ? jComponent : new JPanel();
    }

    public static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /**
     * Small check mark painted next to explanatory text.
     */
    public static RoundedPanel explanationPill(String text, Color accent) {
        RoundedPanel pill = new RoundedPanel(10, softTint(accent));
        pill.setLayout(new javax.swing.BoxLayout(pill, BoxLayout.X_AXIS));
        pill.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 10));
        pill.add(new JLabel(IconFactory.icon(IconFactory.Glyph.CHECK, 13, accent)));
        pill.add(Box.createHorizontalStrut(5));
        pill.add(label(text, UITheme.font(Font.PLAIN, 12f), UITheme.text()));
        return pill;
    }

    /**
     * Draws a subtle rounded focus outline, used by custom components with keyboard focus.
     */
    public static void paintRoundedOutline(Graphics2D g2, int width, int height, int arc, Color color) {
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(new RoundRectangle2D.Double(0.5, 0.5, width - 1.5, height - 1.5, arc, arc));
    }
}
