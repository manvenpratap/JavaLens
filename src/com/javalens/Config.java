package com.javalens;

import com.javalens.cli.CliTheme;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Date;
import java.util.List;
import java.util.Properties;

public class Config {
    public static final String DEFAULT_CONF_FILE = "javalens.conf";
    public static final String LEGACY_PROPERTIES_FILE = "analyzer.properties";

    public enum Mode {
        ANALYZE, COMPARE, MERGE, INTERACTIVE, SERVER, REPORT
    }

    private Mode mode = Mode.ANALYZE;
    private String oldPath = "";
    private String newPath = "";
    private String startMarker = "// START_MERGE";
    private String endMarker = "// END_MERGE";
    private String outputDir = "java_analysis_output";
    private String activeRunFolder = "";
    private int threads = Runtime.getRuntime().availableProcessors();
    private boolean compareEnabled = true;
    private boolean mergeEnabled = true;
    private String sourceFolder = "";
    private int serverPort = 8080;
    private String configFilePath = DEFAULT_CONF_FILE;
    private String archetypesPreset = "bancs";
    private String archetypesRulesJson = "";
    private String mergerRulesJson = "";
    private boolean pojoIncludeStandardAccessors = true;
    private String pojoCustomPatterns = "get*, set*, is*, has*, with*";
    private String mastercraftStartMarker = "// START_MERGE";
    private String mastercraftEndMarker = "// END_MERGE";
    private String mastercraftMarkers = "Mastercraft,Auto-generated,@generated,CodeGen";
    private boolean detectLogOnlyStubs = true;

    /**
     * Resolves the configuration file location following priority:
     * 1. Explicitly supplied path
     * 2. JAVALENS_CONF environment variable
     * 3. Current working directory javalens.conf
     * 4. Current working directory analyzer.properties
     * 5. User home ~/.javalens.conf
     * 6. Default fallback: javalens.conf
     */
    public static String resolveConfigPath(String customPath) {
        if (customPath != null && !customPath.trim().isEmpty()) {
            return customPath.trim();
        }
        String envPath = System.getenv("JAVALENS_CONF");
        if (envPath != null && !envPath.trim().isEmpty()) {
            Path p = Paths.get(envPath.trim());
            if (Files.exists(p)) {
                return envPath.trim();
            }
        }
        if (Files.exists(Paths.get(DEFAULT_CONF_FILE))) {
            return DEFAULT_CONF_FILE;
        }
        if (Files.exists(Paths.get(LEGACY_PROPERTIES_FILE))) {
            return LEGACY_PROPERTIES_FILE;
        }
        String userHome = System.getProperty("user.home");
        if (userHome != null) {
            Path homeConf = Paths.get(userHome, ".javalens.conf");
            if (Files.exists(homeConf)) {
                return homeConf.toString();
            }
        }
        return DEFAULT_CONF_FILE;
    }

