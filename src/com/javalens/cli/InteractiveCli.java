package com.javalens.cli;

import com.javalens.Config;
import com.javalens.JavaAnalyzer;
import com.javalens.engine.CompareEngine;
import com.javalens.engine.MergeEngine;
import com.javalens.engine.ReportGenerator;
import com.javalens.web.WebServer;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Interactive terminal workbench for JavaLens analysis, diffing, merging, reporting, and config.
 */
public class InteractiveCli {

    private static final Scanner scanner = new Scanner(System.in);
    private static Config currentConfig;

    public static void start() {
        currentConfig = Config.parse(new String[0]);
        printHomeBanner();

        while (true) {
            printMainMenu();
            String choice = readLineUpper();
            if (choice == null) return;

            switch (choice) {
                case "1":
                    runAnalyzeFlow();
                    break;
                case "2":
                    runCompareFlow();
                    break;
                case "3":
                    runMergeFlow();
                    break;
                case "4":
                    runReportFlow();
                    break;
                case "5":
                    runConfigFlow();
                    break;
                case "S":
                    runServerFlow();
                    break;
                case "6":
                case "Q":
                case "EXIT":
                    System.out.println();
                    CliTheme.ok("Exiting JavaLens. Happy hacking.");
                    return;
                default:
                    CliTheme.warn("Invalid selection '" + choice + "'. Choose [1-5], [S], or [6/Q].");
            }
        }
    }

    private static void printHomeBanner() {
        String markers = currentConfig.getStartMarker() + " .. " + currentConfig.getEndMarker();
        CliTheme.printBanner(currentConfig.getConfigFilePath(), currentConfig.getArchetypesPreset(), currentConfig.getThreads(), markers);
    }

    private static void printMainMenu() {
        System.out.println();
        System.out.println("  " + CliTheme.pill(CliTheme.BG_CYAN, "MENU") + " " + CliTheme.bold(CliTheme.CREAM, "WORKBENCH ACTIONS"));
        System.out.println("  " + CliTheme.c(CliTheme.TEAL, "──────────────────────────────────────────────────────────────"));
        printMenuItem("1", CliTheme.BG_CYAN,    CliTheme.CYAN,    "ANALYZE", "Parse Java AST, archetypes, Mastercraft & stub methods");
        printMenuItem("2", CliTheme.BG_VIOLET,  CliTheme.VIOLET,  "COMPARE", "Diff baseline (v1) vs generated (v2) member signatures");
        printMenuItem("3", CliTheme.BG_GOLD,    CliTheme.GOLD,    "MERGE",   "Marker-guided code merge governed by archetype policies");
        printMenuItem("4", CliTheme.BG_OK,      CliTheme.OK,      "REPORT",  "Full pipeline: analyze -> compare -> merge -> reports");
        printMenuItem("5", CliTheme.BG_COPPER,  CliTheme.COPPER,  "CONFIG",  "Inspect & edit paths, markers, archetypes & .conf file");
        printMenuItem("S", CliTheme.BG_TEAL,    CliTheme.TEAL,    "SERVER",  "Launch Web GUI workbench (http://localhost:" + currentConfig.getServerPort() + ")");
        printMenuItem("6", CliTheme.BG_ERR,     CliTheme.ERR,     "EXIT",    "Terminate CLI session (or press Q)");
        System.out.println("  " + CliTheme.c(CliTheme.TEAL, "──────────────────────────────────────────────────────────────"));
        System.out.print("  " + CliTheme.pill(CliTheme.BG_GOLD, "J>") + " " + CliTheme.bold(CliTheme.CREAM, "Select action ") + CliTheme.c(CliTheme.CYAN, "[1-6, S, Q]") + ": ");
    }

    private static void printMenuItem(String key, String bgAccent, String fgAccent, String name, String desc) {
        String keyBadge = CliTheme.pill(bgAccent, key);
        String title = CliTheme.padRight(CliTheme.bold(fgAccent, name), 9);
        System.out.println("  " + keyBadge + " " + title + CliTheme.c(CliTheme.CREAM, desc));
    }

