package smartstudyplanner.ui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Non-opaque panel with a rounded diagonal gradient background.
 */
public class GradientPanel extends JPanel {
    private Color startColor;
    private Color endColor;
    private int arc;

    public GradientPanel(Color startColor, Color endColor, int arc) {
        this.startColor = startColor;
        this.endColor = endColor;
        this.arc = arc;
        setOpaque(false);
    }

    public void setGradient(Color startColor, Color endColor) {
        this.startColor = startColor;
        this.endColor = endColor;
        repaint();
    }

    public void setArc(int arc) {
        this.arc = arc;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int width = Math.max(1, getWidth());
        int height = Math.max(1, getHeight());
        g2.setPaint(new GradientPaint(0, 0, startColor, width, height, endColor));
        g2.fillRoundRect(0, 0, width, height, arc, arc);
        g2.dispose();
        super.paintComponent(g);
    }
}