    public static Config parse(String[] args) {
        Config config = new Config();

        // 1. Scan for -c or --config first to load base configuration
        String explicitConfig = null;
        for (int j = 0; j < args.length; j++) {
            if (("-c".equals(args[j]) || "--config".equals(args[j])) && j + 1 < args.length) {
                explicitConfig = args[j + 1];
                break;
            }
        }
        String resolvedPath = resolveConfigPath(explicitConfig);
        config.loadProperties(resolvedPath);

        if (args.length == 0) {
            config.mode = Mode.INTERACTIVE;
            return config;
        }

        // 2. Parse CLI args overrides
        int i = 0;
        boolean hasFlags = false;
        String saveConfigTarget = null;
        boolean saveAndExit = false;

        while (i < args.length) {
            String arg = args[i];
            if (arg.startsWith("-")) {
                hasFlags = true;
                switch (arg) {
                    case "-m":
                    case "--mode":
                        if (i + 1 < args.length) {
                            String modeStr = args[++i].toUpperCase();
                            try {
                                config.mode = Mode.valueOf(modeStr);
                            } catch (IllegalArgumentException e) {
                                System.err.println("Invalid mode: " + modeStr + ". Expected analyze, compare, merge, interactive, server, or report.");
                                System.exit(1);
                            }
                        }
                        break;
                    case "-i":
                    case "--interactive":
                        config.mode = Mode.INTERACTIVE;
                        break;
                    case "-e":
                    case "--existing":
                    case "--existing-path":
                    case "--existing-folder":
                    case "-o":
                    case "--old":
                        if (i + 1 < args.length) config.oldPath = args[++i];
                        break;
                    case "-g":
                    case "--generated":
                    case "--generated-path":
                    case "--generated-folder":
                    case "-n":
                    case "--new":
                        if (i + 1 < args.length) config.newPath = args[++i];
                        break;
                    case "-s":
                    case "--source":
                        if (i + 1 < args.length) config.sourceFolder = args[++i];
                        break;
                    case "--start-marker":
                        if (i + 1 < args.length) config.startMarker = args[++i];
                        break;
                    case "--end-marker":
                        if (i + 1 < args.length) config.endMarker = args[++i];
                        break;
                    case "-d":
                    case "--output-dir":
                        if (i + 1 < args.length) config.outputDir = args[++i];
                        break;
                    case "-t":
                    case "--threads":
                        if (i + 1 < args.length) {
                            try {
                                config.threads = Integer.parseInt(args[++i]);
                            } catch (NumberFormatException e) {
                                System.err.println("Invalid thread count: " + args[i]);
                                System.exit(1);
                            }
                        }
                        break;
                    case "-p":
                    case "--port":
                        if (i + 1 < args.length) {
                            try {
                                config.serverPort = Integer.parseInt(args[++i]);
                            } catch (NumberFormatException e) {
                                System.err.println("Invalid port: " + args[i]);
                                System.exit(1);
                            }
                        }
                        break;
                    case "-c":
                    case "--config":
                        // already scanned above, skip next arg
                        if (i + 1 < args.length) i++;
                        break;
                    case "--mc-start-marker":
                    case "--mastercraft-start-marker":
                        if (i + 1 < args.length) config.mastercraftStartMarker = args[++i];
                        break;
                    case "--mc-end-marker":
                    case "--mastercraft-end-marker":
                        if (i + 1 < args.length) config.mastercraftEndMarker = args[++i];
                        break;
                    case "--archetype-preset":
                    case "--archetypes-preset":
                        if (i + 1 < args.length) {
                            config.archetypesPreset = args[++i];
                            config.archetypesRulesJson = "";
                            config.mergerRulesJson = "";
                        }
                        break;
                    case "--archetype-rules":
                    case "--archetypes-rules":
                        if (i + 1 < args.length) {
                            config.archetypesRulesJson = resolveRulesValue(args[++i]);
                        }
                        break;
                    case "--merger-rules":
                        if (i + 1 < args.length) {
                            config.mergerRulesJson = resolveRulesValue(args[++i]);
                        }
                        break;
                    case "--pojo-accessors":
                        if (i + 1 < args.length) config.pojoIncludeStandardAccessors = Boolean.parseBoolean(args[++i]);
                        break;
                    case "--pojo-patterns":
                        if (i + 1 < args.length) config.pojoCustomPatterns = args[++i];
                        break;
                    case "--save-config":
                        if (i + 1 < args.length && !args[i + 1].startsWith("-")) {
                            saveConfigTarget = args[++i];
                        } else {
                            saveConfigTarget = config.configFilePath;
                        }
                        saveAndExit = true;
                        break;
                    case "-h":
                    case "--help":
                        printHelp();
                        System.exit(0);
                    default:
                        System.err.println("Unknown option: " + arg);
                        printHelp();
                        System.exit(1);
                }
            } else {
                // If positional args are used, check if we had flags already
                if (hasFlags) {
                    System.err.println("Error: Mix of flags and legacy positional arguments is not supported.");
                    printHelp();
                    System.exit(1);
                }
                // Legacy support logic:
                // java JavaAnalyzer <source-folder> [output-dir] [threads]
                config.mode = Mode.ANALYZE;
                config.sourceFolder = args[0];
                if (args.length >= 2) {
                    config.outputDir = args[1];
                }
                if (args.length >= 3) {
                    try {
                        config.threads = Integer.parseInt(args[2]);
                    } catch (NumberFormatException e) {
                        System.err.println("Invalid thread count: " + args[2]);
                        System.exit(1);
                    }
                }
                break; // Handled legacy syntax, finish loop
            }
            i++;
        }

        if (saveAndExit) {
            config.syncClassifier();
            config.saveProperties(saveConfigTarget);
            System.out.println("JavaLens configuration written to: " + saveConfigTarget);
            System.exit(0);
        }

        // Validate toggles
        if (config.mode == Mode.COMPARE && !config.compareEnabled) {
            System.err.println("Error: Compare enhancement is currently disabled in configuration/properties.");
            System.exit(1);
        }
        if (config.mode == Mode.MERGE && !config.mergeEnabled) {
            System.err.println("Error: Merge enhancement is currently disabled in configuration/properties.");
            System.exit(1);
        }

        // Validate required paths for non-legacy
        if (hasFlags) {
            if (config.mode == Mode.ANALYZE && config.sourceFolder.isEmpty()) {
                System.err.println("Error: Source folder (-s / --source) is required in analyze mode.");
                System.exit(1);
            }
            if ((config.mode == Mode.COMPARE || config.mode == Mode.MERGE || config.mode == Mode.REPORT) && 
                (config.oldPath.isEmpty() || config.newPath.isEmpty())) {
                System.err.println("Error: Both --old (-o) and --new (-n) paths are required in " + config.mode.name().toLowerCase() + " mode.");
                System.exit(1);
            }
        } else if (config.mode != Mode.INTERACTIVE && config.sourceFolder.isEmpty()) {
            System.err.println("Error: Missing source folder.");
            printHelp();
            System.exit(1);
        }

        // Initialize active archetype classifier singleton with loaded config
        config.syncClassifier();

        return config;
    }

