package com.javalens;

import com.javalens.cli.CliTheme;
import com.javalens.cli.InteractiveCli;
import com.javalens.engine.CompareEngine;
import com.javalens.engine.MergeEngine;
import com.javalens.engine.ReportGenerator;
import com.javalens.model.AttributeModel;
import com.javalens.model.JavaModel;
import com.javalens.model.MethodModel;
import com.javalens.parser.ParserUtil;
import com.javalens.web.WebServer;

import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Java Analyzer — uses the built-in JDK Compiler Tree API (no external JARs).
 *
 * Compile:  javac -d bin $(find src -name "*.java")
 * Run:      java -jar javalens.jar <source-folder> [output-dir] [threads]
 */
public class JavaAnalyzer {

    // ── CSV headers ───────────────────────────────────────────────────────────

    public static final String[] ATTR_HDR = {
        "file", "package", "class", "attribute_name", "attribute_type",
        "modifiers", "annotations", "initializer"
    };
    public static final String[] METH_HDR = {
        "file", "package", "class", "method_name", "return_type",
        "modifiers", "parameters", "parameter_count", "throws", "annotations", "kind",
        "archetype_badge", "archetype_label", "archetype_category", "archetype_color", "merger_action",
        "body_classification", "is_stub", "stub_reason", "is_mastercraft", "mastercraft_reason", "statement_count"
    };

    // ── Entry point ───────────────────────────────────────────────────────────

    public static void main(String[] args) throws Exception {
        ensureBundledResourcesExtracted();
        Config config = Config.parse(args);

        if (config.getMode() == Config.Mode.INTERACTIVE) {
            InteractiveCli.start();
        } else if (config.getMode() == Config.Mode.COMPARE) {
            CompareEngine.execute(config);
        } else if (config.getMode() == Config.Mode.MERGE) {
            MergeEngine.execute(config);
        } else if (config.getMode() == Config.Mode.SERVER) {
            WebServer.start(config.getServerPort());
        } else if (config.getMode() == Config.Mode.REPORT) {
            ReportGenerator.generateFullReport(config);
        } else {
            runAnalyze(config);
        }
    }

    public static void runAnalyzeFromGui(Config config) throws Exception {
        runAnalyze(config);
    }

