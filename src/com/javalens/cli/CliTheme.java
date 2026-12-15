package com.javalens.cli;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Shared terminal theme, gradient banner, semantic syntax styling, progress bars,
 * aligned key-value cards, and colorful Unicode tables for interactive & batch CLI.
 */
public final class CliTheme {

    private static final boolean COLOR_ENABLED =
            System.getenv("NO_COLOR") == null
            && !"dumb".equalsIgnoreCase(System.getenv("TERM"));

    private static final Pattern ANSI_PATTERN = Pattern.compile("\u001B\\[[0-9;]*m");

    public static final String RESET     = "\u001B[0m";
    public static final String BOLD      = "\u001B[1m";
    public static final String DIM       = "\u001B[2m";
    public static final String UNDERLINE = "\u001B[4m";

    // Vibrant 256-color Foundry + Syntax Spectrum palette (Terminal.app / iTerm2 / VS Code safe)
    public static final String COPPER   = "\u001B[38;5;209m"; // warm burnished copper / coral-orange
    public static final String AMBER    = "\u001B[38;5;214m"; // warm amber
    public static final String GOLD     = "\u001B[38;5;221m"; // bright gold
    public static final String CREAM    = "\u001B[38;5;255m"; // crisp white ink
    public static final String MUTED    = "\u001B[38;5;246m"; // neutral warm gray
    public static final String RULE     = "\u001B[38;5;240m"; // structural border gray
    public static final String OK       = "\u001B[38;5;84m";  // vibrant emerald/mint green
    public static final String TEAL     = "\u001B[38;5;44m";  // bright teal
    public static final String SKY      = "\u001B[38;5;81m";  // electric sky cyan
    public static final String CYAN     = "\u001B[38;5;51m";  // neon cyan
    public static final String VIOLET   = "\u001B[38;5;141m"; // vivid lavender/violet
    public static final String MAGENTA  = "\u001B[38;5;213m"; // orchid magenta
    public static final String WARN     = "\u001B[38;5;220m"; // vivid yellow-amber
    public static final String ERR      = "\u001B[38;5;203m"; // coral crimson

    // Background pill styles (foreground dark ink #191716-ish index 16 + bold)
    public static final String BG_COPPER  = "\u001B[48;5;209;38;5;16;1m";
    public static final String BG_CYAN    = "\u001B[48;5;81;38;5;16;1m";
    public static final String BG_VIOLET  = "\u001B[48;5;141;38;5;16;1m";
    public static final String BG_GOLD    = "\u001B[48;5;221;38;5;16;1m";
    public static final String BG_OK      = "\u001B[48;5;84;38;5;16;1m";
    public static final String BG_TEAL    = "\u001B[48;5;44;38;5;16;1m";
    public static final String BG_ERR     = "\u001B[48;5;203;38;5;16;1m";
    public static final String BG_MAGENTA = "\u001B[48;5;213;38;5;16;1m";

    private CliTheme() {}

    public static String c(String ansi, String text) {
        if (!COLOR_ENABLED || text == null || text.isEmpty()) return text == null ? "" : text;
        return ansi + text + RESET;
    }

    public static String bold(String ansi, String text) {
        if (!COLOR_ENABLED || text == null || text.isEmpty()) return text == null ? "" : text;
        return BOLD + ansi + text + RESET;
    }

