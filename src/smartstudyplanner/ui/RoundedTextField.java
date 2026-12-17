package smartstudyplanner.ui;

import javax.swing.BorderFactory;
import javax.swing.JTextField;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

/**
 * Rounded, theme-aware text field with placeholder support.
 */
public class RoundedTextField extends JTextField {
    private String placeholder = "";
    private boolean focused;

    public RoundedTextField(int columns) {
        super(columns);
        setOpaque(false);
        setFont(UITheme.font(Font.PLAIN, 14f));
        setForeground(UITheme.text());
        setCaretColor(UITheme.primary());
        setSelectionColor(UIHelper.mix(UITheme.primary(), UITheme.surfaceAlt(), 0.35));
        setSelectedTextColor(UITheme.text());
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                focused = true;
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                focused = false;
                repaint();
            }
        });
    }

    public RoundedTextField withPlaceholder(String placeholder) {
        this.placeholder = placeholder == null ? "" : placeholder;
        repaint();
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int width = getWidth();
        int height = getHeight();
        g2.setColor(UITheme.surfaceAlt());
        g2.fillRoundRect(0, 0, Math.max(1, width - 1), Math.max(1, height - 1), 10, 10);
        g2.setColor(focused ? UITheme.primary() : UITheme.border());
        g2.setStroke(new BasicStroke(focused ? 1.5f : 1f));
        g2.drawRoundRect(0, 0, Math.max(1, width - 2), Math.max(1, height - 2), 10, 10);
        g2.dispose();

        super.paintComponent(g);

        if (!focused && getText().isEmpty() && !placeholder.isEmpty()) {
            Graphics2D hint = (Graphics2D) g.create();
            hint.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            hint.setFont(getFont());
            hint.setColor(UIHelper.withAlpha(UITheme.textMuted(), 190));
            FontMetrics metrics = hint.getFontMetrics();
            int x = getInsets().left;
            int y = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
            hint.drawString(placeholder, x, y);
            hint.dispose();
        }
    }
}