    public void load() {
        loadProperties(resolveConfigPath(this.configFilePath));
    }

    public void save() {
        saveProperties(this.configFilePath);
    }

    public void loadProperties(String path) {
        if (path == null || path.trim().isEmpty()) {
            path = resolveConfigPath(null);
        }
        this.configFilePath = path;
        Properties props = new Properties();
        boolean loaded = false;

        Path filePath = Paths.get(path);
        if (Files.exists(filePath)) {
            try (FileInputStream fis = new FileInputStream(filePath.toFile())) {
                props.load(fis);
                loaded = true;
            } catch (IOException e) {
                System.err.println("Warning: Failed to load config from " + path + ": " + e.getMessage());
            }
        } else {
            // Check classpath fallbacks
            String[] resourcePaths = {
                path.startsWith("/") ? path : "/" + path,
                "/" + DEFAULT_CONF_FILE,
                "/" + LEGACY_PROPERTIES_FILE
            };
            for (String res : resourcePaths) {
                try (InputStream is = Config.class.getResourceAsStream(res)) {
                    if (is != null) {
                        props.load(is);
                        loaded = true;
                        break;
                    }
                } catch (IOException ignored) {}
            }
        }

        if (loaded) {
            // Mode
            String modeVal = props.getProperty("mode");
            if (modeVal != null && !modeVal.trim().isEmpty()) {
                try {
                    this.mode = Mode.valueOf(modeVal.trim().toUpperCase());
                } catch (IllegalArgumentException ignored) {}
            }

            // Source & Paths
            this.sourceFolder = getProp(props, sourceFolder, "source.folder", "sourceFolder");
            this.oldPath = getProp(props, oldPath, "existing.path", "existing.folder", "existingPath", "old.path", "oldPath");
            this.newPath = getProp(props, newPath, "generated.path", "generated.folder", "generatedPath", "new.path", "newPath");
            this.outputDir = getProp(props, outputDir, "output.dir", "compare.output_dir", "outputDir");
            if (this.outputDir != null && !this.outputDir.trim().isEmpty()) {
                Path p = Paths.get(this.outputDir.trim());
                while (p.getFileName() != null && p.getFileName().toString().startsWith("run_")) {
                    Path parent = p.getParent();
                    p = (parent != null) ? parent : Paths.get("java_analysis_output");
                }
                this.outputDir = p.toString().replace('\\', '/');
            }
            this.activeRunFolder = getProp(props, activeRunFolder, "active.run_folder", "activeRunFolder");

            // Merge markers
            this.startMarker = getProp(props, startMarker, "merge.start_marker", "startMarker");
            this.endMarker = getProp(props, endMarker, "merge.end_marker", "endMarker");

            // Toggles
            if (props.containsKey("enhancement.compare.enabled") || props.containsKey("compareEnabled")) {
                String val = props.getProperty("enhancement.compare.enabled", props.getProperty("compareEnabled", "true"));
                this.compareEnabled = Boolean.parseBoolean(val.trim());
            }
            if (props.containsKey("enhancement.merge.enabled") || props.containsKey("mergeEnabled")) {
                String val = props.getProperty("enhancement.merge.enabled", props.getProperty("mergeEnabled", "true"));
                this.mergeEnabled = Boolean.parseBoolean(val.trim());
            }

            // Numeric settings
            if (props.containsKey("threads")) {
                try {
                    this.threads = Integer.parseInt(props.getProperty("threads").trim());
                } catch (NumberFormatException ignored) {}
            }
            if (props.containsKey("server.port") || props.containsKey("port") || props.containsKey("serverPort")) {
                try {
                    String pVal = props.getProperty("server.port", props.getProperty("port", props.getProperty("serverPort", "8080")));
                    this.serverPort = Integer.parseInt(pVal.trim());
                } catch (NumberFormatException ignored) {}
            }
            // Archetypes, POJO & Merger Rules
            this.archetypesPreset = getProp(props, archetypesPreset, "archetypes.preset", "archetype.preset", "archetypesPreset");
            String loadedRules = getProp(props, archetypesRulesJson, "archetypes.rulesJson", "archetype.rulesJson", "archetypesRulesJson", "archetypes.rulesFile");
            this.archetypesRulesJson = resolveRulesValue(loadedRules);
            String loadedMerger = getProp(props, mergerRulesJson, "merger.rulesJson", "mergerRulesJson", "merger.rulesFile");
            this.mergerRulesJson = resolveRulesValue(loadedMerger);
            if (props.containsKey("pojo.includeStandardAccessors") || props.containsKey("pojoIncludeStandardAccessors")) {
                String pVal = props.getProperty("pojo.includeStandardAccessors", props.getProperty("pojoIncludeStandardAccessors", "true"));
                this.pojoIncludeStandardAccessors = Boolean.parseBoolean(pVal.trim());
            }
            this.pojoCustomPatterns = getProp(props, pojoCustomPatterns, "pojo.customPatterns", "pojoCustomPatterns");
            this.mastercraftStartMarker = getProp(props, mastercraftStartMarker, "mastercraft.start_marker", "mastercraftStartMarker");
            this.mastercraftEndMarker = getProp(props, mastercraftEndMarker, "mastercraft.end_marker", "mastercraftEndMarker");
            this.mastercraftMarkers = getProp(props, mastercraftMarkers, "analysis.mastercraftMarkers", "mastercraft.markers");
            if (props.containsKey("analysis.detectLogOnlyStubs")) {
                this.detectLogOnlyStubs = Boolean.parseBoolean(props.getProperty("analysis.detectLogOnlyStubs", "true").trim());
            }
            syncClassifier();
        }
    }