    public static String pill(String bgAnsi, String text) {
        if (text == null) return "";
        if (!COLOR_ENABLED) return "[" + text + "]";
        return bgAnsi + " " + text + " " + RESET;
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

    /** Prints the colorful multi-stop gradient JavaLens hero wordmark and metadata pills. */
    public static void printBanner(String configPath, String preset, int threads, String markers) {
        final int inner = 62;
        System.out.println();
        System.out.println("  " + bold(COPPER, "╭" + "─".repeat(inner) + "╮"));
        printBannerRow(inner, pill(BG_COPPER, "J>") + "  " + bold(GOLD, "      _                  _                   "));
        printBannerRow(inner, "        " + bold(AMBER,   "| | __ ___   ____ _| |    ___ _ __  ___ "));
        printBannerRow(inner, "     " + bold(TEAL,       "_  | |/ _` \\ \\ / / _` | |   / _ \\ '_ \\/ __|"));
        printBannerRow(inner, "    " + bold(SKY,         "| |_| | (_| |\\ V / (_| | |__|  __/ | | \\__ \\"));
        printBannerRow(inner, "     " + bold(VIOLET,     "\\___/ \\__,_| \\_/ \\__,_|_____\\___|_| |_|___/"));
        printBannerRow(inner, c(SKY, "AST Analysis") + c(RULE, " · ") + c(VIOLET, "Archetypes & Stubs")
                + c(RULE, " · ") + c(GOLD, "Marker Merge") + c(RULE, " · ") + pill(BG_TEAL, "v2.4"));
        System.out.println("  " + bold(VIOLET, "╰" + "─".repeat(inner) + "╯"));

        String ribbon = "  " + c(MUTED, "Cfg ") + c(SKY, truncatePath(configPath, 22))
                + c(RULE, " │ ") + pill(BG_VIOLET, preset.toUpperCase(Locale.ROOT))
                + c(RULE, " │ ") + bold(OK, threads + "T")
                + c(RULE, " │ ") + c(GOLD, markers);
        System.out.println(ribbon);
    }

    private static void printBannerRow(int inner, String content) {
        System.out.println("  " + bold(COPPER, "│") + "  " + padRight(content, inner - 2) + bold(VIOLET, "│"));
    }

    /** Prints a section header card using the default copper accent. */
    public static void printSection(String title, String subtitle) {
        printSection(title, subtitle, COPPER);
    }

    /** Prints a vibrant color-coded section header card matching the active pipeline workflow. */
    public static void printSection(String title, String subtitle, String accent) {
        int inner = Math.max(62, Math.max(visibleLen(title), visibleLen(subtitle)) + 6);
        System.out.println();
        System.out.println("  " + bold(accent, "╭" + "─".repeat(inner) + "╮"));
        System.out.println("  " + bold(accent, "│") + "  " + padRight(bold(accent, "◆ ") + bold(CREAM, title), inner - 2) + bold(accent, "│"));
        if (subtitle != null && !subtitle.isEmpty()) {
            System.out.println("  " + bold(accent, "│") + "  " + padRight(c(SKY, subtitle), inner - 2) + bold(accent, "│"));
        }
        System.out.println("  " + bold(accent, "╰" + "─".repeat(inner) + "╯"));
    }

    /** Prints an aligned rounded summary card with colorized title & semantic key-value pairs. */
    public static void printCard(String title, Map<String, String> fields) {
        int keyW = 0;
        int valW = 0;
        for (Map.Entry<String, String> e : fields.entrySet()) {
            keyW = Math.max(keyW, visibleLen(e.getKey()));
            valW = Math.max(valW, visibleLen(e.getValue()));
        }
        int inner = Math.max(58, Math.max(visibleLen(title) + 6, keyW + valW + 7));
        String headerBar = title == null || title.isEmpty()
                ? c(TEAL, "─".repeat(inner))
                : c(TEAL, "─ ") + bold(GOLD, title) + c(TEAL, " " + "─".repeat(Math.max(1, inner - visibleLen(title) - 3)));
        System.out.println();
        System.out.println("  " + c(TEAL, "╭") + headerBar + c(TEAL, "╮"));
        for (Map.Entry<String, String> e : fields.entrySet()) {
            String row = " " + padRight(c(SKY, e.getKey()), keyW) + c(RULE, " : ") + e.getValue();
            System.out.println("  " + c(TEAL, "│") + " " + padRight(row, inner - 2) + " " + c(TEAL, "│"));
        }
        System.out.println("  " + c(TEAL, "╰" + "─".repeat(inner) + "╯"));
    }

    public static void kv(String key, String value) {
        System.out.println("  " + padRight(c(SKY, key), 20) + c(RULE, " : ") + value);
    }

    public static void step(int idx, int total, String message) {
        String stepPill = pill(BG_VIOLET, idx + "/" + total);
        System.out.println("  " + stepPill + " " + bold(CREAM, message));
    }

    public static void info(String message) {
        System.out.println("  " + bold(SKY, "●") + " " + c(CREAM, message));
    }

    public static void ok(String message) {
        System.out.println("  " + pill(BG_OK, "OK") + " " + bold(OK, message));
    }

    public static void warn(String message) {
        System.out.println("  " + pill(BG_GOLD, "WARN") + " " + bold(WARN, message));
    }

    public static void err(String message) {
        System.out.println("  " + pill(BG_ERR, "ERR") + " " + bold(ERR, message));
    }

    /** Applies rich semantic color highlighting to statuses, archetypes, deltas, paths, and booleans. */
    public static String styleValue(String value) {
        if (value == null) return "";
        String v = value.trim();
        String u = v.toUpperCase(Locale.ROOT);

        if (u.equals("MERGED") || u.equals("ADDED") || u.equals("NEWLY_ADDED") || u.equals("TRUE") || u.equals("YES") || u.equals("LISTENING")) {
            return bold(OK, v);
        }
        if (u.equals("MODIFIED") || u.equals("MODIFIED_BY_MERGE") || u.equals("MUTATE") || u.equals("STUB") || u.equals("WARN")) {
            return bold(WARN, v);
        }
        if (u.equals("REMOVED") || u.equals("ERROR") || u.equals("FAILED") || u.equals("FALSE") || u.equals("NO")) {
            return bold(ERR, v);
        }
        if (u.equals("COPIED") || u.equals("FETCH") || u.equals("DG-SIMPLE") || u.equals("DG-PAGING")
                || u.equals("DG-CURSOR") || u.equals("DG-PAGE-CURS") || u.equals("DG-OP") || u.equals("DATA-GETTER")) {
            return bold(SKY, v);
        }
        if (u.equals("TASK-OWN") || u.equals("TASK-COMMON") || u.equals("BATCH") || u.equals("CRUD") || u.equals("PERSISTENT")) {
            return bold(VIOLET, v);
        }
        if (u.equals("MASTERCRAFT") || u.equals("MSG-OBJECT") || u.equals("PRE-BATCH") || u.equals("POST-BATCH")) {
            return bold(MAGENTA, v);
        }
        if (u.equals("BANCS") || u.equals("SPRING") || u.equals("DDD")) {
            return bold(GOLD, v);
        }
        if (u.equals("ORIGINAL") || u.equals("UNCHANGED") || u.equals("NONE") || u.equals("—") || u.equals("POJO")) {
            return c(MUTED, v);
        }
        if (v.startsWith("+") && (v.endsWith("B") || v.endsWith("L"))) {
            return bold(OK, v);
        }
        if (v.startsWith("-") && (v.endsWith("B") || v.endsWith("L"))) {
            return bold(ERR, v);
        }
        if (v.contains("// ") || v.contains("/*")) {
            return bold(GOLD, v);
        }
        if (v.startsWith("http://") || v.startsWith("https://") || v.endsWith(".java") || v.endsWith(".csv") || v.endsWith(".conf")) {
            return c(SKY, v);
        }
        if (v.matches("\\d+")) {
            return bold(CYAN, v);
        }
        return c(CREAM, v);
    }

    /** Multi-stage colored ANSI progress bar shared across Analyze and Compare engines. */
    public static void printProgress(String label, int done, int total, long startMs) {
        if (total <= 0) return;
        double pct = done * 100.0 / total;
        long ms = Math.max(1L, System.currentTimeMillis() - startMs);
        double rate = done / (ms / 1000.0);
        double eta = rate > 0 ? (total - done) / rate : 0;

        int width = 28;
        int filled = (int) Math.round((double) done / total * width);
        String fillColor = (done == total) ? OK : (pct >= 50 ? SKY : COPPER);
        String bar = fillColor + "━".repeat(Math.max(0, filled)) + GOLD + (filled > 0 && filled < width ? "╸" : "")
                + RULE + "─".repeat(Math.max(0, width - filled - (filled > 0 && filled < width ? 1 : 0))) + RESET;

        String status = done == total
                ? pill(BG_OK, "DONE")
                : String.format("%s %s %s", bold(CYAN, String.format("%.0f/s", rate)), c(RULE, "│"), bold(GOLD, String.format("ETA %.0fs", eta)));

        String line = String.format("\r  %s %s %s %s          ",
                bold(VIOLET, padRight(label, 14)),
                COLOR_ENABLED ? bar : "[" + "#".repeat(filled) + "-".repeat(width - filled) + "]",
                bold(CREAM, String.format("%5.1f%%", pct)),
                status);
        System.out.print(line);
        if (done == total) System.out.println();
    }

    /** Renders an auto-sized Unicode table with multi-color headers and semantic cell colors. */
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
            System.out.println("\n  " + pill(BG_CYAN, "TABLE") + " " + bold(GOLD, title));
        }

