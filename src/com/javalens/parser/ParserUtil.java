package com.javalens.parser;

import com.javalens.model.AttributeModel;
import com.javalens.model.JavaModel;
import com.javalens.model.MethodModel;

import com.sun.source.tree.*;
import com.sun.source.util.*;
import javax.tools.*;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ParserUtil {

    public static JavaModel parseFile(Path file, Path root) throws Exception {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null)
            throw new IllegalStateException("No system Java compiler — run with a JDK, not just a JRE.");

        StandardJavaFileManager fm = compiler.getStandardFileManager(null, null, null);
        Iterable<? extends JavaFileObject> units = fm.getJavaFileObjectsFromPaths(List.of(file));

        JavacTask task = (JavacTask) compiler.getTask(
                Writer.nullWriter(), fm, d -> {}, null, null, units);

        Iterable<? extends CompilationUnitTree> trees = task.parse();
        Trees treeUtils = Trees.instance(task);
        SourcePositions sourcePos = treeUtils.getSourcePositions();
        String rawSource = Files.exists(file) ? Files.readString(file) : "";
        fm.close();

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

                String simpleName = cls.getSimpleName().toString();
                String className = pkg.isEmpty() ? simpleName
                                                 : pkg + "." + simpleName;
                if (model.getClassName() == null || model.getClassName().isEmpty()) {
                    model.setClassName(className);
                    model.setSimpleClassName(simpleName);
                }

                for (Tree member : cls.getMembers()) {

                    // ── Fields ───────────────────────────────────────────────
                    if (member instanceof VariableTree vt) {
                        String mods  = modifiers(vt.getModifiers());
                        String anns  = annotations(vt.getModifiers());
                        String ftype = vt.getType() != null ? vt.getType().toString() : "";
                        String init  = vt.getInitializer() != null
                                       ? truncate(vt.getInitializer().toString(), 80) : "";
                        model.addAttribute(new AttributeModel(
                            relPath, pkg, className, vt.getName().toString(), ftype, mods, anns, init
                        ));
                    }

                    // ── Methods ──────────────────────────────────────────────
                    else if (member instanceof MethodTree mt) {
                        String mname   = mt.getName().toString();
                        boolean isCtor = "<init>".equals(mname);
                        String rtype   = isCtor ? "(constructor)"
                                                : (mt.getReturnType() != null ? mt.getReturnType().toString() : "void");
                        String mods    = modifiers(mt.getModifiers());
                        String anns    = annotations(mt.getModifiers());
                        String kind    = isCtor ? "constructor" : "method";

                        // Parameters: "Type name, Type name"
                        String params = mt.getParameters().stream()
                                          .map(p -> p.getType() + " " + p.getName())
                                          .collect(Collectors.joining(", "));

                        // Types-only signature for overload identification: "Type,Type"
                        String paramTypes = mt.getParameters().stream()
                                              .map(p -> p.getType().toString())
                                              .collect(Collectors.joining(","));

                        int pCount = mt.getParameters().size();

                        String throwsList = mt.getThrows().stream()
                                              .map(Object::toString)
                                              .collect(Collectors.joining(", "));

                        MethodModel mm = new MethodModel(
                            relPath, pkg, className, mname, rtype, mods,
                            params, pCount, throwsList, anns, kind, paramTypes
                        );
                        analyzeMethodBody(mt, mm, cu, sourcePos, rawSource);
                        model.addMethod(mm);
                    }
                }
            }
        }
        if (model != null) {
            com.javalens.archetype.ArchetypeClassifier.getInstance().classify(model);
            return model;
        }
        return new JavaModel(relPath, "");
    }

    // ── AST Method Body, STUB & Context Analysis ──────────────────────────────

    private static void analyzeMethodBody(MethodTree mt, MethodModel mm, CompilationUnitTree cu,
                                          SourcePositions sp, String rawSource) {
        long startPos = sp.getStartPosition(cu, mt);
        long endPos = sp.getEndPosition(cu, mt);
        com.javalens.archetype.ArchetypeClassifier clf = com.javalens.archetype.ArchetypeClassifier.getInstance();
        String mcStart = clf.getMastercraftStartMarker();
        String mcEnd = clf.getMastercraftEndMarker();
        mm.sourceContext = extractMethodContext(rawSource, startPos, endPos, mcStart, mcEnd, mm);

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

    private static String extractMethodContext(String rawSource, long startPos, long endPos,
                                               String mcStart, String mcEnd, MethodModel mm) {
        if (rawSource == null || rawSource.isEmpty() || startPos < 0 || startPos >= rawSource.length()) {
            return "";
        }
        int s = (int) startPos;
        int e = (endPos > s && endPos <= rawSource.length()) ? (int) endPos : Math.min(rawSource.length(), s + 512);

        // Scan preceding lines belonging to this method, stopping at previous member boundary or END marker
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

        // Detect whether method sits inside an enclosing [mcStart .. mcEnd] block or carries the marker directly
        if (mcStart != null && !mcStart.isEmpty()) {
            String prefix = rawSource.substring(0, s);
            int lastStart = prefix.lastIndexOf(mcStart);
            int lastEnd = (mcEnd != null && !mcEnd.isEmpty()) ? prefix.lastIndexOf(mcEnd) : -1;
            if (lastStart > lastEnd || snippet.contains(mcStart) || (mcEnd != null && !mcEnd.isEmpty() && snippet.contains(mcEnd))) {
                mm.inMastercraftMarkerBlock = true;
            }
        }
        return snippet;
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
        if (modTree == null) return "";
        return modTree.getFlags().stream()
                      .map(f -> f.name().toLowerCase())
                      .collect(Collectors.joining(" "));
    }

    private static String annotations(ModifiersTree modTree) {
        if (modTree == null) return "";
        return modTree.getAnnotations().stream()
                      .map(a -> a.toString().trim())
                      .collect(Collectors.joining(" "));
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        s = s.replace("\r", " ").replace("\n", " ").trim();
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }

    // ── CSV to JSON serialization ─────────────────────────────────────────────

    public static String csvToJson(Path csvPath) {
        if (!Files.exists(csvPath)) return "[]";
        try (BufferedReader br = Files.newBufferedReader(csvPath)) {
            String headerLine = br.readLine();
            if (headerLine == null) return "[]";
            String[] headers = parseCsvLine(headerLine);
            
            StringBuilder sb = new StringBuilder();
            sb.append("[\n");
            String line;
            boolean first = true;
            while ((line = br.readLine()) != null) {
                String[] cols = parseCsvLine(line);
                if (!first) sb.append(",\n");
                first = false;
                
                sb.append("  {");
                for (int i = 0; i < headers.length; i++) {
                    String val = i < cols.length ? cols[i] : "";
                    String escapedVal = val.replace("\\", "\\\\")
                                           .replace("\"", "\\\"")
                                           .replace("\n", "\\n")
                                           .replace("\r", "\\r");
                    sb.append("\"").append(headers[i]).append("\": \"").append(escapedVal).append("\"");
                    if (i < headers.length - 1) sb.append(", ");
                }
                sb.append("}");
            }
            sb.append("\n]");
            return sb.toString();
        } catch (IOException e) {
            return "[]";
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