    private static void runAnalyzeFlow() {
        CliTheme.printSection("CODEBASE AST ANALYSIS", "Extract attributes, methods, archetypes, Mastercraft blocks, and stubs", CliTheme.CYAN);

        String workspace = promptInput("Workspace source path", currentConfig.getSourceFolder());
        if (workspace.isEmpty()) {
            CliTheme.err("Workspace folder path is required.");
            return;
        }
        String defaultOut = workspace.equals(".") || workspace.equals("./")
                ? currentConfig.getOutputDir()
                : workspace + "/java_analysis_output";
        String outDir = promptInput("Output directory", defaultOut);
        int threads = parseThreadCount(promptInput("Parallel threads", String.valueOf(currentConfig.getThreads())));

        if (!confirmPrompt("Run AST analysis?", true)) return;

        System.out.println();
        CliTheme.info("Scanning compilation units with JDK Compiler Tree API...");
        try {
            Config config = Config.parse(new String[]{"-m", "analyze", "-s", workspace, "--output-dir", outDir, "-t", String.valueOf(threads)});
            long startTime = System.currentTimeMillis();
            JavaAnalyzer.runAnalyzeFromGui(config);
            long duration = System.currentTimeMillis() - startTime;

            String resolvedOut = config.getActiveRunFolder().isEmpty() ? outDir : config.getActiveRunFolder();
            CliTheme.ok("Codebase analysis completed in " + duration + "ms.");
            showAnalyzeSummary(resolvedOut);
        } catch (Exception e) {
            CliTheme.err("Analysis task failed: " + e.getMessage());
        }
    }

    private static void runCompareFlow() {
        if (!currentConfig.isCompareEnabled()) {
            CliTheme.err("Compare engine is disabled in config. Enable it in Config [5].");
            return;
        }

        CliTheme.printSection("SEMANTIC VERSION COMPARE", "Contrast attributes and method signatures between v1 and v2", CliTheme.VIOLET);
        String existingPath = promptInput("Baseline path (v1)", currentConfig.getExistingPath());
        String generatedPath = promptInput("Generated path (v2)", currentConfig.getGeneratedPath());
        if (existingPath.isEmpty() || generatedPath.isEmpty()) {
            CliTheme.err("Both baseline and generated paths are required.");
            return;
        }
        String outDir = promptInput("Output directory", currentConfig.getOutputDir());
        int threads = parseThreadCount(promptInput("Parallel threads", String.valueOf(currentConfig.getThreads())));

        if (!confirmPrompt("Run semantic comparison?", true)) return;

        System.out.println();
        CliTheme.info("Computing AST deltas...");
        try {
            Config config = Config.parse(new String[]{"-m", "compare", "-e", existingPath, "-g", generatedPath, "--output-dir", outDir, "-t", String.valueOf(threads)});
            CompareEngine.execute(config);
            String resolvedOut = config.getActiveRunFolder().isEmpty() ? outDir : config.getActiveRunFolder();
            CliTheme.ok("Semantic deltas computed.");
            showCompareSummary(resolvedOut);
        } catch (Exception e) {
            CliTheme.err("Comparison failed: " + e.getMessage());
        }
    }

