package smartstudyplanner.ui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Soft tinted rounded pill used for priorities, statuses and compact labels.
 */
public class Badge extends JLabel {
    private Color color;

    public Badge(String text, Color color) {
        super(text, SwingConstants.CENTER);
        setOpaque(false);
        setFont(UITheme.font(Font.BOLD, 11f));
        setBorder(BorderFactory.createEmptyBorder(4, 9, 4, 9));
        setBadge(text, color);
    }

    public void setBadge(String text, Color newColor) {
        this.color = newColor;
        setText(text);
        setForeground(UIHelper.badgeForeground(newColor));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(UIHelper.softTint(color));
        int arc = Math.min(getHeight(), 14);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
        g2.dispose();
        super.paintComponent(g);
    }
}