        printTableBorder(widths, "╭", "┬", "╮");
        StringBuilder hdrLine = new StringBuilder("  ").append(c(TEAL, "│"));
        String[] hdrColors = {SKY, MAGENTA, VIOLET, GOLD, TEAL, COPPER, CREAM};
        for (int c = 0; c < colCount; c++) {
            String colColor = hdrColors[c % hdrColors.length];
            hdrLine.append(" ").append(bold(colColor, padRight(truncate(headers[c], widths[c]), widths[c]))).append(" ").append(c(TEAL, "│"));
        }
        System.out.println(hdrLine);
        printTableBorder(widths, "├", "┼", "┤");

        if (rows.isEmpty()) {
            int totalInner = Arrays.stream(widths).sum() + (colCount * 3) - 1;
            System.out.println("  " + c(TEAL, "│") + padRight(c(MUTED, "  (no rows)"), totalInner) + c(TEAL, "│"));
        } else {
            for (int r = 0; r < cap; r++) {
                String[] row = rows.get(r);
                StringBuilder rowLine = new StringBuilder("  ").append(c(TEAL, "│"));
                for (int c = 0; c < colCount; c++) {
                    String raw = (c < row.length && row[c] != null) ? row[c] : "";
                    String clipped = truncate(raw, widths[c]);
                    String styled = (c == 0) ? bold(CREAM, clipped) : styleValue(clipped);
                    rowLine.append(" ").append(padRight(styled, widths[c])).append(" ").append(c(TEAL, "│"));
                }
                System.out.println(rowLine);
            }
        }
        printTableBorder(widths, "╰", "┴", "╯");
        if (limit > 0 && rows.size() > limit) {
            System.out.println("  " + c(MUTED, "… showing ") + bold(CYAN, String.valueOf(limit))
                    + c(MUTED, " of ") + bold(CREAM, String.valueOf(rows.size())) + c(MUTED, " rows"));
        }
    }

    private static void printTableBorder(int[] widths, String left, String mid, String right) {
        StringBuilder sb = new StringBuilder("  ").append(c(TEAL, left));
        for (int i = 0; i < widths.length; i++) {
            sb.append(c(TEAL, "─".repeat(widths[i] + 2)));
            sb.append(c(TEAL, i < widths.length - 1 ? mid : right));
        }
        System.out.println(sb);
    }
}