    private static void runMergeFlow() {
        if (!currentConfig.isMergeEnabled()) {
            CliTheme.err("Merge engine is disabled in config. Enable it in Config [5].");
            return;
        }

        CliTheme.printSection("MARKER-GUIDED CODE MERGE", "Merge generated marker blocks while respecting archetype policies", CliTheme.GOLD);
        String existingFolder = promptInput("Baseline folder (v1)", currentConfig.getExistingPath());
        String generatedFolder = promptInput("Generated folder (v2)", currentConfig.getGeneratedPath());
        if (existingFolder.isEmpty() || generatedFolder.isEmpty()) {
            CliTheme.err("Both baseline and generated paths are required.");
            return;
        }
        String outDir = promptInput("Output directory", currentConfig.getOutputDir());
        if (outDir.isEmpty()) outDir = "java_analysis_output";
        String startMarker = promptInput("Start merge marker", currentConfig.getStartMarker());
        String endMarker = promptInput("End merge marker", currentConfig.getEndMarker());
        int threads = parseThreadCount(promptInput("Parallel threads", String.valueOf(currentConfig.getThreads())));

        if (!confirmPrompt("Execute merge into timestamped run folder under " + outDir + "?", true)) return;

        System.out.println();
        CliTheme.info("Scanning markers & applying merge policies...");
        try {
            Config config = Config.parse(new String[]{
                "-m", "merge", "-e", existingFolder, "-g", generatedFolder,
                "--output-dir", outDir, "--start-marker", startMarker, "--end-marker", endMarker,
                "-t", String.valueOf(threads)
            });
            MergeEngine.execute(config);
            CliTheme.ok("Merge completed. Active run: " + config.getActiveRunFolder());
        } catch (Exception e) {
            CliTheme.err("Merge operation failed: " + e.getMessage());
        }
    }

    private static void runReportFlow() {
        CliTheme.printSection("UNIFIED PIPELINE & REPORT", "Analyze, compare, merge, and emit unified CSV + summary", CliTheme.OK);
        String existingPath = promptInput("Baseline path (v1)", currentConfig.getExistingPath());
        String generatedPath = promptInput("Generated path (v2)", currentConfig.getGeneratedPath());
        if (existingPath.isEmpty() || generatedPath.isEmpty()) {
            CliTheme.err("Both baseline and generated paths are required.");
            return;
        }
        String outDir = promptInput("Output directory", currentConfig.getOutputDir());
        int threads = parseThreadCount(promptInput("Parallel threads", String.valueOf(currentConfig.getThreads())));

        if (!confirmPrompt("Run full pipeline and generate CSV reports?", true)) return;

        System.out.println();
        try {
            Config config = Config.parse(new String[]{"-m", "report", "-e", existingPath, "-g", generatedPath, "--output-dir", outDir, "-t", String.valueOf(threads)});
            Path reportCsv = ReportGenerator.generateFullReport(config);
            CliTheme.ok("Unified report ready: " + reportCsv.toAbsolutePath());
        } catch (Exception e) {
            CliTheme.err("Pipeline failed: " + e.getMessage());
        }
    }

    private static void runServerFlow() {
        CliTheme.printSection("WEB WORKBENCH SERVER", "Starting embedded HTTP server on port " + currentConfig.getServerPort(), CliTheme.TEAL);
        try {
            WebServer.start(currentConfig.getServerPort());
            CliTheme.info("Server stays running in background while you use this CLI session.");
        } catch (Exception e) {
            CliTheme.err("Failed to start Web GUI server: " + e.getMessage());
        }
    }

