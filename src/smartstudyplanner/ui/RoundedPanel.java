package smartstudyplanner.ui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Non-opaque panel that paints a rounded background, optional border and soft drop shadow.
 */
public class RoundedPanel extends JPanel {
    private int arc;
    private Color fillColor;
    private Color borderColor;
    private boolean shadow;

    public RoundedPanel(int arc, Color fillColor) {
        this(arc, fillColor, null, false);
    }

    public RoundedPanel(int arc, Color fillColor, Color borderColor) {
        this(arc, fillColor, borderColor, false);
    }

    public RoundedPanel(int arc, Color fillColor, Color borderColor, boolean shadow) {
        this.arc = arc;
        this.fillColor = fillColor;
        this.borderColor = borderColor;
        this.shadow = shadow;
        setOpaque(false);
    }

    public void setArc(int arc) {
        this.arc = arc;
        repaint();
    }

    public void setFillColor(Color fillColor) {
        this.fillColor = fillColor;
        repaint();
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }

    public void setShadow(boolean shadow) {
        this.shadow = shadow;
        repaint();
    }

    public Color getFillColor() {
        return fillColor;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int width = getWidth();
        int height = getHeight();
        int bodyHeight = shadow ? Math.max(0, height - 3) : height;
        int drawWidth = Math.max(0, width - 1);

        if (shadow) {
            g2.setColor(UIHelper.withAlpha(Color.BLACK, UITheme.isDark() ? 55 : 18));
            g2.fillRoundRect(0, 2, drawWidth, Math.max(0, height - 2), arc, arc);
        }
        if (fillColor != null) {
            g2.setColor(fillColor);
            g2.fillRoundRect(0, 0, drawWidth, Math.max(0, bodyHeight - 1), arc, arc);
        }
        if (borderColor != null) {
            g2.setColor(borderColor);
            g2.drawRoundRect(0, 0, drawWidth, Math.max(0, bodyHeight - 2), arc, arc);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
