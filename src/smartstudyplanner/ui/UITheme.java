package smartstudyplanner.ui;

import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Locale;

/**
 * Central color and typography palette for both light and dark appearances.
 * Colors are resolved on demand so a theme switch only requires rebuilding the UI.
 */
public final class UITheme {
    private static boolean dark = false;
    private static final String FAMILY = resolveFamily();

    static {
        applyComponentDefaults();
    }

    private UITheme() {
    }

    private static String resolveFamily() {
        try {
            String[] names = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
            for (String preferred : new String[]{"Segoe UI", "Inter", "SF Pro Text", "Helvetica Neue", "DejaVu Sans"}) {
                for (String available : names) {
                    if (available.equalsIgnoreCase(preferred)) {
                        return preferred;
                    }
                }
            }
        } catch (Throwable ignored) {
            // Headless or restricted environments fall back to the logical sans-serif font.
        }
        return Font.SANS_SERIF;
    }

    public static boolean isDark() {
        return dark;
    }

    public static void setDark(boolean value) {
        dark = value;
        applyComponentDefaults();
    }

    /**
     * Keeps platform look-and-feel controls (combo boxes, spinners, popup lists and text fields)
     * on the same palette as the custom-painted widgets. Called whenever the theme changes and
     * before the UI is rebuilt.
     */
    private static void applyComponentDefaults() {
        Color surface = surfaceAlt();
        Color text = text();
        Color selection = tint(primary(), surface, 0.24);
        UIManager.put("ComboBox.background", new ColorUIResource(surface));
        UIManager.put("ComboBox.foreground", new ColorUIResource(text));
        UIManager.put("ComboBox.selectionBackground", new ColorUIResource(selection));
        UIManager.put("ComboBox.selectionForeground", new ColorUIResource(text));
        UIManager.put("ComboBox.disabledBackground", new ColorUIResource(surfaceAlt()));
        UIManager.put("ComboBox.disabledForeground", new ColorUIResource(textMuted()));
        UIManager.put("ComboBox.buttonBackground", new ColorUIResource(surface));
        UIManager.put("ComboBox.buttonHighlight", new ColorUIResource(surface));
        UIManager.put("ComboBox.buttonShadow", new ColorUIResource(border()));
        UIManager.put("ComboBox.buttonDarkShadow", new ColorUIResource(border()));
        UIManager.put("Spinner.background", new ColorUIResource(surface));
        UIManager.put("Spinner.foreground", new ColorUIResource(text));
        UIManager.put("Spinner.disabledBackground", new ColorUIResource(surfaceAlt()));
        UIManager.put("Spinner.disabledForeground", new ColorUIResource(textMuted()));
        UIManager.put("FormattedTextField.background", new ColorUIResource(surface));
        UIManager.put("FormattedTextField.foreground", new ColorUIResource(text));
        UIManager.put("FormattedTextField.caretForeground", new ColorUIResource(primary()));
        UIManager.put("FormattedTextField.inactiveBackground", new ColorUIResource(surface));
        UIManager.put("FormattedTextField.inactiveForeground", new ColorUIResource(text()));
        UIManager.put("TextField.background", new ColorUIResource(surface));
        UIManager.put("TextField.foreground", new ColorUIResource(text));
        UIManager.put("TextField.caretForeground", new ColorUIResource(primary()));
        UIManager.put("List.background", new ColorUIResource(surface()));
        UIManager.put("List.foreground", new ColorUIResource(text));
        UIManager.put("List.selectionBackground", new ColorUIResource(selection));
        UIManager.put("List.selectionForeground", new ColorUIResource(text));
        UIManager.put("PopupMenu.background", new ColorUIResource(surface()));
        UIManager.put("ToolTip.background", new ColorUIResource(dark ? new Color(0x1E293B) : new Color(0x0F172A)));
        UIManager.put("ToolTip.foreground", new ColorUIResource(dark ? text() : Color.WHITE));
        UIManager.put("OptionPane.background", new ColorUIResource(surface()));
        UIManager.put("OptionPane.messageForeground", new ColorUIResource(text()));
    }

    private static Color tint(Color color, Color background, double weight) {
        double w = Math.max(0.0, Math.min(1.0, weight));
        return new Color(
                (int) Math.round(color.getRed() * w + background.getRed() * (1 - w)),
                (int) Math.round(color.getGreen() * w + background.getGreen() * (1 - w)),
                (int) Math.round(color.getBlue() * w + background.getBlue() * (1 - w)));
    }

    public static Font font(int style, float size) {
        return new Font(FAMILY, style, 1).deriveFont(style, size);
    }

    public static Color bg() {
        return dark ? new Color(0x0B1220) : new Color(0xF4F6FB);
    }

    public static Color surface() {
        return dark ? new Color(0x121D30) : Color.WHITE;
    }

    public static Color surfaceAlt() {
        return dark ? new Color(0x1A2940) : new Color(0xF1F5F9);
    }

    public static Color border() {
        return dark ? new Color(0x263650) : new Color(0xE2E8F0);
    }

    public static Color text() {
        return dark ? new Color(0xF1F5F9) : new Color(0x0F172A);
    }

    public static Color textMuted() {
        return dark ? new Color(0x94A3B8) : new Color(0x64748B);
    }

    public static Color primary() {
        return dark ? new Color(0x818CF8) : new Color(0x6366F1);
    }

    public static Color primaryStrong() {
        return dark ? new Color(0x6366F1) : new Color(0x4F46E5);
    }

    public static Color accent() {
        return dark ? new Color(0xA78BFA) : new Color(0x8B5CF6);
    }

    public static Color success() {
        return dark ? new Color(0x34D399) : new Color(0x10B981);
    }

    public static Color warning() {
        return dark ? new Color(0xFBBF24) : new Color(0xF59E0B);
    }

    public static Color danger() {
        return dark ? new Color(0xF87171) : new Color(0xEF4444);
    }

    public static Color info() {
        return dark ? new Color(0x38BDF8) : new Color(0x0EA5E9);
    }

    public static Color track() {
        return dark ? new Color(0x24334F) : new Color(0xE8EDF5);
    }

    public static Color onPrimary() {
        return Color.WHITE;
    }

    public static Color sidebarBg() {
        return dark ? new Color(0x070D19) : new Color(0x0F172A);
    }

    public static Color sidebarText() {
        return new Color(0xA9B6CC);
    }

    public static Color sidebarActiveBg() {
        return dark ? new Color(0x16243C) : new Color(0x1E293B);
    }

    public static Color sidebarHover() {
        return dark ? new Color(0x101B2E) : new Color(0x172033);
    }

    public static Color sidebarMuted() {
        return new Color(0x64748B);
    }

    public static Color sidebarCard() {
        return dark ? new Color(0x111D30) : new Color(0x1A2740);
    }

    /**
     * Returns the base chart palette, adapting slightly for dark surfaces.
     */
    public static Color[] chartPalette() {
        return new Color[]{primary(), info(), success(), warning(), accent(), danger(), new Color(0x14B8A6)};
    }

    public static String hex(Color color) {
        return String.format(Locale.ROOT, "#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
    }
}
