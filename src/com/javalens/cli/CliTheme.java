package com.javalens.cli;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Shared Foundry-themed terminal styling, progress bars, aligned key-value cards,
 * and auto-sized Unicode box tables for both interactive and batch CLI workflows.
 */
public final class CliTheme {

    private static final boolean COLOR_ENABLED =
            System.getenv("NO_COLOR") == null
            && !"dumb".equalsIgnoreCase(System.getenv("TERM"));

    private static final Pattern ANSI_PATTERN = Pattern.compile("\u001B\\[[0-9;]*m");

    public static final String RESET = "\u001B[0m";
    public static final String BOLD = "\u001B[1m";
    public static final String DIM = "\u001B[2m";

    // Foundry Obsidian & Burnished Copper 256-color palette
    public static final String COPPER = "\u001B[38;5;173m";
    public static final String AMBER = "\u001B[38;5;215m";
    public static final String CREAM = "\u001B[38;5;254m";
    public static final String MUTED = "\u001B[38;5;245m";
    public static final String RULE = "\u001B[38;5;240m";
    public static final String OK = "\u001B[38;5;78m";
    public static final String SKY = "\u001B[38;5;81m";
    public static final String WARN = "\u001B[38;5;214m";
    public static final String ERR = "\u001B[38;5;203m";

    private CliTheme() {}

    public static String c(String ansi, String text) {
        if (!COLOR_ENABLED || text == null || text.isEmpty()) return text == null ? "" : text;
        return ansi + text + RESET;
    }

    public static String bold(String ansi, String text) {
        return c(BOLD + ansi, text);
    }

    public static String stripAnsi(String s) {
        return s == null ? "" : ANSI_PATTERN.matcher(s).replaceAll("");
    }

    public static int visibleLen(String s) {
        return stripAnsi(s).length();
    }

    public static String padRight(String s, int targetWidth) {
        String str = s == null ? "" : s;
        int pad = Math.max(0, targetWidth - visibleLen(str));
        return str + " ".repeat(pad);
    }

    public static String padLeft(String s, int targetWidth) {
        String str = s == null ? "" : s;
        int pad = Math.max(0, targetWidth - visibleLen(str));
        return " ".repeat(pad) + str;
    }

    public static String truncate(String s, int maxLen) {
        if (s == null) return "";
        if (s.length() <= maxLen) return s;
        if (maxLen <= 3) return s.substring(0, Math.max(0, maxLen));
        return s.substring(0, maxLen - 3) + "...";
    }

    public static String truncatePath(String path, int maxLen) {
        if (path == null) return "";
        if (path.length() <= maxLen) return path;
        if (maxLen <= 4) return path.substring(Math.max(0, path.length() - maxLen));
        return "..." + path.substring(path.length() - maxLen + 3);
    }

    /** Prints the Foundry JavaLens hero wordmark and runtime context ribbon. */
    public static void printBanner(String configPath, String preset, int threads, String markers) {
        final int inner = 62;
        System.out.println();
        System.out.println("  " + bold(COPPER, "╭" + "─".repeat(inner) + "╮"));
        printBannerRow(inner, bold(AMBER, "[J>]") + "   " + bold(CREAM, "      _                  _                   "));
        printBannerRow(inner, "        " + bold(AMBER, "| | __ ___   ____ _| |    ___ _ __  ___ "));
        printBannerRow(inner, "     " + bold(COPPER, "_  | |/ _` \\ \\ / / _` | |   / _ \\ '_ \\/ __|"));
        printBannerRow(inner, "    " + bold(COPPER, "| |_| | (_| |\\ V / (_| | |__|  __/ | | \\__ \\"));
        printBannerRow(inner, "     " + bold(CREAM, "\\___/ \\__,_| \\_/ \\__,_|_____\\___|_| |_|___/"));
        printBannerRow(inner, c(MUTED, "AST Static Analysis · Semantic Diff · Marker Merge · 2.4"));
        System.out.println("  " + bold(COPPER, "╰" + "─".repeat(inner) + "╯"));
        String ribbon = "  " + c(MUTED, "Config: ") + c(SKY, truncatePath(configPath, 24))
                + c(RULE, " │ ") + c(MUTED, "Preset: ") + bold(AMBER, preset.toUpperCase())
                + c(RULE, " │ ") + c(MUTED, "Threads: ") + c(CREAM, String.valueOf(threads))
                + c(RULE, " │ ") + c(MUTED, "Markers: ") + c(MUTED, markers);
        System.out.println(ribbon);
    }