    public void syncClassifier() {
        com.javalens.archetype.ArchetypeClassifier.resetInstance(
            archetypesPreset,
            resolveRulesValue(archetypesRulesJson),
            resolveRulesValue(mergerRulesJson),
            pojoIncludeStandardAccessors,
            pojoCustomPatterns,
            mastercraftStartMarker,
            mastercraftEndMarker,
            mastercraftMarkers,
            detectLogOnlyStubs
        );
    }

    private static String resolveRulesValue(String val) {
        if (val == null) return "";
        String trimmed = val.trim();
        if (trimmed.isEmpty() || trimmed.startsWith("[")) return trimmed;
        Path p = Paths.get(trimmed);
        if (Files.exists(p) && Files.isRegularFile(p)) {
            try {
                return Files.readString(p).trim();
            } catch (IOException ignored) {}
        }
        return trimmed;
    }

    private static String getProp(Properties props, String defaultVal, String... keys) {
        for (String key : keys) {
            if (props.containsKey(key)) {
                String val = props.getProperty(key);
                if (val != null) return val.trim();
            }
        }
        return defaultVal;
    }

    public void saveProperties(String path) {
        if (path == null || path.trim().isEmpty()) {
            path = (configFilePath != null && !configFilePath.trim().isEmpty()) ? configFilePath.trim() : DEFAULT_CONF_FILE;
        }
        this.configFilePath = path;
        File file = new File(path);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        StringBuilder sb = new StringBuilder();
        sb.append("# ===================================================================\n");
        sb.append("# JavaLens Configuration File (").append(file.getName()).append(")\n");
        sb.append("# Precision AST Static Analysis, Code Comparator & Merge Telemetry\n");
        sb.append("# Saved: ").append(new Date()).append("\n");
        sb.append("# ===================================================================\n\n");

        sb.append("# Execution Mode: analyze, compare, merge, report, server, interactive\n");
        sb.append("mode=").append(mode.name().toLowerCase()).append("\n\n");

        sb.append("# Default Analysis Source Path (file or directory)\n");
        sb.append("source.folder=").append(sourceFolder).append("\n\n");

        sb.append("# Baseline Existing Java Files Path (used in compare, merge, and report modes)\n");
        sb.append("existing.path=").append(oldPath).append("\n");
        sb.append("old.path=").append(oldPath).append("\n\n");

        sb.append("# Newly Generated Java Files Path (containing extra attributes and functions)\n");
        sb.append("generated.path=").append(newPath).append("\n");
        sb.append("new.path=").append(newPath).append("\n\n");

        sb.append("# Base Output Directory for Generated Reports, CSVs, and Telemetry Data\n");
        sb.append("output.dir=").append(outputDir).append("\n\n");

        sb.append("# Active Run Output Folder Context (generated dynamically for each run)\n");
        sb.append("active.run_folder=").append(activeRunFolder).append("\n\n");

        sb.append("# Parallel Worker Thread Pool Size\n");
        sb.append("threads=").append(threads).append("\n\n");

        sb.append("# Marker-Guided Merge Boundaries\n");
        sb.append("merge.start_marker=").append(startMarker).append("\n");
        sb.append("merge.end_marker=").append(endMarker).append("\n\n");

        sb.append("# Feature Engine Toggles\n");
        sb.append("enhancement.compare.enabled=").append(compareEnabled).append("\n");
        sb.append("enhancement.merge.enabled=").append(mergeEnabled).append("\n\n");

        sb.append("# Web GUI Server Port\n");
        sb.append("server.port=").append(serverPort).append("\n\n");

        sb.append("# POJO Classification Rules\n");
        sb.append("pojo.includeStandardAccessors=").append(pojoIncludeStandardAccessors).append("\n");
        sb.append("pojo.customPatterns=").append(pojoCustomPatterns != null ? pojoCustomPatterns : "get*, set*, is*, has*, with*").append("\n\n");

        sb.append("# Mastercraft & STUB Analysis Rules\n");
        sb.append("mastercraft.start_marker=").append(mastercraftStartMarker != null ? mastercraftStartMarker : "// START_MERGE").append("\n");
        sb.append("mastercraft.end_marker=").append(mastercraftEndMarker != null ? mastercraftEndMarker : "// END_MERGE").append("\n");
        sb.append("analysis.mastercraftMarkers=").append(mastercraftMarkers != null ? mastercraftMarkers : "Mastercraft,Auto-generated,@generated,CodeGen").append("\n");
        sb.append("analysis.detectLogOnlyStubs=").append(detectLogOnlyStubs).append("\n\n");

        sb.append("# Class & Method Archetype Configuration\n");
        sb.append("archetypes.preset=").append(archetypesPreset != null ? archetypesPreset : "bancs").append("\n");
        String rulesToSave = archetypesRulesJson;
        if (rulesToSave == null || rulesToSave.trim().isEmpty()) {
            List<com.javalens.archetype.ArchetypeRule> curRules = com.javalens.archetype.ArchetypePreset.getRulesForPreset(archetypesPreset);
            StringBuilder rb = new StringBuilder("[");
            for (int k = 0; k < curRules.size(); k++) {
                if (k > 0) rb.append(",");
                rb.append(curRules.get(k).toJson());
            }
            rb.append("]");
            rulesToSave = rb.toString();
        }
        sb.append("archetypes.rulesJson=").append(escapePropertyValue(rulesToSave)).append("\n\n");

        sb.append("# Archetype Merger Policy Rules\n");
        String mergerToSave = mergerRulesJson;
        if (mergerToSave == null || mergerToSave.trim().isEmpty()) {
            List<com.javalens.archetype.MergerRule> curMRules = com.javalens.archetype.ArchetypePreset.getMergerRulesForPreset(archetypesPreset);
            StringBuilder mb = new StringBuilder("[");
            for (int k = 0; k < curMRules.size(); k++) {
                if (k > 0) mb.append(",");
                mb.append(curMRules.get(k).toJson());
            }
            mb.append("]");
            mergerToSave = mb.toString();
        }
        sb.append("merger.rulesJson=").append(escapePropertyValue(mergerToSave)).append("\n");

        try {
            Files.writeString(file.toPath(), sb.toString());
        } catch (IOException e) {
            System.err.println("Warning: Failed to save config to " + path + ": " + e.getMessage());
        }

        // Also update legacy analyzer.properties when saving default javalens.conf to maintain backward compatibility
        if (path.equals(DEFAULT_CONF_FILE) && Files.exists(Paths.get(LEGACY_PROPERTIES_FILE))) {
            try {
                Files.writeString(Paths.get(LEGACY_PROPERTIES_FILE), sb.toString());
            } catch (IOException ignored) {}
        }
    }

