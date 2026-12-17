package smartstudyplanner.util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;

/**
 * Formatting, parsing and calendar helpers based on the java.time API.
 */
public final class DateTimeUtil {
    private static final DateTimeFormatter DISPLAY_DATE =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DISPLAY_SHORT_DATE =
            DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH);
    private static final DateTimeFormatter DISPLAY_DATE_TIME =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter LONG_DATE =
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter INPUT_DATE =
            DateTimeFormatter.ofPattern("dd-MM-uuuu", Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter TIME_ONLY =
            DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter WEEKDAY =
            DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH);

    private DateTimeUtil() {
    }

    /**
     * Parses a strict dd-MM-yyyy date. Invalid calendars such as 31-02-2026 are rejected.
     */
    public static LocalDate parseInputDate(String text) throws ValidationException {
        if (text == null || text.trim().isEmpty()) {
            throw new ValidationException("Date is required. Use dd-mm-yyyy, for example 25-12-2026.");
        }
        try {
            return LocalDate.parse(text.trim(), INPUT_DATE);
        } catch (DateTimeParseException e) {
            throw new ValidationException(
                    "Enter a valid date in dd-mm-yyyy format (for example, 25-12-2026).");
        }
    }

    public static String formatInputDate(LocalDate date) {
        return date == null ? "" : date.format(INPUT_DATE);
    }

    public static String formatDate(LocalDate date) {
        return date == null ? "—" : date.format(DISPLAY_DATE);
    }

    public static String formatShortDate(LocalDate date) {
        return date == null ? "—" : date.format(DISPLAY_SHORT_DATE);
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "—" : dateTime.format(DISPLAY_DATE_TIME);
    }

    public static String formatTime(LocalDateTime dateTime) {
        return dateTime == null ? "—" : dateTime.format(TIME_ONLY);
    }

    public static String formatLongDate(LocalDate date) {
        return date == null ? "—" : date.format(LONG_DATE);
    }

    public static String formatWeekday(LocalDate date) {
        return date == null ? "" : date.format(WEEKDAY);
    }

    public static LocalDate startOfWeek(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    public static String greeting(LocalDateTime dateTime) {
        int hour = dateTime.getHour();
        if (hour < 12) {
            return "Good morning";
        }
        if (hour < 17) {
            return "Good afternoon";
        }
        return "Good evening";
    }

    /**
     * Formats hours with one decimal place, e.g. "2.5 h".
     */
    public static String formatHours(double hours) {
        return String.format(Locale.ENGLISH, "%.1f h", Math.max(0.0, hours));
    }

    /**
     * Formats a second count as MM:SS (e.g. 3600 -> "60:00").
     */
    public static String formatClock(int totalSeconds) {
        int safe = Math.max(0, totalSeconds);
        int minutes = safe / 60;
        int seconds = safe % 60;
        return String.format(Locale.ENGLISH, "%02d:%02d", minutes, seconds);
    }

    /**
     * Formats minutes as "45m", "1h" or "1h 30m".
     */
    public static String formatMinutes(int minutes) {
        int safe = Math.max(0, minutes);
        int hours = safe / 60;
        int mins = safe % 60;
        if (hours > 0 && mins > 0) {
            return hours + "h " + mins + "m";
        }
        if (hours > 0) {
            return hours + "h";
        }
        return mins + "m";
    }

    /**
     * Formats seconds as a rounded-up minute duration for history labels.
     */
    public static String formatDurationFromSeconds(int seconds) {
        int safe = Math.max(0, seconds);
        if (safe < 60) {
            return safe + "s";
        }
        return formatMinutes((int) Math.round(safe / 60.0));
    }

    public static String relativeDayLabel(LocalDate date, LocalDate today) {
        long days = java.time.temporal.ChronoUnit.DAYS.between(today, date);
        if (days == 0) {
            return "Today";
        }
        if (days == 1) {
            return "Tomorrow";
        }
        if (days == -1) {
            return "Yesterday";
        }
        if (days < 0) {
            return Math.abs(days) + "d overdue";
        }
        return "In " + days + "d";
    }
}