    private static void printBannerRow(int inner, String content) {
        System.out.println("  " + bold(COPPER, "│") + "  " + padRight(content, inner - 2) + bold(COPPER, "│"));
    }

    /** Prints a clean section header card with rounded Unicode borders. */
    public static void printSection(String title, String subtitle) {
        int inner = Math.max(58, Math.max(visibleLen(title), visibleLen(subtitle)) + 4);
        System.out.println();
        System.out.println("  " + c(COPPER, "╭" + "─".repeat(inner) + "╮"));
        System.out.println("  " + c(COPPER, "│") + "  " + padRight(bold(CREAM, title), inner - 2) + c(COPPER, "│"));
        if (subtitle != null && !subtitle.isEmpty()) {
            System.out.println("  " + c(COPPER, "│") + "  " + padRight(c(MUTED, subtitle), inner - 2) + c(COPPER, "│"));
        }
        System.out.println("  " + c(COPPER, "╰" + "─".repeat(inner) + "╯"));
    }

    /** Prints a clean aligned key-value summary card sized dynamically to fit content. */
    public static void printCard(String title, Map<String, String> fields) {
        int keyW = 0;
        int valW = 0;
        for (Map.Entry<String, String> e : fields.entrySet()) {
            keyW = Math.max(keyW, visibleLen(e.getKey()));
            valW = Math.max(valW, visibleLen(e.getValue()));
        }
        int inner = Math.max(58, Math.max(visibleLen(title) + 4, keyW + valW + 7));
        String headerBar = title == null || title.isEmpty()
                ? "─".repeat(inner)
                : "─ " + bold(AMBER, title) + c(RULE, " " + "─".repeat(Math.max(1, inner - visibleLen(title) - 3)));
        System.out.println();
        System.out.println("  " + c(RULE, "╭") + headerBar + c(RULE, "╮"));
        for (Map.Entry<String, String> e : fields.entrySet()) {
            String row = " " + padRight(c(MUTED, e.getKey()), keyW) + c(RULE, " : ") + e.getValue();
            System.out.println("  " + c(RULE, "│") + " " + padRight(row, inner - 2) + " " + c(RULE, "│"));
        }
        System.out.println("  " + c(RULE, "╰" + "─".repeat(inner) + "╯"));
    }

    public static void kv(String key, String value) {
        System.out.println("  " + padRight(c(MUTED, key), 22) + c(RULE, " : ") + value);
    }

    public static void step(int idx, int total, String message) {
        String pill = bold(AMBER, "[" + idx + "/" + total + "]");
        System.out.println("  " + pill + " " + c(CREAM, message));
    }

    public static void info(String message) {
        System.out.println("  " + bold(SKY, "•") + " " + c(MUTED, message));
    }

    public static void ok(String message) {
        System.out.println("  " + bold(OK, "✔") + " " + c(OK, message));
    }

    public static void warn(String message) {
        System.out.println("  " + bold(WARN, "⚠") + " " + c(WARN, message));
    }

    public static void err(String message) {
        System.out.println("  " + bold(ERR, "✘") + " " + c(ERR, message));
    }

    public static String statusBadge(String value) {
        if (value == null) return "";
        String v = value.trim();
        String u = v.toUpperCase(Locale.ROOT);
        if (u.equals("MERGED") || u.equals("ADDED") || u.equals("NEWLY_ADDED") || u.equals("YES") || u.equals("TRUE")) {
            return bold(OK, v);
        }
        if (u.equals("MODIFIED") || u.equals("MODIFIED_BY_MERGE") || u.equals("STUB") || u.equals("WARN")) {
            return bold(WARN, v);
        }
        if (u.equals("REMOVED") || u.equals("ERROR") || u.equals("FAILED") || u.equals("FALSE")) {
            return bold(ERR, v);
        }
        if (u.equals("COPIED") || u.equals("MASTERCRAFT") || u.equals("FETCH") || u.equals("MUTATE")) {
            return bold(SKY, v);
        }
        if (u.equals("ORIGINAL") || u.equals("UNCHANGED") || u.equals("NONE") || u.equals("—")) {
            return c(MUTED, v);
        }
        if (v.startsWith("+") && (v.endsWith("B") || v.endsWith("L"))) {
            return c(OK, v);
        }
        if (v.startsWith("-") && (v.endsWith("B") || v.endsWith("L"))) {
            return c(ERR, v);
        }
        return c(CREAM, v);
    }

