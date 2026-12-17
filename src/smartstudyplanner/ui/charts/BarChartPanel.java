package smartstudyplanner.ui.charts;

import smartstudyplanner.ui.UIHelper;
import smartstudyplanner.ui.UITheme;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;
import java.util.Locale;

/**
 * Lightweight bar chart for daily study hours or tasks completed, with an optional dashed goal line.
 */
public class BarChartPanel extends JPanel {
    private List<String> labels = List.of();
    private double[] values = new double[0];
    private double target;
    private Color barColor = UITheme.primary();
    private String emptyMessage = "No activity recorded yet";
    private String unit = "h";

    public BarChartPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(460, 246));
        setMinimumSize(new Dimension(260, 190));
    }

    public void setData(List<String> labels, double[] values, double target, Color barColor) {
        this.labels = labels == null ? List.of() : List.copyOf(labels);
        this.values = values == null ? new double[0] : values.clone();
        this.target = target;
        this.barColor = barColor;
        repaint();
    }

    public void setUnit(String unit) {
        this.unit = unit == null ? "" : unit;
        repaint();
    }

    public void setEmptyMessage(String emptyMessage) {
        this.emptyMessage = emptyMessage == null ? "" : emptyMessage;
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
        if (width < 120 || height < 100) {
            g2.dispose();
            return;
        }
        int left = 42;
        int right = 14;
        int top = 26;
        int bottom = 30;
        int plotWidth = Math.max(1, width - left - right);
        int plotHeight = Math.max(1, height - top - bottom);
        int baseY = top + plotHeight;

        int count = Math.min(labels.size(), values.length);
        double maxValue = Math.max(0.0, target);
        double sum = 0.0;
        for (int i = 0; i < count; i++) {
            double value = Math.max(0.0, values[i]);
            maxValue = Math.max(maxValue, value);
            sum += value;
        }
        if (maxValue <= 0.0) {
            maxValue = 1.0;
        }
        double maxDisplay = niceMaximum(maxValue * 1.18);

        Font axisFont = UITheme.font(Font.PLAIN, 11.5f);
        g2.setFont(axisFont);
        FontMetrics axisMetrics = g2.getFontMetrics();
        for (int i = 0; i <= 4; i++) {
            double tickValue = maxDisplay * i / 4.0;
            int y = baseY - (int) Math.round(plotHeight * i / 4.0);
            g2.setColor(i == 0 ? UITheme.border() : UIHelper.withAlpha(UITheme.border(), 150));
            g2.setStroke(new BasicStroke(i == 0 ? 1.3f : 1f));
            g2.drawLine(left, y, left + plotWidth, y);
            String tick = formatValue(tickValue);
            g2.setColor(UITheme.textMuted());
            g2.drawString(tick, left - 8 - axisMetrics.stringWidth(tick), y + axisMetrics.getAscent() / 2 - 2);
        }

        // Dashed goal line drawn underneath the bars.
        if (target > 0 && target <= maxDisplay) {
            int goalY = baseY - (int) Math.round(plotHeight * target / maxDisplay);
            g2.setColor(UIHelper.withAlpha(UITheme.warning(), 190));
            g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                    new float[]{5f, 5f}, 0f));
            g2.drawLine(left, goalY, left + plotWidth, goalY);
        }

        if (count == 0 || sum <= 0.0) {
            g2.setFont(UITheme.font(Font.PLAIN, 12.5f));
            g2.setColor(UITheme.textMuted());
            FontMetrics metrics = g2.getFontMetrics();
            int textY = top + plotHeight / 2 + metrics.getAscent() / 2;
            if (emptyMessage.contains("\n")) {
                String[] parts = emptyMessage.split("\\n");
                int startY = textY - (parts.length - 1) * metrics.getHeight() / 2;
                for (int i = 0; i < parts.length; i++) {
                    g2.drawString(parts[i], left + (plotWidth - metrics.stringWidth(parts[i])) / 2,
                            startY + i * metrics.getHeight());
                }
            } else {
                g2.drawString(emptyMessage, left + (plotWidth - metrics.stringWidth(emptyMessage)) / 2, textY);
            }
        }

        // Bars, value labels and x-axis labels.
        double slot = count == 0 ? plotWidth : (double) plotWidth / count;
        double barWidth = Math.max(10.0, Math.min(36.0, slot * 0.5));
        Font valueFont = UITheme.font(Font.BOLD, 11f);
        Font labelFont = UITheme.font(Font.PLAIN, 12f);
        for (int i = 0; i < count; i++) {
            double value = Math.max(0.0, values[i]);
            double centerX = left + slot * i + slot / 2.0;
            int x = (int) Math.round(centerX - barWidth / 2.0);
            int barHeight = (int) Math.round(plotHeight * Math.min(value, maxDisplay) / maxDisplay);
            int y = baseY - barHeight;
            if (value > 0.0 && barHeight > 0) {
                g2.setPaint(new GradientPaint(x, y,
                        UIHelper.mix(barColor, UITheme.surface(), 0.72),
                        x, baseY, barColor));
                int arc = (int) Math.min(10, Math.max(4, barHeight));
                g2.fillRoundRect(x, y, (int) Math.round(barWidth), barHeight, arc, arc);

                String valueText = formatValue(value) + unit;
                g2.setFont(valueFont);
                g2.setColor(UITheme.text());
                FontMetrics valueMetrics = g2.getFontMetrics();
                g2.drawString(valueText, (int) Math.round(centerX - valueMetrics.stringWidth(valueText) / 2.0),
                        Math.max(top - 8, y - 6));
            }

            g2.setFont(labelFont);
            g2.setColor(i == count - 1 ? UITheme.text() : UITheme.textMuted());
            FontMetrics labelMetrics = g2.getFontMetrics();
            String label = labels.get(i);
            g2.drawString(label, (int) Math.round(centerX - labelMetrics.stringWidth(label) / 2.0),
                    baseY + 20);
        }

        if (target > 0 && target <= maxDisplay && sum > 0.0) {
            int goalY = baseY - (int) Math.round(plotHeight * target / maxDisplay);
            String goalText = "Goal " + formatValue(target) + unit;
            g2.setFont(UITheme.font(Font.BOLD, 10.5f));
            FontMetrics gm = g2.getFontMetrics();
            g2.setColor(UITheme.warning());
            g2.drawString(goalText, left + plotWidth - gm.stringWidth(goalText), Math.max(top - 8, goalY - 5));
        }
        g2.dispose();
    }

    private static String formatValue(double value) {
        if (value == 0.0) {
            return "0";
        }
        if (value >= 10.0 || Math.abs(value - Math.rint(value)) < 0.001) {
            return String.format(Locale.ENGLISH, "%.0f", value);
        }
        return String.format(Locale.ENGLISH, "%.1f", value);
    }

    private static double niceMaximum(double raw) {
        if (raw <= 0) {
            return 1.0;
        }
        double magnitude = Math.pow(10, Math.floor(Math.log10(raw)));
        double normalized = raw / magnitude;
        double nice;
        if (normalized <= 1.0) {
            nice = 1.0;
        } else if (normalized <= 2.0) {
            nice = 2.0;
        } else if (normalized <= 2.5) {
            nice = 2.5;
        } else if (normalized <= 5.0) {
            nice = 5.0;
        } else {
            nice = 10.0;
        }
        return nice * magnitude;
    }
}
