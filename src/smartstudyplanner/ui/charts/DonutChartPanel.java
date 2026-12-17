package smartstudyplanner.ui.charts;

import smartstudyplanner.ui.UITheme;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;

/**
 * Rounded donut chart for task status breakdown or overall completion.
 */
public class DonutChartPanel extends JPanel {
    private double[] values = new double[0];
    private Color[] colors = new Color[0];
    private String centerTitle = "0%";
    private String centerSubtitle = "";

    public DonutChartPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(190, 190));
        setMinimumSize(new Dimension(140, 140));
    }

    public void setData(double[] values, Color[] colors, String centerTitle, String centerSubtitle) {
        this.values = values == null ? new double[0] : values.clone();
        this.colors = colors == null ? new Color[0] : colors.clone();
        this.centerTitle = centerTitle == null ? "" : centerTitle;
        this.centerSubtitle = centerSubtitle == null ? "" : centerSubtitle;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int width = getWidth();
        int height = getHeight();
        int size = Math.min(width, height) - 16;
        if (size <= 20) {
            g2.dispose();
            return;
        }
        float outerStroke = Math.max(13f, size * 0.135f);
        double x = (width - size) / 2.0;
        double y = (height - size) / 2.0;

        g2.setStroke(new BasicStroke(outerStroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(UITheme.track());
        g2.draw(new Arc2D.Double(x, y, size, size, 0, 360, Arc2D.OPEN));

        double total = 0.0;
        for (double value : values) {
            if (value > 0) {
                total += value;
            }
        }
        if (total > 0) {
            double start = 90.0;
            for (int i = 0; i < values.length; i++) {
                if (values[i] <= 0) {
                    continue;
                }
                double extent = -(values[i] / total) * 360.0;
                Color color = colors.length == 0 ? UITheme.primary() : colors[i % colors.length];
                g2.setColor(color);
                g2.draw(new Arc2D.Double(x, y, size, size, start, extent, Arc2D.OPEN));
                start += extent;
            }
        }

        float titleSize = Math.max(20f, Math.min(30f, size * 0.19f));
        g2.setFont(UITheme.font(Font.BOLD, titleSize));
        g2.setColor(UITheme.text());
        FontMetrics titleMetrics = g2.getFontMetrics();
        int titleX = (width - titleMetrics.stringWidth(centerTitle)) / 2;
        int centerY = height / 2;
        g2.drawString(centerTitle, titleX, centerY + titleMetrics.getAscent() / 2 - 3);

        if (!centerSubtitle.isEmpty()) {
            Font subtitleFont = UITheme.font(Font.PLAIN, 11.5f);
            g2.setFont(subtitleFont);
            g2.setColor(UITheme.textMuted());
            FontMetrics subtitleMetrics = g2.getFontMetrics();
            g2.drawString(centerSubtitle, (width - subtitleMetrics.stringWidth(centerSubtitle)) / 2,
                    centerY + titleMetrics.getAscent() / 2 + 14);
        }
        g2.dispose();
    }
}
