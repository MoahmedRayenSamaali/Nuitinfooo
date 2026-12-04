package com.nuitinfo.explorer.terminal;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Reusable 80-column CLI design system for Terminal Mode responses.
 * Handles ANSI styling, visible-width calculation, control-character sanitization,
 * bordered boxes, tables, and progress bars.
 */
public final class TerminalUi {

    public static final int MAX_WIDTH = 80;

    public static final String RESET = "\u001B[0m";
    public static final String BOLD = "\u001B[1m";
    public static final String DIM = "\u001B[2m";
    public static final String CYAN = "\u001B[36m";
    public static final String GREEN = "\u001B[32m";
    public static final String YELLOW = "\u001B[33m";
    public static final String RED = "\u001B[31m";
    public static final String WHITE = "\u001B[37m";

    private static final Pattern ANSI_PATTERN = Pattern.compile("\u001B\\[[;\\d]*m");
    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\p{Cntrl}&&[^\n\t]]");

    private TerminalUi() {
    }

    /**
     * Strips control characters and ANSI escape sequences from untrusted user input
     * to prevent terminal escape-sequence injection.
     */
    public static String sanitize(String input) {
        if (input == null) {
            return "";
        }
        String noAnsi = ANSI_PATTERN.matcher(input).replaceAll("");
        return CONTROL_CHARS.matcher(noAnsi).replaceAll("").replace("\n", " ").replace("\r", " ").trim();
    }

    public static int visibleLength(String text) {
        if (text == null) {
            return 0;
        }
        return ANSI_PATTERN.matcher(text).replaceAll("").length();
    }

    public static String padRight(String text, int width) {
        int len = visibleLength(text);
        if (len >= width) {
            return truncateVisible(text, width);
        }
        return text + " ".repeat(width - len);
    }

    public static String truncateVisible(String text, int maxWidth) {
        if (text == null) {
            return "";
        }
        if (visibleLength(text) <= maxWidth) {
            return text;
        }
        String plain = ANSI_PATTERN.matcher(text).replaceAll("");
        if (maxWidth <= 3) {
            return plain.substring(0, Math.min(plain.length(), maxWidth));
        }
        return plain.substring(0, maxWidth - 3) + "...";
    }

    public static String box(String title, List<String> lines) {
        int innerWidth = MAX_WIDTH - 4; // "| " + content + " |"
        String border = "+" + "-".repeat(MAX_WIDTH - 2) + "+";
        StringBuilder sb = new StringBuilder();
        sb.append(CYAN).append(border).append(RESET).append('\n');

        String cleanTitle = truncateVisible(title, innerWidth);
        int leftPad = Math.max(0, (innerWidth - visibleLength(cleanTitle)) / 2);
        int rightPad = Math.max(0, innerWidth - visibleLength(cleanTitle) - leftPad);
        sb.append(CYAN).append("| ").append(RESET)
                .append(" ".repeat(leftPad)).append(BOLD).append(CYAN).append(cleanTitle).append(RESET).append(" ".repeat(rightPad))
                .append(CYAN).append(" |").append(RESET).append('\n');
        sb.append(CYAN).append(border).append(RESET).append('\n');

        for (String line : lines) {
            String safeLine = line == null ? "" : line;
            String fitted = padRight(safeLine, innerWidth);
            sb.append(CYAN).append("| ").append(RESET)
                    .append(fitted)
                    .append(CYAN).append(" |").append(RESET).append('\n');
        }
        sb.append(CYAN).append(border).append(RESET);
        return sb.toString();
    }

    public static String kv(String key, String value) {
        String k = padRight(DIM + key + RESET, 24);
        return k + " " + value;
    }

    public static String progressBar(double current, double max, int barWidth) {
        double ratio = max <= 0 ? 0.0 : Math.max(0.0, Math.min(1.0, current / max));
        int filled = (int) Math.round(ratio * barWidth);
        int empty = Math.max(0, barWidth - filled);
        int pct = (int) Math.round(ratio * 100);
        String color = pct >= 60 ? GREEN : (pct >= 30 ? YELLOW : RED);
        return color + "[" + "#".repeat(filled) + "-".repeat(empty) + "] " + pct + "%" + RESET;
    }

    public static List<String> table(List<String> headers, List<List<String>> rows, int[] widths) {
        List<String> out = new ArrayList<>();
        StringBuilder headerLine = new StringBuilder();
        StringBuilder sepLine = new StringBuilder();
        for (int i = 0; i < headers.size(); i++) {
            if (i > 0) {
                headerLine.append(" ");
                sepLine.append(" ");
            }
            headerLine.append(BOLD).append(padRight(headers.get(i), widths[i])).append(RESET);
            sepLine.append("-".repeat(widths[i]));
        }
        out.add(headerLine.toString());
        out.add(DIM + sepLine + RESET);
        for (List<String> row : rows) {
            StringBuilder rowLine = new StringBuilder();
            for (int i = 0; i < headers.size(); i++) {
                if (i > 0) {
                    rowLine.append(" ");
                }
                String cell = i < row.size() ? row.get(i) : "";
                rowLine.append(padRight(cell, widths[i]));
            }
            out.add(rowLine.toString());
        }
        return out;
    }

    public static String statusBadge(String status) {
        if (status == null) {
            return DIM + "UNKNOWN" + RESET;
        }
        String upper = status.toUpperCase();
        if (upper.contains("ONLINE") || upper.contains("ACTIVE") || upper.contains("DONE") || upper.contains("RESOLVED") || upper.contains("OK")) {
            return GREEN + upper + RESET;
        }
        if (upper.contains("WARN") || upper.contains("PENDING") || upper.contains("ACK")) {
            return YELLOW + upper + RESET;
        }
        if (upper.contains("CRIT") || upper.contains("ERROR") || upper.contains("SOS") || upper.contains("OPEN")) {
            return RED + upper + RESET;
        }
        return CYAN + upper + RESET;
    }
}
