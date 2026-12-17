package smartstudyplanner.util;

import java.util.ArrayList;
import java.util.List;

/**
 * Minimal RFC-4180 style CSV encoder/decoder supporting commas, quotes, CR/LF and embedded newlines.
 */
public final class CsvUtil {
    private CsvUtil() {
    }

    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.indexOf(',') >= 0
                || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0
                || (!value.isEmpty() && (Character.isWhitespace(value.charAt(0))
                || Character.isWhitespace(value.charAt(value.length() - 1))));
        if (!needsQuotes) {
            return value;
        }
        return '"' + value.replace("\"", "\"\"") + '"';
    }

    public static String encodeRow(List<String> fields) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(escape(fields.get(i)));
        }
        return builder.toString();
    }

    public static List<List<String>> parse(String content) throws DataAccessException {
        List<List<String>> records = new ArrayList<>();
        if (content == null || content.isEmpty()) {
            return records;
        }
        if (content.charAt(0) == '\uFEFF') {
            content = content.substring(1);
        }

        List<String> record = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean touched = false;

        int i = 0;
        while (i < content.length()) {
            char c = content.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < content.length() && content.charAt(i + 1) == '"') {
                        field.append('"');
                        i += 2;
                        continue;
                    }
                    inQuotes = false;
                    touched = true;
                } else {
                    field.append(c);
                }
                i++;
                continue;
            }

            if (c == '"' && field.length() == 0) {
                inQuotes = true;
                touched = true;
            } else if (c == ',') {
                record.add(field.toString());
                field.setLength(0);
                touched = true;
            } else if (c == '\r' || c == '\n') {
                if (touched || record.size() > 0 || field.length() > 0) {
                    record.add(field.toString());
                    records.add(record);
                }
                record = new ArrayList<>();
                field.setLength(0);
                touched = false;
                if (c == '\r' && i + 1 < content.length() && content.charAt(i + 1) == '\n') {
                    i++;
                }
            } else {
                field.append(c);
                touched = true;
            }
            i++;
        }

        if (inQuotes) {
            throw new DataAccessException("Malformed CSV data: a quoted field was not closed.");
        }
        if (touched || record.size() > 0 || field.length() > 0) {
            record.add(field.toString());
            records.add(record);
        }
        return records;
    }
}