    /** Updates an in-place ANSI progress bar shared across Analyze and Compare engines. */
    public static void printProgress(String label, int done, int total, long startMs) {
        if (total <= 0) return;
        double pct = done * 100.0 / total;
        long ms = Math.max(1L, System.currentTimeMillis() - startMs);
        double rate = done / (ms / 1000.0);
        double eta = rate > 0 ? (total - done) / rate : 0;

        int width = 28;
        int filled = (int) Math.round((double) done / total * width);
        String barColor = (done == total) ? OK : COPPER;
        StringBuilder bar = new StringBuilder();
        bar.append(barColor).append("━".repeat(Math.max(0, filled)))
           .append(RULE).append("─".repeat(Math.max(0, width - filled))).append(RESET);

        String status = done == total
                ? bold(OK, "COMPLETE")
                : String.format("%s | %s", c(MUTED, String.format("%.0f files/s", rate)), c(AMBER, String.format("ETA %.0fs", eta)));

        String line = String.format("\r  %s %s %s %s          ",
                c(MUTED, padRight(label, 16)),
                COLOR_ENABLED ? bar.toString() : "[" + "#".repeat(filled) + "-".repeat(width - filled) + "]",
                bold(CREAM, String.format("%5.1f%%", pct)),
                status);
        System.out.print(line);
        if (done == total) System.out.println();
    }

    /** Renders a formatted Unicode table with colorized headers and status highlights. */
    public static void printTable(String title, String[] headers, List<String[]> rows, int[] maxWidths, int limit) {
        int colCount = headers.length;
        int[] widths = new int[colCount];
        for (int i = 0; i < colCount; i++) {
            int maxW = (maxWidths != null && i < maxWidths.length && maxWidths[i] > 0) ? maxWidths[i] : 32;
            widths[i] = Math.min(maxW, Math.max(4, headers[i].length()));
        }
        int cap = (limit > 0) ? Math.min(limit, rows.size()) : rows.size();
        for (int r = 0; r < cap; r++) {
            String[] row = rows.get(r);
            for (int c = 0; c < colCount; c++) {
                String cell = (c < row.length && row[c] != null) ? row[c] : "";
                int maxW = (maxWidths != null && c < maxWidths.length && maxWidths[c] > 0) ? maxWidths[c] : 32;
                widths[c] = Math.min(maxW, Math.max(widths[c], cell.length()));
            }
        }

        if (title != null && !title.isEmpty()) {
            System.out.println("\n  " + bold(AMBER, title));
        }

        printTableBorder(widths, "╭", "┬", "╮");
        StringBuilder hdrLine = new StringBuilder("  ").append(c(RULE, "│"));
        for (int c = 0; c < colCount; c++) {
            hdrLine.append(" ").append(bold(COPPER, padRight(truncate(headers[c], widths[c]), widths[c]))).append(" ").append(c(RULE, "│"));
        }
        System.out.println(hdrLine);
        printTableBorder(widths, "├", "┼", "┤");

        if (rows.isEmpty()) {
            int totalInner = Arrays.stream(widths).sum() + (colCount * 3) - 1;
            System.out.println("  " + c(RULE, "│") + padRight(c(MUTED, "  (no rows)"), totalInner) + c(RULE, "│"));
        } else {
            for (int r = 0; r < cap; r++) {
                String[] row = rows.get(r);
                StringBuilder rowLine = new StringBuilder("  ").append(c(RULE, "│"));
                for (int c = 0; c < colCount; c++) {
                    String raw = (c < row.length && row[c] != null) ? row[c] : "";
                    String clipped = truncate(raw, widths[c]);
                    String styled = (c == 0) ? c(CREAM, clipped) : statusBadge(clipped);
                    rowLine.append(" ").append(padRight(styled, widths[c])).append(" ").append(c(RULE, "│"));
                }
                System.out.println(rowLine);
            }
        }
        printTableBorder(widths, "╰", "┴", "╯");
        if (limit > 0 && rows.size() > limit) {
            System.out.println("  " + c(MUTED, "… showing " + limit + " of " + rows.size() + " rows"));
        }
    }

    private static void printTableBorder(int[] widths, String left, String mid, String right) {
        StringBuilder sb = new StringBuilder("  ").append(c(RULE, left));
        for (int i = 0; i < widths.length; i++) {
            sb.append(c(RULE, "─".repeat(widths[i] + 2)));
            sb.append(c(RULE, i < widths.length - 1 ? mid : right));
        }
        System.out.println(sb);
    }
}