    private static String escapePropertyValue(String v) {
        if (v == null) return "";
        return v.replace("\\", "\\\\").replace("\r", "\\r").replace("\n", "\\n");
    }

    public static void updateActiveRunFolder(String path) {
        String activeConf = resolveConfigPath(null);
        Config config = new Config();
        config.loadProperties(activeConf);
        if (path != null && !path.trim().isEmpty()) {
            try {
                Path curr = Paths.get("").toAbsolutePath().normalize();
                Path target = Paths.get(path.trim()).toAbsolutePath().normalize();
                if (target.startsWith(curr)) {
                    path = curr.relativize(target).toString();
                }
            } catch (Exception ignored) {}
        }
        config.setActiveRunFolder(path);
        config.saveProperties(activeConf);
    }

    /**
     * Resolves the base output directory from configuration (read from the active .conf file)
     * and dynamically creates a new date-timed run folder (run_yyyyMMdd_HHmmss) for this execution run.
     * Automatically registers the created folder as the active run folder.
     *
     * @return Absolute Path to the newly created date-timed run folder.
     * @throws IOException If creating the folder fails.
     */
    public Path createRunFolder() throws IOException {
        return createRunFolder(null);
    }

    /**
     * Resolves the base output directory from configuration and dynamically creates a new
     * date-timed run folder (run_yyyyMMdd_HHmmss), optionally appending a subfolder.
     *
     * @param subfolder Optional subfolder name (e.g., "merged"), or null if none.
     * @return Absolute Path to the created run folder (or subfolder).
     * @throws IOException If creating the folder fails.
     */
    public Path createRunFolder(String subfolder) throws IOException {
        String baseStr = (this.outputDir != null && !this.outputDir.trim().isEmpty())
                ? this.outputDir.trim()
                : "java_analysis_output";
        Path baseDir = Paths.get(baseStr).toAbsolutePath().normalize();

        // Defensive: strip any accidental trailing run_ segments from base directory
        while (baseDir.getFileName() != null && baseDir.getFileName().toString().startsWith("run_")) {
            Path parent = baseDir.getParent();
            if (parent != null) {
                baseDir = parent;
            } else {
                break;
            }
        }

        String timestamp = java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
                .format(java.time.LocalDateTime.now());
        String runFolderName = "run_" + timestamp;
        Path runFolderPath = baseDir.resolve(runFolderName);

        // Prevent collision on rapid back-to-back runs
        if (Files.exists(runFolderPath)) {
            int counter = 1;
            while (Files.exists(baseDir.resolve(runFolderName + "_" + counter))) {
                counter++;
            }
            runFolderPath = baseDir.resolve(runFolderName + "_" + counter);
        }

        Files.createDirectories(runFolderPath);

        // Update active run folder tracking
        this.activeRunFolder = runFolderPath.toString();
        updateActiveRunFolder(runFolderPath.toString());

        if (subfolder != null && !subfolder.trim().isEmpty()) {
            Path target = runFolderPath.resolve(subfolder.trim());
            Files.createDirectories(target);
            return target;
        }

        return runFolderPath;
    }