    private static void runConfigFlow() {
        while (true) {
            CliTheme.printSection("CONFIGURATION & .CONF SETTINGS", "Active file: " + currentConfig.getConfigFilePath());
            printCfgGroup("Paths & Runtime");
            printCfgRow("1",  "Execution Mode",        currentConfig.getMode().name().toLowerCase(Locale.ROOT));
            printCfgRow("2",  "Source Folder",         currentConfig.getSourceFolder());
            printCfgRow("3",  "Existing Path (v1)",    currentConfig.getExistingPath());
            printCfgRow("4",  "Generated Path (v2)",   currentConfig.getGeneratedPath());
            printCfgRow("5",  "Output Directory",      currentConfig.getOutputDir());
            printCfgRow("6",  "Parallel Threads",      String.valueOf(currentConfig.getThreads()));
            printCfgRow("7",  "Web Server Port",       String.valueOf(currentConfig.getServerPort()));
            printCfgGroup("Merge & Mastercraft Markers");
            printCfgRow("8",  "Merge Start Marker",    currentConfig.getStartMarker());
            printCfgRow("9",  "Merge End Marker",      currentConfig.getEndMarker());
            printCfgRow("10", "Compare Enabled",       String.valueOf(currentConfig.isCompareEnabled()));
            printCfgRow("11", "Merge Enabled",         String.valueOf(currentConfig.isMergeEnabled()));
            printCfgRow("12", "MC Start / End",        currentConfig.getMastercraftStartMarker() + "  ..  " + currentConfig.getMastercraftEndMarker());
            printCfgGroup("Archetypes & Classification");
            printCfgRow("13", "Archetype Preset",      currentConfig.getArchetypesPreset());
            printCfgRow("14", "POJO Standard Accessors", String.valueOf(currentConfig.isPojoIncludeStandardAccessors()));

            System.out.println("\n  " + CliTheme.c(CliTheme.TEAL, "──────────────────────────────────────────────────────────────"));
            System.out.println("  " + CliTheme.pill(CliTheme.BG_OK, "S") + " " + CliTheme.c(CliTheme.OK, "Save active") + "  "
                    + CliTheme.pill(CliTheme.BG_CYAN, "W") + " " + CliTheme.c(CliTheme.SKY, "Write custom") + "  "
                    + CliTheme.pill(CliTheme.BG_VIOLET, "L") + " " + CliTheme.c(CliTheme.VIOLET, "Load .conf") + "  "
                    + CliTheme.pill(CliTheme.BG_ERR, "B") + " " + CliTheme.c(CliTheme.MUTED, "Back"));
            System.out.print("  " + CliTheme.pill(CliTheme.BG_COPPER, "cfg>") + " Select option: ");

            String choice = readLineUpper();
            if (choice == null || choice.equals("B") || choice.isEmpty()) return;

            switch (choice) {
                case "1":
                    String m = promptInput("Mode (analyze|compare|merge|report|server|interactive)", currentConfig.getMode().name().toLowerCase(Locale.ROOT)).toUpperCase(Locale.ROOT);
                    try { currentConfig.setMode(Config.Mode.valueOf(m)); } catch (Exception e) { CliTheme.err("Invalid mode: " + m); }
                    break;
                case "2": currentConfig.setSourceFolder(promptInput("Source folder", currentConfig.getSourceFolder())); break;
                case "3": currentConfig.setExistingPath(promptInput("Existing path (v1)", currentConfig.getExistingPath())); break;
                case "4": currentConfig.setGeneratedPath(promptInput("Generated path (v2)", currentConfig.getGeneratedPath())); break;
                case "5": currentConfig.setOutputDir(promptInput("Output directory", currentConfig.getOutputDir())); break;
                case "6": currentConfig.setThreads(parseThreadCount(promptInput("Parallel threads", String.valueOf(currentConfig.getThreads())))); break;
                case "7":
                    try { currentConfig.setServerPort(Integer.parseInt(promptInput("Server port", String.valueOf(currentConfig.getServerPort())))); }
                    catch (NumberFormatException e) { CliTheme.err("Invalid port number."); }
                    break;
                case "8": currentConfig.setStartMarker(promptInput("Merge start marker", currentConfig.getStartMarker())); break;
                case "9": currentConfig.setEndMarker(promptInput("Merge end marker", currentConfig.getEndMarker())); break;
                case "10": currentConfig.setCompareEnabled(Boolean.parseBoolean(promptInput("Compare enabled (true/false)", String.valueOf(currentConfig.isCompareEnabled())))); break;
                case "11": currentConfig.setMergeEnabled(Boolean.parseBoolean(promptInput("Merge enabled (true/false)", String.valueOf(currentConfig.isMergeEnabled())))); break;
                case "12":
                    currentConfig.setMastercraftStartMarker(promptInput("Mastercraft start marker", currentConfig.getMastercraftStartMarker()));
                    currentConfig.setMastercraftEndMarker(promptInput("Mastercraft end marker", currentConfig.getMastercraftEndMarker()));
                    currentConfig.syncClassifier();
                    break;
                case "13":
                    currentConfig.setArchetypesPreset(promptInput("Archetype preset (bancs|spring|ddd)", currentConfig.getArchetypesPreset()));
                    currentConfig.syncClassifier();
                    break;
                case "14":
                    currentConfig.setPojoIncludeStandardAccessors(Boolean.parseBoolean(promptInput("POJO accessors (true/false)", String.valueOf(currentConfig.isPojoIncludeStandardAccessors()))));
                    currentConfig.syncClassifier();
                    break;
                case "S":
                    currentConfig.save();
                    CliTheme.ok("Saved configuration to " + currentConfig.getConfigFilePath());
                    break;
                case "W":
                    String customPath = promptInput("Target .conf file path", "");
                    if (!customPath.isEmpty()) {
                        currentConfig.saveProperties(customPath);
                        CliTheme.ok("Configuration written to " + customPath);
                    }
                    break;
                case "L":
                    String loadPath = promptInput("Load .conf file path", "");
                    if (!loadPath.isEmpty()) {
                        if (new File(loadPath).exists()) {
                            currentConfig.loadProperties(loadPath);
                            CliTheme.ok("Reloaded configuration from " + loadPath);
                        } else {
                            CliTheme.err("File does not exist: " + loadPath);
                        }
                    }
                    break;
                default:
                    CliTheme.warn("Invalid option '" + choice + "'.");
            }
        }
    }

