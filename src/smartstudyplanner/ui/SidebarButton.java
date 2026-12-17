package smartstudyplanner.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Sidebar navigation item with vector glyph, hover state and active accent bar.
 */
public class SidebarButton extends JButton {
    private final IconFactory.Glyph glyph;
    private boolean active;

    public SidebarButton(String text, IconFactory.Glyph glyph) {
        super(text);
        this.glyph = glyph;
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setBorder(BorderFactory.createEmptyBorder());
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setAlignmentX(LEFT_ALIGNMENT);
        setHorizontalAlignment(LEFT);
        setPreferredSize(new Dimension(210, 46));
        setMinimumSize(new Dimension(180, 46));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
    }

    public void setActive(boolean active) {
        this.active = active;
        repaint();
    }

    public boolean isActive() {
        return active;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int width = getWidth();
        int height = getHeight();
        boolean hover = getModel().isRollover();

        if (active) {
            g2.setColor(UITheme.sidebarActiveBg());
            g2.fillRoundRect(0, 0, width - 1, height - 1, 14, 14);
            g2.setPaint(new GradientPaint(0, 0, UITheme.primary(), 0, height, UITheme.accent()));
            g2.fillRoundRect(0, 10, 4, height - 20, 4, 4);
        } else if (hover) {
            g2.setColor(UITheme.sidebarHover());
            g2.fillRoundRect(0, 0, width - 1, height - 1, 14, 14);
        }

        Color iconColor;
        Color textColor;
        if (active) {
            iconColor = Color.WHITE;
            textColor = Color.WHITE;
        } else if (hover) {
            iconColor = new Color(0xE2E8F0);
            textColor = new Color(0xE2E8F0);
        } else {
            iconColor = UITheme.sidebarText();
            textColor = UITheme.sidebarText();
        }

        IconFactory.icon(glyph, 18, iconColor).paintIcon(this, g2, 16, (height - 18) / 2);

        g2.setFont(UITheme.font(Font.BOLD, 13.5f));
        g2.setColor(textColor);
        FontMetrics metrics = g2.getFontMetrics();
        int textY = (height - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.drawString(getText(), 46, textY);

        if (isFocusOwner() && active) {
            g2.setColor(UITheme.primary());
            g2.drawRoundRect(1, 1, width - 3, height - 3, 14, 14);
        }
        g2.dispose();
    }
}