    private static void printHelp() {
        CliTheme.printBanner(DEFAULT_CONF_FILE, "bancs", Runtime.getRuntime().availableProcessors(), "// START_MERGE .. // END_MERGE");
        System.out.println("\n  " + CliTheme.pill(CliTheme.BG_TEAL, "USAGE"));
        System.out.println("    " + CliTheme.bold(CliTheme.SKY, "java -jar javalens.jar") + " " + CliTheme.bold(CliTheme.GOLD, "[options]"));
        System.out.println("    " + CliTheme.bold(CliTheme.OK, "./run.sh") + " " + CliTheme.bold(CliTheme.VIOLET, "-m <mode>") + " " + CliTheme.c(CliTheme.GOLD, "[options]") + CliTheme.c(CliTheme.MUTED, "    (or: java -jar javalens.jar <src> [out] [threads])"));

        printHelpSection(CliTheme.BG_CYAN, "EXECUTION MODES");
        printHelpFlag("-m, --mode",        "<mode>",  "analyze | compare | merge | interactive | server | report (default: analyze)");
        printHelpFlag("-i, --interactive", "",        "Launch interactive Foundry terminal workbench");
        printHelpFlag("-p, --port",        "<num>",   "Web GUI workbench server port (default: 8080)");

        printHelpSection(CliTheme.BG_VIOLET, "PATHS & PARALLELISM");
        printHelpFlag("-s, --source",      "<path>",  "Source folder to scan (analyze mode)");
        printHelpFlag("-e, --existing",    "<path>",  "Baseline Java folder/file (also -o, --old)");
        printHelpFlag("-g, --generated",   "<path>",  "Generated Java folder/file (also -n, --new)");
        printHelpFlag("-d, --output-dir",  "<path>",  "Output directory for run artifacts (default: java_analysis_output)");
        printHelpFlag("-t, --threads",     "<num>",   "Parallel parser worker threads (default: available cores)");

        printHelpSection(CliTheme.BG_GOLD, "MERGE & ARCHETYPE RULES");
        printHelpFlag("--start-marker",    "<str>",   "Start marker for merge blocks (default: // START_MERGE)");
        printHelpFlag("--end-marker",      "<str>",   "End marker for merge blocks (default: // END_MERGE)");
        printHelpFlag("--archetype-preset","<id>",    "Archetype preset: bancs | spring | ddd (default: bancs)");
        printHelpFlag("--archetype-rules", "<arg>",   "Custom archetype rules JSON or file path");
        printHelpFlag("--merger-rules",    "<arg>",   "Custom merger policy rules JSON or file path");
        printHelpFlag("--pojo-accessors",  "<bool>",  "Classify get*/set*/is*/has* as POJO accessors");
        printHelpFlag("--pojo-patterns",   "<csv>",   "Comma-separated custom POJO accessor wildcard patterns");

        printHelpSection(CliTheme.BG_OK, "CONFIGURATION & HELP");
        printHelpFlag("-c, --config",      "<path>",  "Config .conf/.properties path (default: javalens.conf)");
        printHelpFlag("--save-config",     "[path]",  "Persist active runtime settings to .conf and exit");
        printHelpFlag("-h, --help",        "",        "Display this help reference (respects NO_COLOR=1)");
        System.out.println();
    }

