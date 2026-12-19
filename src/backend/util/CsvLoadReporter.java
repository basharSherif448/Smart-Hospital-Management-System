package backend.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pure backend collector for CSV reading and validation errors (MVC-safe: no Swing imports).
 * Handlers and repositories record exact file/line/reason messages here instead of silently
 * swallowing malformed rows, and the GUI displays them clearly after loading.
 */
public final class CsvLoadReporter {
    private static final List<String> ERRORS = new ArrayList<>();

    private CsvLoadReporter() { }

    public static void clear() {
        ERRORS.clear();
    }

    public static void report(String fileName, int lineNumber, String reason) {
        String file = (fileName == null || fileName.trim().isEmpty()) ? "unknown.csv" : fileName.trim();
        String msg = (lineNumber > 0)
                ? file + " (line " + lineNumber + "): " + reason
                : file + ": " + reason;
        ERRORS.add(msg);
        System.err.println("[CSV ERROR] " + msg);
    }

    public static void report(String fileName, int lineNumber, String reason, String rawLine) {
        String preview = "";
        if (rawLine != null && !rawLine.trim().isEmpty()) {
            String trimmed = rawLine.trim();
            if (trimmed.length() > 90) {
                trimmed = trimmed.substring(0, 87) + "...";
            }
            preview = "  |  Row: " + trimmed;
        }
        report(fileName, lineNumber, reason + preview);
    }

    public static boolean hasErrors() {
        return !ERRORS.isEmpty();
    }

    public static int getErrorCount() {
        return ERRORS.size();
    }

    public static List<String> getErrors() {
        return Collections.unmodifiableList(new ArrayList<>(ERRORS));
    }

    public static String getFormattedReport() {
        if (ERRORS.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ERRORS.size(); i++) {
            sb.append(i + 1).append(". ").append(ERRORS.get(i)).append('\n');
        }
        return sb.toString();
    }
}