    private static void runAnalyze(Config config) throws Exception {
        Path sourceRoot = Paths.get(config.getSourceFolder()).toAbsolutePath();
        Path outputDir = config.createRunFolder();
        String runFolderName = outputDir.getFileName().toString();
        int  threads    = config.getThreads();

        // Walk directory for .java files
        List<Path> javaFiles = new ArrayList<>();
        Path projectRoot = java.nio.file.Paths.get("").toAbsolutePath();
        Files.walkFileTree(sourceRoot, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (file.toString().endsWith(".java")) {
                    try {
                        Path parentAbs = file.getParent().toAbsolutePath();
                        if (parentAbs.equals(projectRoot)) {
                            return FileVisitResult.CONTINUE;
                        }
                    } catch (Exception e) {
                        // ignore
                    }
                    javaFiles.add(file);
                }
                return FileVisitResult.CONTINUE;
            }
        });

        int total = javaFiles.size();
        if (total == 0) {
            CliTheme.warn("No .java files found in: " + sourceRoot);
            return;
        }

        CliTheme.printSection("AST SIGNATURE ANALYSIS", "JDK Compiler Tree API · Archetypes · Mastercraft & Stub Detection", CliTheme.CYAN);
        CliTheme.kv("Source Root", CliTheme.c(CliTheme.SKY, sourceRoot.toString()));
        CliTheme.kv("Output Folder", CliTheme.c(CliTheme.CREAM, outputDir.toString()));
        CliTheme.kv("Java Units", CliTheme.bold(CliTheme.AMBER, total + " file(s)"));
        CliTheme.kv("Worker Threads", CliTheme.c(CliTheme.CREAM, String.valueOf(threads)));
        System.out.println();

        Path attrCsv  = outputDir.resolve("java_attributes.csv");
        Path methCsv  = outputDir.resolve("java_methods.csv");
        Path errorLog = outputDir.resolve("parse_errors.txt");

        BlockingQueue<String[]> attrQ  = new LinkedBlockingQueue<>();
        BlockingQueue<String[]> methQ  = new LinkedBlockingQueue<>();
        List<String>            errLog = Collections.synchronizedList(new ArrayList<>());
        AtomicInteger           done   = new AtomicInteger(0);
        long startMs = System.currentTimeMillis();

        Thread attrWriter = csvWriter(attrCsv, ATTR_HDR, attrQ);
        Thread methWriter = csvWriter(methCsv, METH_HDR, methQ);

        // Each thread gets its own JavaCompiler instance (not thread-safe)
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<?>> futures = new ArrayList<>();

        for (Path file : javaFiles) {
            futures.add(pool.submit(() -> {
                try {
                    analyzeFile(file, sourceRoot, attrQ, methQ);
                } catch (Exception e) {
                    errLog.add(sourceRoot.relativize(file) + " : " + e.getMessage());
                }
                int n = done.incrementAndGet();
                if (n % 500 == 0 || n == total) {
                    CliTheme.printProgress("Analyze AST", n, total, startMs);
                }
                return null;
            }));
        }

        for (Future<?> f : futures) f.get();
        pool.shutdown();

        attrQ.put(new String[0]);
        methQ.put(new String[0]);
        attrWriter.join();
        methWriter.join();

        long elapsed = System.currentTimeMillis() - startMs;
        Map<String, String> doneCard = new LinkedHashMap<>();
        doneCard.put("Duration", CliTheme.bold(CliTheme.OK, String.format("%.2fs", elapsed / 1000.0)));
        doneCard.put("Attributes CSV", CliTheme.c(CliTheme.SKY, attrCsv.toAbsolutePath().toString()));
        doneCard.put("Methods CSV", CliTheme.c(CliTheme.SKY, methCsv.toAbsolutePath().toString()));
        if (!errLog.isEmpty()) {
            Files.write(errorLog, errLog);
            doneCard.put("Parse Errors", CliTheme.bold(CliTheme.ERR, errLog.size() + " (" + errorLog.toAbsolutePath() + ")"));
        } else {
            doneCard.put("Parse Errors", CliTheme.c(CliTheme.OK, "0"));
        }
        CliTheme.printCard("Analysis Completed", doneCard);

        // Write report data js for serverless UI
        ParserUtil.writeReportDataJs("ANALYZE", runFolderName, outputDir);
    }

    private static void analyzeFile(Path file, Path root,
                                    BlockingQueue<String[]> attrQ,
                                    BlockingQueue<String[]> methQ) throws Exception {
        JavaModel model = ParserUtil.parseFile(file, root);
        String relPath = model.getFile();
        String pkg = model.getPackageName();

        for (AttributeModel a : model.getAttributes()) {
            attrQ.put(new String[]{
                relPath, pkg, a.className, a.name, a.type, a.modifiers, a.annotations, a.initializer
            });
        }

        for (MethodModel m : model.getMethods()) {
            methQ.put(new String[]{
                relPath, pkg, m.className, m.name, m.returnType, m.modifiers,
                m.parameters, String.valueOf(m.parameterCount), m.throwsList, m.annotations, m.kind,
                m.getArchetypeBadge(), m.getArchetypeLabel(), m.getArchetypeCategory(), m.getArchetypeColor(), m.getMergerAction(),
                m.getBodyClassification(), m.getStubFlag(), m.getStubReason(),
                m.getMastercraftFlag(), m.getMastercraftReason(), String.valueOf(m.statementCount)
            });
        }
    }

    // ── Background CSV writer ─────────────────────────────────────────────────

    private static Thread csvWriter(Path path, String[] headers,
                                     BlockingQueue<String[]> queue) throws Exception {
        FileOutputStream fos = new FileOutputStream(path.toFile());
        Thread t = new Thread(() -> {
            try (PrintWriter pw = new PrintWriter(new BufferedWriter(
                    new OutputStreamWriter(fos, "UTF-8")))) {
                pw.println(csvRow(headers));
                while (true) {
                    String[] row = queue.take();
                    if (row.length == 0) break;
                    pw.println(csvRow(row));
                }
            } catch (Exception e) {
                System.err.println("Error writing report: " + e.getMessage());
            }
        });
        t.setDaemon(true);
        t.start();
        return t;
    }

    private static String csvRow(String[] fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(escapeCsv(fields[i] == null ? "" : fields[i]));
        }
        return sb.toString();
    }

    private static String escapeCsv(String v) {
        if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }

    public static void ensureBundledResourcesExtracted() {
        try {
            java.net.URL loc = JavaAnalyzer.class.getProtectionDomain().getCodeSource().getLocation();
            if (loc != null) {
                File jarFile = new File(loc.toURI());
                if (jarFile.isFile() && jarFile.getName().endsWith(".jar")) {
                    try (java.util.jar.JarFile jar = new java.util.jar.JarFile(jarFile)) {
                        Enumeration<java.util.jar.JarEntry> entries = jar.entries();
                        while (entries.hasMoreElements()) {
                            java.util.jar.JarEntry entry = entries.nextElement();
                            String name = entry.getName();
                            if (name.startsWith("samples/") || name.equals("index.html") || 
                                name.equals("javalens.conf") || name.equals("analyzer.properties") || 
                                name.equals("README.md")) {
                                Path dest = Paths.get(name);
                                if (entry.isDirectory()) {
                                    Files.createDirectories(dest);
                                } else if (!Files.exists(dest)) {
                                    if (dest.getParent() != null) {
                                        Files.createDirectories(dest.getParent());
                                    }
                                    try (InputStream is = jar.getInputStream(entry)) {
                                        Files.copy(is, dest, StandardCopyOption.REPLACE_EXISTING);
                                    }
                                }
                            }
                        }
                    }
                    return;
                }
            }
        } catch (Exception ignored) {}

        // Fallback for custom classloaders where location isn't a plain file URI
        extractClasspathResourceIfMissing("/index.html", Paths.get("index.html"));
        extractClasspathResourceIfMissing("/javalens.conf", Paths.get("javalens.conf"));
        extractClasspathResourceIfMissing("/analyzer.properties", Paths.get("analyzer.properties"));
        extractClasspathResourceIfMissing("/README.md", Paths.get("README.md"));

    }

    private static void extractClasspathResourceIfMissing(String resourcePath, Path destination) {
        try {
            if (!Files.exists(destination)) {
                try (InputStream is = JavaAnalyzer.class.getResourceAsStream(resourcePath)) {
                    if (is != null) {
                        if (destination.getParent() != null) {
                            Files.createDirectories(destination.getParent());
                        }
                        Files.copy(is, destination, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
        } catch (Exception ignored) {}
    }
}