    private static void printHelpSection(String bg, String title) {
        System.out.println("\n  " + CliTheme.pill(bg, title));
    }

    private static void printHelpFlag(String flag, String arg, String desc) {
        String left = CliTheme.bold(CliTheme.SKY, flag) + (arg.isEmpty() ? "" : " " + CliTheme.c(CliTheme.GOLD, arg));
        System.out.println("    " + CliTheme.padRight(left, 28) + CliTheme.c(CliTheme.CREAM, desc));
    }

    // Getters
    public Mode getMode() { return mode; }
    public String getOldPath() { return oldPath; }
    public String getNewPath() { return newPath; }
    public String getExistingPath() { return oldPath; }
    public String getGeneratedPath() { return newPath; }
    public String getStartMarker() { return startMarker; }
    public String getEndMarker() { return endMarker; }
    public String getOutputDir() { return outputDir; }
    public int getThreads() { return threads; }
    public String getSourceFolder() { return sourceFolder; }
    public String getActiveRunFolder() { return activeRunFolder; }
    public boolean isCompareEnabled() { return compareEnabled; }
    public boolean isMergeEnabled() { return mergeEnabled; }
    public int getServerPort() { return serverPort; }
    public String getConfigFilePath() { return configFilePath; }
    public String getArchetypesPreset() { return archetypesPreset; }
    public String getArchetypesRulesJson() { return archetypesRulesJson; }
    public String getMergerRulesJson() { return mergerRulesJson; }

