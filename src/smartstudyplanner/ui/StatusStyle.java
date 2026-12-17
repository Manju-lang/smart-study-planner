package smartstudyplanner.ui;

import smartstudyplanner.model.AppNotification;
import smartstudyplanner.model.Priority;
import smartstudyplanner.model.TaskStatus;

import java.awt.Color;

/**
 * Consistent semantic colors and glyphs for priorities, task statuses and notification levels.
 */
public final class StatusStyle {
    private StatusStyle() {
    }

    public static Color priorityColor(Priority priority) {
        if (priority == null) {
            return UITheme.textMuted();
        }
        return switch (priority) {
            case HIGH -> UITheme.danger();
            case MEDIUM -> UITheme.warning();
            case LOW -> UITheme.info();
        };
    }

    public static Color statusColor(TaskStatus status) {
        if (status == null) {
            return UITheme.textMuted();
        }
        return switch (status) {
            case PENDING -> UITheme.textMuted();
            case IN_PROGRESS -> UITheme.info();
            case COMPLETED -> UITheme.success();
        };
    }

    public static Color notificationColor(AppNotification.Level level) {
        if (level == null) {
            return UITheme.info();
        }
        return switch (level) {
            case DANGER -> UITheme.danger();
            case WARNING -> UITheme.warning();
            case SUCCESS -> UITheme.success();
            case INFO -> UITheme.info();
        };
    }

    public static IconFactory.Glyph notificationGlyph(AppNotification.Level level) {
        if (level == null) {
            return IconFactory.Glyph.INFO;
        }
        return switch (level) {
            case DANGER -> IconFactory.Glyph.ALERT;
            case WARNING -> IconFactory.Glyph.CLOCK;
            case SUCCESS -> IconFactory.Glyph.CHECK;
            case INFO -> IconFactory.Glyph.INFO;
        };
    }
}
