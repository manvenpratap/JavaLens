package com.javalens.parser;

import com.javalens.model.AttributeModel;
import com.javalens.model.JavaModel;
import com.javalens.model.MethodModel;

import com.sun.source.tree.*;
import com.sun.source.util.*;
import javax.tools.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class ParserUtil {

    private static final JavaCompiler SYSTEM_COMPILER = ToolProvider.getSystemJavaCompiler();
    // ThreadLocal StandardJavaFileManager reuses JDK module/boot state across files on the same worker
    private static final ThreadLocal<StandardJavaFileManager> THREAD_FILE_MANAGER =
            ThreadLocal.withInitial(() -> SYSTEM_COMPILER != null
                    ? SYSTEM_COMPILER.getStandardFileManager(null, null, StandardCharsets.UTF_8)
                    : null);

    public static JavaModel parseFile(Path file, Path root) throws Exception {
        if (SYSTEM_COMPILER == null)
            throw new IllegalStateException("No system Java compiler — run with a JDK, not just a JRE.");

        String rawSource = Files.exists(file) ? Files.readString(file) : "";
        StandardJavaFileManager fm = THREAD_FILE_MANAGER.get();
        JavaFileObject memUnit = new SimpleJavaFileObject(file.toUri(), JavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                return rawSource;
            }
        };

        JavacTask task = (JavacTask) SYSTEM_COMPILER.getTask(
                Writer.nullWriter(), fm, d -> {}, null, null, List.of(memUnit));

        Iterable<? extends CompilationUnitTree> trees = task.parse();
        Trees treeUtils = Trees.instance(task);
        SourcePositions sourcePos = treeUtils.getSourcePositions();

        com.javalens.archetype.ArchetypeClassifier clf = com.javalens.archetype.ArchetypeClassifier.getInstance();
        String mcStart = clf.getMastercraftStartMarker();
        String mcEnd = clf.getMastercraftEndMarker();
        List<int[]> markerSpans = findMarkerSpans(rawSource, mcStart, mcEnd);

        String relPath = root == null ? file.getFileName().toString()
                                      : root.toAbsolutePath().normalize().relativize(file.toAbsolutePath().normalize()).toString().replace('\\', '/');

        JavaModel model = null;

        for (CompilationUnitTree cu : trees) {
            String pkg = cu.getPackageName() != null ? cu.getPackageName().toString() : "";
            if (model == null) {
                model = new JavaModel(relPath, pkg);
            }

            for (Tree typeTree : cu.getTypeDecls()) {
                if (!(typeTree instanceof ClassTree cls)) continue;
                visitClassTree(cls, cu, sourcePos, rawSource, relPath, pkg, "", mcStart, mcEnd, markerSpans, model);
            }
        }
        if (model != null) {
            clf.classify(model);
            return model;
        }
        return new JavaModel(relPath, "");
    }

    private static void visitClassTree(ClassTree cls, CompilationUnitTree cu, SourcePositions sourcePos,
                                       String rawSource, String relPath, String pkg, String enclosingClassName,
                                       String mcStart, String mcEnd, List<int[]> markerSpans, JavaModel model) {
        String simpleName = cls.getSimpleName().toString();
        String className;
        if (enclosingClassName != null && !enclosingClassName.isEmpty()) {
            className = simpleName.isEmpty() ? enclosingClassName : enclosingClassName + "." + simpleName;
        } else {
            className = pkg.isEmpty() ? simpleName : pkg + "." + simpleName;
        }
        if (model.getClassName() == null || model.getClassName().isEmpty()) {
            model.setClassName(className);
            model.setSimpleClassName(simpleName);
        }

        for (Tree member : cls.getMembers()) {
            // ── Nested Classes / Inner Types ─────────────────────────────────
            if (member instanceof ClassTree nested) {
                visitClassTree(nested, cu, sourcePos, rawSource, relPath, pkg, className, mcStart, mcEnd, markerSpans, model);
                continue;
            }

            // ── Fields ───────────────────────────────────────────────────────
            if (member instanceof VariableTree vt) {
                String mods  = modifiers(vt.getModifiers());
                String anns  = annotations(vt.getModifiers());
                String ftype = vt.getType() != null ? vt.getType().toString() : "";
                String init  = vt.getInitializer() != null
                               ? truncate(vt.getInitializer().toString(), 80) : "";
                AttributeModel am = new AttributeModel(
                    relPath, pkg, className, vt.getName().toString(), ftype, mods, anns, init
                );
                MemberContext ctx = extractMemberContext(
                    rawSource, sourcePos.getStartPosition(cu, vt), sourcePos.getEndPosition(cu, vt),
                    mcStart, mcEnd, markerSpans
                );
                am.sourceContext = ctx.snippet;
                am.inMastercraftMarkerBlock = ctx.inMarkerBlock;
                model.addAttribute(am);
            }

            // ── Methods ──────────────────────────────────────────────────────
            else if (member instanceof MethodTree mt) {
                String mname   = mt.getName().toString();
                boolean isCtor = "<init>".equals(mname);
                String rtype   = isCtor ? "(constructor)"
                                        : (mt.getReturnType() != null ? mt.getReturnType().toString() : "void");
                String mods    = modifiers(mt.getModifiers());
                String anns    = annotations(mt.getModifiers());
                String kind    = isCtor ? "constructor" : "method";

                List<? extends VariableTree> paramList = mt.getParameters();
                int pCount = paramList.size();
                String params;
                String paramTypes;
                if (pCount == 0) {
                    params = "";
                    paramTypes = "";
                } else {
                    StringBuilder pBuf = new StringBuilder(pCount * 16);
                    StringBuilder tBuf = new StringBuilder(pCount * 10);
                    for (int pi = 0; pi < pCount; pi++) {
                        VariableTree p = paramList.get(pi);
                        String pt = String.valueOf(p.getType());
                        if (pi > 0) {
                            pBuf.append(", ");
                            tBuf.append(',');
                        }
                        pBuf.append(pt).append(' ').append(p.getName());
                        tBuf.append(pt);
                    }
                    params = pBuf.toString();
                    paramTypes = tBuf.toString();
                }

                List<? extends ExpressionTree> throwsExprs = mt.getThrows();
                String throwsList;
                if (throwsExprs.isEmpty()) {
                    throwsList = "";
                } else {
                    StringBuilder thBuf = new StringBuilder();
                    for (int ti = 0; ti < throwsExprs.size(); ti++) {
                        if (ti > 0) thBuf.append(", ");
                        thBuf.append(throwsExprs.get(ti).toString());
                    }
                    throwsList = thBuf.toString();
                }

                MethodModel mm = new MethodModel(
                    relPath, pkg, className, mname, rtype, mods,
                    params, pCount, throwsList, anns, kind, paramTypes
                );
                analyzeMethodBody(mt, mm, cu, sourcePos, rawSource, mcStart, mcEnd, markerSpans);
                model.addMethod(mm);
            }
        }
    }

    // ── AST Method Body, STUB & Context Analysis ──────────────────────────────

    private static void analyzeMethodBody(MethodTree mt, MethodModel mm, CompilationUnitTree cu,
                                          SourcePositions sp, String rawSource,
                                          String mcStart, String mcEnd, List<int[]> markerSpans) {
        long startPos = sp.getStartPosition(cu, mt);
        long endPos = sp.getEndPosition(cu, mt);
        MemberContext ctx = extractMemberContext(rawSource, startPos, endPos, mcStart, mcEnd, markerSpans);
        mm.sourceContext = ctx.snippet;
        mm.inMastercraftMarkerBlock = ctx.inMarkerBlock;

        BlockTree body = mt.getBody();
        if (body == null) {
            mm.bodyClassification = "ABSTRACT_OR_INTERFACE";
            mm.statementCount = 0;
            return;
        }

        List<StatementTree> effective = new ArrayList<>();
        for (StatementTree st : body.getStatements()) {
            if (!(st instanceof EmptyStatementTree)) {
                effective.add(st);
            }
        }
        mm.statementCount = effective.size();

        boolean isCtor = mm.isConstructor();
        if (effective.isEmpty()) {
            if (!isCtor) {
                mm.stub = true;
                mm.stubReason = "EMPTY_BODY";
            }
            return;
        }

        if (effective.size() == 1) {
            StatementTree only = effective.get(0);
            if (only instanceof ThrowTree tt && isStubThrow(tt)) {
                mm.stub = true;
                mm.stubReason = "UNSUPPORTED_THROW";
                return;
            }
            if (!isCtor && only instanceof ReturnTree rt && isDefaultStubReturn(rt)) {
                mm.stub = true;
                mm.stubReason = "RETURN_DEFAULT";
                return;
            }
        }

        if (!isCtor && areAllLogOrPrintStatements(effective)) {
            mm.stub = true;
            mm.stubReason = "LOG_ONLY_STUB";
            return;
        }

        if (!isCtor && effective.size() <= 1 && hasTodoOrStubComment(mm.sourceContext)
                && !(effective.get(0) instanceof IfTree || effective.get(0) instanceof ForLoopTree
                || effective.get(0) instanceof EnhancedForLoopTree || effective.get(0) instanceof WhileLoopTree
                || effective.get(0) instanceof SwitchTree || effective.get(0) instanceof TryTree)) {
            mm.stub = true;
            mm.stubReason = "TODO_STUB";
        }
    }

    private static final class MemberContext {
        final String snippet;
        final boolean inMarkerBlock;

        MemberContext(String snippet, boolean inMarkerBlock) {
            this.snippet = snippet;
            this.inMarkerBlock = inMarkerBlock;
        }
    }

    /** Computes [startOffset, endOffset] spans for Mastercraft marker blocks once per file. */
    private static List<int[]> findMarkerSpans(String rawSource, String mcStart, String mcEnd) {
        List<int[]> spans = new ArrayList<>();
        if (rawSource == null || rawSource.isEmpty() || mcStart == null || mcStart.isEmpty()) {
            return spans;
        }
        boolean hasDistinctEnd = mcEnd != null && !mcEnd.isEmpty() && !mcEnd.equals(mcStart);
        int openStart = -1;
        int pos = 0;
        int len = rawSource.length();
        while (pos < len) {
            int nextStart = rawSource.indexOf(mcStart, pos);
            int nextEnd = hasDistinctEnd ? rawSource.indexOf(mcEnd, pos) : -1;
            if (nextStart < 0 && nextEnd < 0) break;

            boolean isStartToken = nextStart >= 0 && (nextEnd < 0 || nextStart <= nextEnd);
            int hit = isStartToken ? nextStart : nextEnd;
            int hitLen = (isStartToken ? mcStart : mcEnd).length();

            if (!isInsideStringLiteral(rawSource, hit)) {
                if (!hasDistinctEnd) {
                    if (openStart < 0) openStart = hit;
                    else { spans.add(new int[]{openStart, hit + hitLen}); openStart = -1; }
                } else if (isStartToken) {
                    if (openStart < 0) openStart = hit;
                } else if (openStart >= 0) {
                    spans.add(new int[]{openStart, hit + hitLen});
                    openStart = -1;
                }
            }
            pos = hit + Math.max(1, hitLen);
        }
        if (openStart >= 0) {
            spans.add(new int[]{openStart, len});
        }
        return spans;
    }

    private static boolean isInsideStringLiteral(String src, int offset) {
        int lineStart = src.lastIndexOf('\n', Math.max(0, offset - 1)) + 1;
        boolean inQuote = false;
        boolean escaped = false;
        for (int i = lineStart; i < offset; i++) {
            char c = src.charAt(i);
            if (escaped) { escaped = false; continue; }
            if (c == '\\') { escaped = true; continue; }
            if (c == '"') inQuote = !inQuote;
        }
        return inQuote;
    }

    private static MemberContext extractMemberContext(String rawSource, long startPos, long endPos,
                                                      String mcStart, String mcEnd, List<int[]> markerSpans) {
        if (rawSource == null || rawSource.isEmpty() || startPos < 0 || startPos >= rawSource.length()) {
            return new MemberContext("", false);
        }
        int s = (int) startPos;
        int e = (endPos > s && endPos <= rawSource.length()) ? (int) endPos : Math.min(rawSource.length(), s + 512);

        // Scan preceding lines belonging to this member, stopping at previous member boundary or END marker
        int lead = s;
        int lines = 0;
        while (lead > 0 && lines < 5) {
            lead--;
            char ch = rawSource.charAt(lead);
            if (ch == '}' || ch == ';') {
                lead++;
                break;
            }
            if (ch == '\n') lines++;
        }
        String leading = rawSource.substring(Math.max(0, lead), s);
        if (mcEnd != null && !mcEnd.isEmpty()) {
            int endIdx = leading.lastIndexOf(mcEnd);
            if (endIdx >= 0) {
                int nl = leading.indexOf('\n', endIdx);
                leading = nl >= 0 ? leading.substring(nl + 1) : "";
            }
        }
        String snippet = leading + rawSource.substring(s, e);

        boolean inBlock = false;
        for (int[] span : markerSpans) {
            if (s >= span[0] && s <= span[1]) {
                inBlock = true;
                break;
            }
        }
        if (!inBlock && mcStart != null && !mcStart.isEmpty() && leading.contains(mcStart)) {
            inBlock = true;
        }
        return new MemberContext(snippet, inBlock);
    }

    private static boolean isStubThrow(ThrowTree tt) {
        String expr = tt.getExpression() != null ? tt.getExpression().toString().toLowerCase() : "";
        return expr.contains("unsupportedoperationexception")
                || expr.contains("notimplemented")
                || expr.contains("not implemented")
                || expr.contains("unimplemented")
                || expr.contains("todo")
                || expr.contains("stub");
    }

    private static boolean isDefaultStubReturn(ReturnTree rt) {
        ExpressionTree expr = rt.getExpression();
        if (expr == null) return true;
        if (expr instanceof LiteralTree) return true;
        if (expr instanceof MethodInvocationTree mit && mit.getArguments().isEmpty()) {
            String sel = mit.getMethodSelect().toString();
            return sel.equals("Collections.emptyList") || sel.equals("Collections.emptySet")
                    || sel.equals("Collections.emptyMap") || sel.equals("List.of")
                    || sel.equals("Set.of") || sel.equals("Map.of")
                    || sel.equals("Optional.empty");
        }
        return false;
    }

    private static boolean areAllLogOrPrintStatements(List<StatementTree> stmts) {
        for (StatementTree st : stmts) {
            if (!(st instanceof ExpressionStatementTree est)) return false;
            if (!(est.getExpression() instanceof MethodInvocationTree mit)) return false;
            String sel = mit.getMethodSelect().toString();
            boolean isLogOrPrint = sel.startsWith("System.out.print") || sel.startsWith("System.err.print")
                    || sel.startsWith("log.") || sel.startsWith("logger.")
                    || sel.startsWith("LOG.") || sel.startsWith("LOGGER.");
            if (!isLogOrPrint) return false;
        }
        return !stmts.isEmpty();
    }

    private static boolean hasTodoOrStubComment(String context) {
        if (context == null || context.isEmpty()) return false;
        String lower = context.toLowerCase();
        return lower.contains("// todo") || lower.contains("todo:") || lower.contains("fixme")
                || lower.contains("not implemented") || lower.contains("auto-generated method stub")
                || lower.contains("// stub");
    }

    // ── AST extraction helpers ────────────────────────────────────────────────

    private static String modifiers(ModifiersTree modTree) {
        if (modTree == null || modTree.getFlags().isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (javax.lang.model.element.Modifier f : modTree.getFlags()) {
            if (!first) sb.append(' ');
            first = false;
            sb.append(f.name().toLowerCase());
        }
        return sb.toString();
    }

    private static String annotations(ModifiersTree modTree) {
        if (modTree == null || modTree.getAnnotations().isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        List<? extends AnnotationTree> anns = modTree.getAnnotations();
        for (int i = 0; i < anns.size(); i++) {
            if (i > 0) sb.append(' ');
            sb.append(anns.get(i).toString().trim());
        }
        return sb.toString();
    }

    public static String truncate(String s, int max) {
        if (s == null) return "";
        s = s.replace("\r", " ").replace("\n", " ").trim();
        return s.length() <= max ? s : s.substring(0, Math.max(0, max - 3)) + "...";
    }

    public static int countLines(Path path) {
        if (path == null || !Files.exists(path)) return 0;
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            int lines = 0;
            while (reader.readLine() != null) lines++;
            return lines;
        } catch (IOException e) {
            return 0;
        }
    }

    public static String csvRow(String... fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(escapeCsv(fields[i] == null ? "" : fields[i]));
        }
        return sb.toString();
    }

    public static String escapeCsv(String v) {
        if (v == null) return "";
        if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }

    // ── CSV to JSON serialization ─────────────────────────────────────────────

    public static String csvToJson(Path csvPath) {
        if (!Files.exists(csvPath)) return "[]";
        try (BufferedReader br = Files.newBufferedReader(csvPath)) {
            String headerLine = br.readLine();
            if (headerLine == null) return "[]";
            String[] headers = parseCsvLine(headerLine);

            StringBuilder sb = new StringBuilder(4096);
            sb.append('[');
            String line;
            boolean first = true;
            while ((line = br.readLine()) != null) {
                String[] cols = parseCsvLine(line);
                if (!first) sb.append(',');
                first = false;

                sb.append('{');
                for (int i = 0; i < headers.length; i++) {
                    String val = i < cols.length ? cols[i] : "";
                    sb.append('"');
                    appendJsonEscaped(sb, headers[i]);
                    sb.append("\":\"");
                    appendJsonEscaped(sb, val);
                    sb.append('"');
                    if (i < headers.length - 1) sb.append(',');
                }
                sb.append('}');
            }
            sb.append(']');
            return sb.toString();
        } catch (IOException e) {
            return "[]";
        }
    }

    private static void appendJsonEscaped(StringBuilder sb, String s) {
        if (s == null || s.isEmpty()) return;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\': sb.append("\\\\"); break;
                case '"': sb.append("\\\""); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
    }

    public static String[] parseCsvLine(String line) {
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
        return result.toArray(new String[0]);
    }

    public static void writeReportDataJs(String mode, String runFolder, Path outputDir) {
        Path attrFile = outputDir.resolve("java_attributes.csv");
        String attrJson = csvToJson(attrFile);
        
        Path methFile = outputDir.resolve("java_methods.csv");
        String methJson = csvToJson(methFile);

        Path compAttrFile = outputDir.resolve("comparison_attributes.csv");
        String compAttrJson = csvToJson(compAttrFile);

        Path compMethFile = outputDir.resolve("comparison_methods.csv");
        String compMethJson = csvToJson(compMethFile);

        Path reportFile = outputDir.resolve("javalens_report.csv");
        String reportJson = csvToJson(reportFile);

        Path mergeResultsFile = outputDir.resolve("merge_results.csv");
        String mergeResultsJson = csvToJson(mergeResultsFile);

        String timestamp = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                               .format(java.time.LocalDateTime.now());

        com.javalens.archetype.ArchetypeClassifier classifier = com.javalens.archetype.ArchetypeClassifier.getInstance();
        StringBuilder rulesJson = new StringBuilder("[");
        List<com.javalens.archetype.ArchetypeRule> curRules = classifier.getRules();
        for (int k = 0; k < curRules.size(); k++) {
            if (k > 0) rulesJson.append(",");
            rulesJson.append(curRules.get(k).toJson());
        }
        rulesJson.append("]");

        StringBuilder mergerRulesJson = new StringBuilder("[");
        List<com.javalens.archetype.MergerRule> curMRules = classifier.getMergerRules();
        for (int k = 0; k < curMRules.size(); k++) {
            if (k > 0) mergerRulesJson.append(",");
            mergerRulesJson.append(curMRules.get(k).toJson());
        }
        mergerRulesJson.append("]");

        StringBuilder js = new StringBuilder();
        js.append("window.javaLensReportData = {\n");
        js.append("  \"timestamp\": \"").append(timestamp).append("\",\n");
        js.append("  \"mode\": \"").append(mode).append("\",\n");
        js.append("  \"activeRunFolder\": \"").append(runFolder.replace("\\", "/")).append("\",\n");
        js.append("  \"archetypes\": {\n");
        js.append("    \"preset\": \"").append(classifier.getCurrentPreset()).append("\",\n");
        js.append("    \"rules\": ").append(rulesJson).append(",\n");
        js.append("    \"mergerRules\": ").append(mergerRulesJson).append("\n");
        js.append("  },\n");
        js.append("  \"attributes\": ").append(attrJson).append(",\n");
        js.append("  \"methods\": ").append(methJson).append(",\n");
        js.append("  \"compare_attributes\": ").append(compAttrJson).append(",\n");
        js.append("  \"compare_methods\": ").append(compMethJson).append(",\n");
        js.append("  \"report\": ").append(reportJson).append(",\n");
        js.append("  \"merge_results\": ").append(mergeResultsJson).append("\n");
        js.append("};\n");

        try {
            Files.writeString(Paths.get("java_report_data.js"), js.toString());
            System.out.println("  Auto-load dashboard updated: java_report_data.js");
        } catch (IOException e) {
            System.err.println("Warning: Failed to write java_report_data.js: " + e.getMessage());
        }
    }
}
