package smartstudyplanner.ui;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Crisp vector icons rendered with Graphics2D on a 24x24 design grid.
 */
public final class IconFactory {
    public enum Glyph {
        DASHBOARD, BOOK, TASKS, SPARKLES, CLOCK, CHART, BELL, SUN, MOON, PLUS, EDIT, TRASH, SEARCH,
        CALENDAR, PLAY, PAUSE, STOP, TARGET, FLAME, CHECK, ALERT, INFO, ARROW_RIGHT, GRADUATION,
        TIMER, REFRESH, USER, X, CHEVRON_RIGHT, TROPHY, BOOKMARK
    }

    private IconFactory() {
    }

    public static Icon icon(Glyph glyph, int size, Color color) {
        return new GlyphIcon(glyph, size, color);
    }

    private static final class GlyphIcon implements Icon {
        private final Glyph glyph;
        private final int size;
        private final Color color;

        private GlyphIcon(Glyph glyph, int size, Color color) {
            this.glyph = glyph;
            this.size = size;
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.translate(x, y);
            double scale = size / 24.0;
            g2.scale(scale, scale);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            paintGlyph(g2, glyph);
            g2.dispose();
        }
    }

    private static void paintGlyph(Graphics2D g, Glyph glyph) {
        switch (glyph) {
            case DASHBOARD -> {
                g.fill(new RoundRectangle2D.Double(3, 3, 7.6, 7.6, 2.4, 2.4));
                g.fill(new RoundRectangle2D.Double(13.4, 3, 7.6, 7.6, 2.4, 2.4));
                g.fill(new RoundRectangle2D.Double(3, 13.4, 7.6, 7.6, 2.4, 2.4));
                g.fill(new RoundRectangle2D.Double(13.4, 13.4, 7.6, 7.6, 2.4, 2.4));
            }
            case BOOK -> {
                Path2D.Double book = new Path2D.Double();
                book.moveTo(12, 6.2);
                book.curveTo(10, 4.7, 6.6, 4.2, 3.5, 4.7);
                book.lineTo(3.5, 18.6);
                book.curveTo(6.6, 18.1, 10, 18.7, 12, 20.2);
                book.curveTo(14, 18.7, 17.4, 18.1, 20.5, 18.6);
                book.lineTo(20.5, 4.7);
                book.curveTo(17.4, 4.2, 14, 4.7, 12, 6.2);
                book.closePath();
                g.draw(book);
                line(g, 12, 6.2, 12, 20.2);
            }
            case TASKS -> {
                g.draw(new RoundRectangle2D.Double(3.4, 3.4, 17.2, 17.2, 5, 5));
                polyline(g, 7.4, 12.2, 10.6, 15.3, 16.6, 8.5);
            }
            case SPARKLES -> {
                g.fill(star(9.4, 13.2, 6.6));
                g.fill(star(18.2, 5.8, 3.3));
                g.fill(new Ellipse2D.Double(16.7, 16.4, 2.4, 2.4));
            }
            case CLOCK -> {
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                polyline(g, 12, 7.2, 12, 12.2, 15.6, 14.3);
            }
            case CHART -> {
                g.draw(new Path2D.Double() {{
                    moveTo(3, 3.2);
                    lineTo(3, 21);
                    lineTo(21, 21);
                }});
                g.fill(new RoundRectangle2D.Double(6.2, 12.5, 3.2, 7, 1.6, 1.6));
                g.fill(new RoundRectangle2D.Double(10.4, 7.5, 3.2, 12, 1.6, 1.6));
                g.fill(new RoundRectangle2D.Double(14.6, 10.2, 3.2, 9.3, 1.6, 1.6));
            }
            case BELL -> {
                Path2D.Double bell = new Path2D.Double();
                bell.moveTo(5.4, 17);
                bell.lineTo(6.3, 15.8);
                bell.lineTo(6.3, 11.2);
                bell.curveTo(6.3, 8.4, 8.3, 6.3, 12, 6.3);
                bell.curveTo(15.7, 6.3, 17.7, 8.4, 17.7, 11.2);
                bell.lineTo(17.7, 15.8);
                bell.lineTo(18.6, 17);
                bell.closePath();
                g.draw(bell);
                line(g, 12, 3.5, 12, 6.2);
                g.fill(new Ellipse2D.Double(10.4, 18.0, 3.2, 3.0));
            }
            case SUN -> {
                g.draw(new Ellipse2D.Double(8, 8, 8, 8));
                for (int i = 0; i < 8; i++) {
                    double angle = Math.toRadians(i * 45.0);
                    double cos = Math.cos(angle);
                    double sin = Math.sin(angle);
                    line(g, 12 + cos * 6.4, 12 + sin * 6.4, 12 + cos * 8.9, 12 + sin * 8.9);
                }
            }
            case MOON -> {
                Area moon = new Area(new Ellipse2D.Double(3.0, 2.6, 17.2, 17.2));
                moon.subtract(new Area(new Ellipse2D.Double(7.8, 0.8, 15.0, 15.0)));
                g.fill(moon);
            }
            case PLUS -> {
                line(g, 12, 5, 12, 19);
                line(g, 5, 12, 19, 12);
            }
            case EDIT -> {
                Path2D.Double pencil = new Path2D.Double();
                pencil.moveTo(3.2, 20.8);
                pencil.lineTo(4.0, 16.6);
                pencil.lineTo(15.2, 5.4);
                pencil.curveTo(15.9, 4.7, 17.1, 4.7, 17.8, 5.4);
                pencil.lineTo(18.6, 6.2);
                pencil.curveTo(19.3, 6.9, 19.3, 8.1, 18.6, 8.8);
                pencil.lineTo(7.4, 20.0);
                pencil.closePath();
                g.draw(pencil);
                line(g, 14.0, 6.6, 17.4, 10.0);
            }
            case TRASH -> {
                line(g, 4, 7, 20, 7);
                Path2D.Double lid = new Path2D.Double();
                lid.moveTo(9, 7);
                lid.lineTo(9, 5.2);
                lid.curveTo(9, 4.5, 9.5, 4, 10.2, 4);
                lid.lineTo(13.8, 4);
                lid.curveTo(14.5, 4, 15, 4.5, 15, 5.2);
                lid.lineTo(15, 7);
                g.draw(lid);
                Path2D.Double body = new Path2D.Double();
                body.moveTo(6.5, 7);
                body.lineTo(7.4, 19);
                body.curveTo(7.5, 20.1, 8.3, 20.8, 9.4, 20.8);
                body.lineTo(14.6, 20.8);
                body.curveTo(15.7, 20.8, 16.5, 20.1, 16.6, 19);
                body.lineTo(17.5, 7);
                g.draw(body);
                line(g, 10, 11, 10.2, 16.5);
                line(g, 14, 11, 13.8, 16.5);
            }
            case SEARCH -> {
                g.draw(new Ellipse2D.Double(3.5, 3.5, 13, 13));
                line(g, 15.5, 15.5, 20.5, 20.5);
            }
            case CALENDAR -> {
                g.draw(new RoundRectangle2D.Double(3.5, 5, 17, 16, 4.2, 4.2));
                line(g, 3.5, 9.8, 20.5, 9.8);
                line(g, 8, 3, 8, 7);
                line(g, 16, 3, 16, 7);
                for (double y : new double[]{13.6, 17.2}) {
                    for (double x : new double[]{8.0, 12.0, 16.0}) {
                        g.fill(new Ellipse2D.Double(x - 0.85, y - 0.85, 1.7, 1.7));
                    }
                }
            }
            case PLAY -> {
                Path2D.Double triangle = new Path2D.Double();
                triangle.moveTo(7.6, 4.8);
                triangle.lineTo(19.4, 12);
                triangle.lineTo(7.6, 19.2);
                triangle.closePath();
                g.fill(triangle);
            }
            case PAUSE -> {
                g.fill(new RoundRectangle2D.Double(6.2, 4.8, 4.0, 14.4, 1.5, 1.5));
                g.fill(new RoundRectangle2D.Double(13.8, 4.8, 4.0, 14.4, 1.5, 1.5));
            }
            case STOP -> g.fill(new RoundRectangle2D.Double(5.6, 5.6, 12.8, 12.8, 3, 3));
            case TARGET -> {
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g.draw(new Ellipse2D.Double(7.2, 7.2, 9.6, 9.6));
                g.fill(new Ellipse2D.Double(10.3, 10.3, 3.4, 3.4));
            }
            case FLAME -> {
                Path2D.Double outer = new Path2D.Double();
                outer.moveTo(12.3, 2.8);
                outer.curveTo(12.8, 6.2, 17.8, 8.5, 17.8, 14.3);
                outer.curveTo(17.8, 18.0, 15.2, 20.8, 12.0, 20.8);
                outer.curveTo(8.8, 20.8, 6.2, 18.0, 6.2, 14.3);
                outer.curveTo(6.2, 10.8, 9.4, 8.4, 12.3, 2.8);
                outer.closePath();
                g.draw(outer);
                Path2D.Double inner = new Path2D.Double();
                inner.moveTo(12, 13.2);
                inner.curveTo(12, 15.2, 14.1, 16.0, 14.1, 17.5);
                inner.curveTo(14.1, 19.0, 13.2, 20.0, 12, 20.0);
                inner.curveTo(10.8, 20.0, 9.9, 19.0, 9.9, 17.5);
                inner.curveTo(9.9, 15.8, 12, 15.2, 12, 13.2);
                g.draw(inner);
            }
            case CHECK -> {
                g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                polyline(g, 4.5, 12.5, 9.5, 17.5, 19.5, 6.8);
            }
            case ALERT -> {
                Path2D.Double triangle = new Path2D.Double();
                triangle.moveTo(12, 3.2);
                triangle.lineTo(21.6, 20);
                triangle.lineTo(2.4, 20);
                triangle.closePath();
                g.draw(triangle);
                line(g, 12, 9.2, 12, 14.2);
                g.fill(new Ellipse2D.Double(10.9, 16.1, 2.2, 2.2));
            }
            case INFO -> {
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                line(g, 12, 11, 12, 16.6);
                g.fill(new Ellipse2D.Double(10.9, 7.0, 2.2, 2.2));
            }
            case ARROW_RIGHT -> {
                line(g, 4, 12, 20, 12);
                polyline(g, 14.5, 6.5, 20, 12, 14.5, 17.5);
            }
            case GRADUATION -> {
                Path2D.Double cap = new Path2D.Double();
                cap.moveTo(2.4, 9.4);
                cap.lineTo(12, 4.6);
                cap.lineTo(21.6, 9.4);
                cap.lineTo(12, 14.2);
                cap.closePath();
                g.draw(cap);
                Path2D.Double base = new Path2D.Double();
                base.moveTo(6.4, 11.5);
                base.lineTo(6.4, 15.8);
                base.curveTo(6.4, 17.8, 9.0, 19.2, 12, 19.2);
                base.curveTo(15.0, 19.2, 17.6, 17.8, 17.6, 15.8);
                base.lineTo(17.6, 11.5);
                g.draw(base);
                line(g, 21.6, 9.4, 21.6, 15.2);
                g.fill(new Ellipse2D.Double(20.7, 15.0, 1.8, 1.8));
            }
            case TIMER -> {
                g.draw(new Ellipse2D.Double(4, 5.4, 16, 16));
                line(g, 9, 2.8, 15, 2.8);
                line(g, 12, 2.8, 12, 5.4);
                polyline(g, 12, 9.2, 12, 13.4, 15.5, 15.4);
            }
            case REFRESH -> {
                double cx = 12;
                double cy = 12;
                double r = 7.6;
                g.draw(new Arc2D.Double(cx - r, cy - r, 2 * r, 2 * r, 35, 135, Arc2D.OPEN));
                g.draw(new Arc2D.Double(cx - r, cy - r, 2 * r, 2 * r, 215, 135, Arc2D.OPEN));
                arrowHeadAtAngle(g, cx, cy, r, 170);
                arrowHeadAtAngle(g, cx, cy, r, 350);
            }
            case USER -> {
                g.draw(new Ellipse2D.Double(8.2, 3.4, 7.6, 7.6));
                Path2D.Double shoulders = new Path2D.Double();
                shoulders.moveTo(4.8, 20.4);
                shoulders.curveTo(5.1, 16.8, 8.0, 14.4, 12, 14.4);
                shoulders.curveTo(16.0, 14.4, 18.9, 16.8, 19.2, 20.4);
                g.draw(shoulders);
            }
            case X -> {
                line(g, 6, 6, 18, 18);
                line(g, 18, 6, 6, 18);
            }
            case CHEVRON_RIGHT -> polyline(g, 8.5, 5, 15.5, 12, 8.5, 19);
            case TROPHY -> {
                Path2D.Double cup = new Path2D.Double();
                cup.moveTo(7.5, 4);
                cup.lineTo(16.5, 4);
                cup.lineTo(16.5, 8.8);
                cup.curveTo(16.5, 11.9, 14.6, 14.2, 12, 14.2);
                cup.curveTo(9.4, 14.2, 7.5, 11.9, 7.5, 8.8);
                cup.closePath();
                g.draw(cup);
                Path2D.Double leftHandle = new Path2D.Double();
                leftHandle.moveTo(7.5, 5.6);
                leftHandle.lineTo(5.0, 5.6);
                leftHandle.curveTo(5.1, 8.3, 6.1, 9.9, 7.9, 10.3);
                g.draw(leftHandle);
                Path2D.Double rightHandle = new Path2D.Double();
                rightHandle.moveTo(16.5, 5.6);
                rightHandle.lineTo(19.0, 5.6);
                rightHandle.curveTo(18.9, 8.3, 17.9, 9.9, 16.1, 10.3);
                g.draw(rightHandle);
                line(g, 12, 14.2, 12, 19.5);
                line(g, 8, 20.5, 16, 20.5);
            }
            case BOOKMARK -> {
                Path2D.Double bookmark = new Path2D.Double();
                bookmark.moveTo(6.5, 3.5);
                bookmark.lineTo(17.5, 3.5);
                bookmark.lineTo(17.5, 20.7);
                bookmark.lineTo(12, 16.9);
                bookmark.lineTo(6.5, 20.7);
                bookmark.closePath();
                g.draw(bookmark);
            }
            default -> {
                // All glyphs are handled above; an unknown value draws nothing.
            }
        }
    }

