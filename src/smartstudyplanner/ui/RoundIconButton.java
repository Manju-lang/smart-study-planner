package smartstudyplanner.ui;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Circular icon-only button with hover highlight and an optional red count badge.
 */
public class RoundIconButton extends JButton {
    private final int diameter;
    private int badgeCount;

    public RoundIconButton(Icon icon, int diameter, String tooltip) {
        super(icon);
        this.diameter = diameter;
        setToolTipText(tooltip);
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setBorder(BorderFactory.createEmptyBorder());
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(diameter, diameter));
        setMinimumSize(new Dimension(diameter, diameter));
        setMaximumSize(new Dimension(diameter, diameter));
    }

    public void setBadgeCount(int badgeCount) {
        this.badgeCount = Math.max(0, badgeCount);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        boolean hover = getModel().isRollover() || getModel().isPressed();
        if (hover) {
            g2.setColor(UIHelper.mix(UITheme.primary(), UITheme.surface(), 0.12));
            g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
        }
        g2.dispose();
        super.paintComponent(g);

        if (badgeCount > 0) {
            Graphics2D badge = (Graphics2D) g.create();
            badge.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            badge.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            String text = badgeCount > 9 ? "9+" : String.valueOf(badgeCount);
            Font font = UITheme.font(Font.BOLD, 9.5f);
            badge.setFont(font);
            FontMetrics metrics = badge.getFontMetrics(font);
            int width = Math.max(16, metrics.stringWidth(text) + 8);
            int height = 16;
            int x = getWidth() - width;
            int y = 0;
            badge.setColor(UITheme.danger());
            badge.fillRoundRect(x, y, width, height, height, height);
            badge.setColor(Color.WHITE);
            int textY = y + (height - metrics.getHeight()) / 2 + metrics.getAscent();
            badge.drawString(text, x + (width - metrics.stringWidth(text)) / 2, textY);
            badge.dispose();
        }
    }
}