    // Setters
    public void setMode(Mode mode) { this.mode = mode; }
    public void setOldPath(String oldPath) { this.oldPath = oldPath; }
    public void setNewPath(String newPath) { this.newPath = newPath; }
    public void setExistingPath(String existingPath) { this.oldPath = existingPath; }
    public void setGeneratedPath(String generatedPath) { this.newPath = generatedPath; }
    public void setStartMarker(String startMarker) { this.startMarker = startMarker; }
    public void setEndMarker(String endMarker) { this.endMarker = endMarker; }
    public void setOutputDir(String outputDir) { this.outputDir = outputDir; }
    public void setThreads(int threads) { this.threads = threads; }
    public void setSourceFolder(String sourceFolder) { this.sourceFolder = sourceFolder; }
    public void setActiveRunFolder(String activeRunFolder) { this.activeRunFolder = activeRunFolder; }
    public void setCompareEnabled(boolean compareEnabled) { this.compareEnabled = compareEnabled; }
    public void setMergeEnabled(boolean mergeEnabled) { this.mergeEnabled = mergeEnabled; }
    public void setServerPort(int serverPort) { this.serverPort = serverPort; }
    public void setConfigFilePath(String configFilePath) { this.configFilePath = configFilePath; }
    public void setArchetypesPreset(String archetypesPreset) { this.archetypesPreset = archetypesPreset; }
    public void setArchetypesRulesJson(String archetypesRulesJson) { this.archetypesRulesJson = archetypesRulesJson; }
    public void setMergerRulesJson(String mergerRulesJson) { this.mergerRulesJson = mergerRulesJson; }

    public String getArchetypePreset() { return archetypesPreset; }
    public void setArchetypePreset(String preset) { this.archetypesPreset = preset; }
    public String getArchetypeRulesPath() { return archetypesRulesJson; }
    public void setArchetypeRulesPath(String path) { this.archetypesRulesJson = path; }
    public String getMergerRulesPath() { return mergerRulesJson; }
    public void setMergerRulesPath(String path) { this.mergerRulesJson = path; }
    public boolean isPojoIncludeStandardAccessors() { return pojoIncludeStandardAccessors; }
    public void setPojoIncludeStandardAccessors(boolean pojoIncludeStandardAccessors) { this.pojoIncludeStandardAccessors = pojoIncludeStandardAccessors; }
    public String getPojoCustomPatterns() { return pojoCustomPatterns; }
    public void setPojoCustomPatterns(String pojoCustomPatterns) { this.pojoCustomPatterns = pojoCustomPatterns != null ? pojoCustomPatterns : ""; }
    public String getMastercraftStartMarker() { return mastercraftStartMarker; }
    public void setMastercraftStartMarker(String mastercraftStartMarker) { this.mastercraftStartMarker = mastercraftStartMarker != null ? mastercraftStartMarker : "// START_MERGE"; }
    public String getMastercraftEndMarker() { return mastercraftEndMarker; }
    public void setMastercraftEndMarker(String mastercraftEndMarker) { this.mastercraftEndMarker = mastercraftEndMarker != null ? mastercraftEndMarker : "// END_MERGE"; }
    public String getMastercraftMarkers() { return mastercraftMarkers; }
    public void setMastercraftMarkers(String mastercraftMarkers) { this.mastercraftMarkers = mastercraftMarkers != null ? mastercraftMarkers : ""; }
    public boolean isDetectLogOnlyStubs() { return detectLogOnlyStubs; }
    public void setDetectLogOnlyStubs(boolean detectLogOnlyStubs) { this.detectLogOnlyStubs = detectLogOnlyStubs; }
}