    private static void line(Graphics2D g, double x1, double y1, double x2, double y2) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        g.draw(path);
    }

    private static void polyline(Graphics2D g, double... coordinates) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(coordinates[0], coordinates[1]);
        for (int i = 2; i + 1 < coordinates.length; i += 2) {
            path.lineTo(coordinates[i], coordinates[i + 1]);
        }
        g.draw(path);
    }

    private static Path2D.Double star(double cx, double cy, double radius) {
        Path2D.Double path = new Path2D.Double();
        double inner = radius * 0.14;
        path.moveTo(cx, cy - radius);
        path.quadTo(cx + inner, cy - inner, cx + radius, cy);
        path.quadTo(cx + inner, cy + inner, cx, cy + radius);
        path.quadTo(cx - inner, cy + inner, cx - radius, cy);
        path.quadTo(cx - inner, cy - inner, cx, cy - radius);
        path.closePath();
        return path;
    }

    private static void arrowHeadAtAngle(Graphics2D g, double cx, double cy, double r, double angleDeg) {
        double a = Math.toRadians(angleDeg);
        double tipX = cx + r * Math.cos(a);
        double tipY = cy - r * Math.sin(a);
        double dx = -Math.sin(a);
        double dy = -Math.cos(a);
        double backX = tipX - dx * 3.3;
        double backY = tipY - dy * 3.3;
        double normalX = -dy * 2.0;
        double normalY = dx * 2.0;
        line(g, tipX, tipY, backX + normalX, backY + normalY);
        line(g, tipX, tipY, backX - normalX, backY - normalY);
    }
}
