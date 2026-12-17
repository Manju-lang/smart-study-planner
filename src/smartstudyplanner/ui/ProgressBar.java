package smartstudyplanner.ui;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Slim rounded progress bar drawn directly with Graphics2D.
 */
public class ProgressBar extends JComponent {
    private double ratio;
    private Color fillColor;
    private int thickness;

    public ProgressBar(Color fillColor) {
        this(fillColor, 8);
    }

    public ProgressBar(Color fillColor, int thickness) {
        this.fillColor = fillColor;
        this.thickness = thickness;
        setOpaque(false);
        setPreferredSize(new Dimension(120, thickness));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, thickness));
        setMinimumSize(new Dimension(40, thickness));
    }

    public void setRatio(double ratio) {
        this.ratio = Math.max(0.0, Math.min(1.0, ratio));
        repaint();
    }

    public void setFillColor(Color fillColor) {
        this.fillColor = fillColor;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        return new Dimension(size.width, thickness);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int width = getWidth();
        int height = thickness;
        int y = Math.max(0, (getHeight() - height) / 2);
        g2.setColor(UITheme.track());
        g2.fillRoundRect(0, y, width, height, height, height);
        if (ratio > 0 && width > 0) {
            int fillWidth = Math.max(height, (int) Math.round(width * ratio));
            fillWidth = Math.min(width, fillWidth);
            g2.setColor(fillColor);
            g2.fillRoundRect(0, y, fillWidth, height, height, height);
        }
        g2.dispose();
    }
}