    private static void printCfgGroup(String label) {
        System.out.println("\n  " + CliTheme.pill(CliTheme.BG_MAGENTA, label));
    }

    private static void printCfgRow(String num, String label, String val) {
        String badge = CliTheme.bold(CliTheme.CYAN, String.format("[%2s]", num));
        System.out.println("  " + badge + " " + CliTheme.padRight(CliTheme.c(CliTheme.CREAM, label), 24)
                + CliTheme.c(CliTheme.TEAL, " : ") + CliTheme.styleValue(val));
    }

    private static void showAnalyzeSummary(String outDir) {
        Path attrFile = Paths.get(outDir).resolve("java_attributes.csv");
        Path methFile = Paths.get(outDir).resolve("java_methods.csv");

        int attrCount = Math.max(0, countLines(attrFile) - 1);
        int methCount = Math.max(0, countLines(methFile) - 1);

        Map<String, String> summary = new LinkedHashMap<>();
        summary.put("Output Run", CliTheme.c(CliTheme.SKY, CliTheme.truncatePath(outDir, 56)));
        summary.put("Attributes", CliTheme.bold(CliTheme.CREAM, attrCount + " fields"));
        summary.put("Methods",    CliTheme.bold(CliTheme.CREAM, methCount + " methods"));
        CliTheme.printCard("Analysis Summary", summary);

        if (confirmPrompt("Preview top CSV rows inside terminal?", false)) {
            printCsvPreview("ATTRIBUTES (TOP 15)", attrFile, new int[]{0, 3, 4, 5}, new int[]{24, 22, 16, 18}, 15);
            printCsvPreview("METHODS & ARCHETYPES (TOP 15)", methFile, new int[]{0, 3, 11, 15, 16}, new int[]{22, 24, 14, 16, 14}, 15);
        }
    }

    private static void showCompareSummary(String outDir) {
        Path attrDiffFile = Paths.get(outDir).resolve("comparison_attributes.csv");
        Path methDiffFile = Paths.get(outDir).resolve("comparison_methods.csv");

        int attrChanges = Math.max(0, countLines(attrDiffFile) - 1);
        int methChanges = Math.max(0, countLines(methDiffFile) - 1);

        Map<String, String> summary = new LinkedHashMap<>();
        summary.put("Output Run",     CliTheme.c(CliTheme.SKY, CliTheme.truncatePath(outDir, 56)));
        summary.put("Fields Delta",   CliTheme.bold(CliTheme.AMBER, attrChanges + " records"));
        summary.put("Methods Delta",  CliTheme.bold(CliTheme.AMBER, methChanges + " records"));
        CliTheme.printCard("Comparison Summary", summary);

        if (confirmPrompt("Preview delta CSV rows inside terminal?", false)) {
            printCsvPreview("ATTRIBUTES DELTA (TOP 25)", attrDiffFile, new int[]{0, 1, 3, 4, 5}, new int[]{11, 20, 22, 15, 15}, 25);
            printCsvPreview("METHODS DELTA (TOP 25)", methDiffFile, new int[]{0, 1, 3, 4, 6}, new int[]{11, 20, 22, 15, 18}, 25);
        }
    }

