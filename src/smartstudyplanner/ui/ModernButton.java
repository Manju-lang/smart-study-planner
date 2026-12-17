package smartstudyplanner.ui;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Custom-painted rounded button with primary, secondary, ghost, soft and danger variants.
 */
public class ModernButton extends JButton {
    public enum Style { PRIMARY, SECONDARY, GHOST, DANGER, SOFT }

    private final Style style;
    private final int arc = 12;

    public ModernButton(String text, Style style) {
        this(text, style, null);
    }

    public ModernButton(String text, Style style, Icon icon) {
        super(text, icon);
        this.style = style;
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setIconTextGap(8);
        setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        setFont(UITheme.font(Font.BOLD, 13f));
        setForeground(UITheme.text());
    }

    /**
     * Makes the button more compact; useful for table row actions and inline controls.
     */
    public ModernButton compact(int vertical, int horizontal, float fontSize) {
        setBorder(BorderFactory.createEmptyBorder(vertical, horizontal, vertical, horizontal));
        setFont(UITheme.font(Font.BOLD, fontSize));
        setIconTextGap(6);
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int width = getWidth();
        int height = getHeight();
        boolean hover = getModel().isRollover() && isEnabled();
        boolean pressed = getModel().isPressed() && isEnabled();

        Color bgStart = null;
        Color bgEnd = null;
        Color borderColor = null;
        Color foreground;

        if (!isEnabled()) {
            bgStart = UITheme.surfaceAlt();
            borderColor = UITheme.border();
            foreground = UITheme.textMuted();
        } else if (style == Style.PRIMARY) {
            bgStart = hover ? UIHelper.mix(UITheme.primaryStrong(), Color.WHITE, 0.86)
                    : UITheme.primaryStrong();
            bgEnd = hover ? UIHelper.mix(UITheme.accent(), Color.WHITE, 0.86) : UITheme.accent();
            if (pressed) {
                bgStart = UIHelper.mix(bgStart, Color.BLACK, 0.88);
                bgEnd = UIHelper.mix(bgEnd, Color.BLACK, 0.88);
            }
            foreground = Color.WHITE;
        } else if (style == Style.SECONDARY) {
            bgStart = hover ? UITheme.surfaceAlt() : UITheme.surface();
            borderColor = hover ? UITheme.primary() : UITheme.border();
            foreground = UITheme.text();
        } else if (style == Style.GHOST) {
            bgStart = hover ? UIHelper.mix(UITheme.primary(), UITheme.surface(), 0.12) : null;
            if (pressed) {
                bgStart = UIHelper.mix(UITheme.primary(), UITheme.surface(), 0.2);
            }
            foreground = hover ? UITheme.primary() : UITheme.text();
        } else if (style == Style.DANGER) {
            bgStart = hover ? UIHelper.mix(UITheme.danger(), Color.BLACK, 0.88) : UITheme.danger();
            foreground = Color.WHITE;
        } else {
            bgStart = UIHelper.mix(UITheme.primary(), UITheme.surface(), hover ? 0.24 : 0.14);
            foreground = UITheme.primary();
        }

        if (bgStart != null) {
            if (bgEnd != null) {
                g2.setPaint(new GradientPaint(0, 0, bgStart, width, height, bgEnd));
            } else {
                g2.setColor(bgStart);
            }
            g2.fillRoundRect(0, 0, Math.max(1, width - 1), Math.max(1, height - 1), arc, arc);
        }
        if (borderColor != null) {
            g2.setColor(borderColor);
            g2.drawRoundRect(0, 0, Math.max(1, width - 2), Math.max(1, height - 2), arc, arc);
        }
        g2.dispose();

        setForeground(foreground);
        super.paintComponent(g);
    }
}