    private static void printCsvPreview(String title, Path path, int[] colIndices, int[] maxWidths, int limit) {
        if (!Files.exists(path)) {
            CliTheme.err("File not found: " + path.getFileName());
            return;
        }
        try (BufferedReader br = Files.newBufferedReader(path)) {
            String headerLine = br.readLine();
            if (headerLine == null) return;
            List<String> allHeaders = parseCsvLine(headerLine);
            String[] headers = new String[colIndices.length];
            for (int i = 0; i < colIndices.length; i++) {
                int idx = colIndices[i];
                headers[i] = idx < allHeaders.size() ? allHeaders.get(idx) : "";
            }
            List<String[]> rows = new ArrayList<>();
            String line;
            while ((line = br.readLine()) != null) {
                List<String> parsed = parseCsvLine(line);
                String[] row = new String[colIndices.length];
                for (int i = 0; i < colIndices.length; i++) {
                    int idx = colIndices[i];
                    String val = idx < parsed.size() ? parsed.get(idx) : "";
                    if (idx == 0 && val.contains("/")) val = val.substring(val.lastIndexOf('/') + 1);
                    row[i] = val;
                }
                rows.add(row);
            }
            CliTheme.printTable(title, headers, rows, maxWidths, limit);
        } catch (IOException e) {
            CliTheme.err("Failed to read CSV: " + e.getMessage());
        }
    }

    private static String promptInput(String label, String defaultValue) {
        String def = (defaultValue == null || defaultValue.isEmpty()) ? "" : " " + CliTheme.c(CliTheme.MUTED, "[" + defaultValue + "]");
        System.out.print("  " + CliTheme.bold(CliTheme.COPPER, "> ") + CliTheme.c(CliTheme.CREAM, label) + def + ": ");
        if (!scanner.hasNextLine()) return defaultValue == null ? "" : defaultValue;
        String input = scanner.nextLine().trim();
        return input.isEmpty() ? (defaultValue == null ? "" : defaultValue) : input;
    }

    private static boolean confirmPrompt(String question, boolean defaultYes) {
        String hint = defaultYes ? "[Y/n]" : "[y/N]";
        System.out.print("  " + CliTheme.bold(CliTheme.AMBER, "? ") + CliTheme.c(CliTheme.CREAM, question) + " " + CliTheme.c(CliTheme.MUTED, hint) + ": ");
        if (!scanner.hasNextLine()) return defaultYes;
        String ans = scanner.nextLine().trim().toLowerCase(Locale.ROOT);
        if (ans.isEmpty()) return defaultYes;
        boolean yes = defaultYes ? !ans.equals("n") && !ans.equals("no") : ans.equals("y") || ans.equals("yes");
        if (!yes && defaultYes) CliTheme.info("Operation cancelled.");
        return yes;
    }

    private static String readLineUpper() {
        if (!scanner.hasNextLine()) return null;
        return scanner.nextLine().trim().toUpperCase(Locale.ROOT);
    }

    private static int parseThreadCount(String threadStr) {
        try {
            return Math.max(1, Integer.parseInt(threadStr));
        } catch (NumberFormatException e) {
            return Runtime.getRuntime().availableProcessors();
        }
    }

    private static int countLines(Path path) {
        if (!Files.exists(path)) return 0;
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            int lines = 0;
            while (reader.readLine() != null) lines++;
            return lines;
        } catch (IOException e) {
            return 0;
        }
    }

    private static List<String> parseCsvLine(String line) {
        List<String> result = new ArrayList<>();
        boolean inQuotes = false;
        StringBuilder curVal = new StringBuilder();
        for (char c : line.toCharArray()) {
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                result.add(curVal.toString().trim());
                curVal.setLength(0);
            } else {
                curVal.append(c);
            }
        }
        result.add(curVal.toString().trim());
        return result;
    }
}
