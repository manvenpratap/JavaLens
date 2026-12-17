package com.javalens.archetype;

import com.javalens.model.AttributeModel;
import com.javalens.model.JavaModel;
import com.javalens.model.MethodModel;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public class ArchetypeClassifier {

    private static final Pattern METHOD_PARAMS_SUFFIX = Pattern.compile("\\(.*\\)$");
    private static final Pattern DG_METHOD_NAME = Pattern.compile("^[A-Z]{2,4}DG.*");
    private static final int MAX_PATTERN_CACHE = 1024;
    private static final Map<String, Pattern> PATTERN_CACHE = new ConcurrentHashMap<>();

    private static ArchetypeClassifier instance;

    private String currentPreset = "bancs";
    private List<ArchetypeRule> rules = new ArrayList<>();
    private List<MergerRule> mergerRules = new ArrayList<>();
    private boolean pojoIncludeStandardAccessors = true;
    private String pojoCustomPatterns = "get*, set*, is*, has*, with*";
    private String mastercraftStartMarker = "// START_MERGE";
    private String mastercraftEndMarker = "// END_MERGE";
    private String mastercraftMarkers = "Mastercraft,Auto-generated,@generated,CodeGen";
    private boolean detectLogOnlyStubs = true;

    public ArchetypeClassifier() {
        this("bancs", null, null, true, "get*, set*, is*, has*, with*");
    }

    public ArchetypeClassifier(String preset, String customRulesJson, String customMergerRulesJson) {
        this(preset, customRulesJson, customMergerRulesJson, true, "get*, set*, is*, has*, with*");
    }

    public ArchetypeClassifier(String preset, String customRulesJson, String customMergerRulesJson,
                               boolean pojoIncludeStandardAccessors, String pojoCustomPatterns) {
        init(preset, customRulesJson, customMergerRulesJson, pojoIncludeStandardAccessors, pojoCustomPatterns);
    }

    public static synchronized ArchetypeClassifier getInstance() {
        if (instance == null) {
            instance = new ArchetypeClassifier();
        }
        return instance;
    }

    public static synchronized void resetInstance(String preset, String rulesJson, String mergerRulesJson) {
        resetInstance(preset, rulesJson, mergerRulesJson, true, "get*, set*, is*, has*, with*");
    }

    public static synchronized void resetInstance(String preset, String rulesJson, String mergerRulesJson,
                                                  boolean pojoIncludeStandardAccessors, String pojoCustomPatterns) {
        resetInstance(preset, rulesJson, mergerRulesJson, pojoIncludeStandardAccessors, pojoCustomPatterns,
                      "START_MERGE,Mastercraft,Auto-generated,@generated,CodeGen", true);
    }

    public static synchronized void resetInstance(String preset, String rulesJson, String mergerRulesJson,
                                                  boolean pojoIncludeStandardAccessors, String pojoCustomPatterns,
                                                  String mastercraftMarkers, boolean detectLogOnlyStubs) {
        resetInstance(preset, rulesJson, mergerRulesJson, pojoIncludeStandardAccessors, pojoCustomPatterns,
                      "// START_MERGE", "// END_MERGE", mastercraftMarkers, detectLogOnlyStubs);
    }

    public static synchronized void resetInstance(String preset, String rulesJson, String mergerRulesJson,
                                                  boolean pojoIncludeStandardAccessors, String pojoCustomPatterns,
                                                  String mastercraftStartMarker, String mastercraftEndMarker,
                                                  String mastercraftMarkers, boolean detectLogOnlyStubs) {
        ArchetypeClassifier next = new ArchetypeClassifier(preset, rulesJson, mergerRulesJson, pojoIncludeStandardAccessors, pojoCustomPatterns);
        if (mastercraftStartMarker != null && !mastercraftStartMarker.isBlank()) {
            next.mastercraftStartMarker = mastercraftStartMarker.trim();
        }
        if (mastercraftEndMarker != null && !mastercraftEndMarker.isBlank()) {
            next.mastercraftEndMarker = mastercraftEndMarker.trim();
        }
        if (mastercraftMarkers != null && !mastercraftMarkers.isBlank()) {
            next.mastercraftMarkers = mastercraftMarkers;
        }
        next.detectLogOnlyStubs = detectLogOnlyStubs;
        instance = next;
    }

    public void init(String preset, String customRulesJson, String customMergerRulesJson) {
        init(preset, customRulesJson, customMergerRulesJson, this.pojoIncludeStandardAccessors, this.pojoCustomPatterns);
    }

    public void init(String preset, String customRulesJson, String customMergerRulesJson,
                     boolean pojoIncludeStandardAccessors, String pojoCustomPatterns) {
        this.currentPreset = preset != null && !preset.isBlank() ? preset.trim().toLowerCase() : "bancs";
        this.pojoIncludeStandardAccessors = pojoIncludeStandardAccessors;
        this.pojoCustomPatterns = pojoCustomPatterns != null ? pojoCustomPatterns : "get*, set*, is*, has*, with*";
        PATTERN_CACHE.clear();
        
        List<ArchetypeRule> defaultRules = ArchetypePreset.getRulesForPreset(currentPreset);
        if (customRulesJson != null && !customRulesJson.trim().isEmpty()) {
            if (customRulesJson.trim().equals("[]")) {
                this.rules = new ArrayList<>();
            } else {
                List<ArchetypeRule> parsed = parseRulesJson(customRulesJson);
                this.rules = parsed.isEmpty() ? defaultRules : parsed;
            }
        } else {
            this.rules = defaultRules;
        }

        List<MergerRule> defaultMergerRules = ArchetypePreset.getMergerRulesForPreset(currentPreset);
        if (customMergerRulesJson != null && !customMergerRulesJson.trim().isEmpty()) {
            if (customMergerRulesJson.trim().equals("[]")) {
                this.mergerRules = new ArrayList<>();
            } else {
                List<MergerRule> parsedMerger = parseMergerRulesJson(customMergerRulesJson);
                this.mergerRules = parsedMerger.isEmpty() ? defaultMergerRules : parsedMerger;
            }
        } else {
            this.mergerRules = defaultMergerRules;
        }
    }

    public String getCurrentPreset() {
        return currentPreset;
    }

    public List<ArchetypeRule> getRules() {
        return Collections.unmodifiableList(rules);
    }

    public List<MergerRule> getMergerRules() {
        return Collections.unmodifiableList(mergerRules);
    }

    public boolean isPojoIncludeStandardAccessors() {
        return pojoIncludeStandardAccessors;
    }

    public String getPojoCustomPatterns() {
        return pojoCustomPatterns;
    }

    public String getMastercraftStartMarker() {
        return mastercraftStartMarker;
    }

    public String getMastercraftEndMarker() {
        return mastercraftEndMarker;
    }

    /**
     * Extracts module code (e.g. "com.tcs.bancs.TR" -> "TR", "com.tcs.bancs.PM.PaymentGateway" -> "PM").
     */
    public static String extractModule(String pkgOrFqn) {
        if (pkgOrFqn == null || pkgOrFqn.isBlank()) return "";
        String clean = METHOD_PARAMS_SUFFIX.matcher(pkgOrFqn).replaceAll("").trim();
        String[] parts = clean.split("\\.");
        if (parts.length == 0) return "";

        // Look for 2-4 letter module acronym in the package path (e.g. "tr", "pm", "gl", "TR", "PM")
        for (int i = parts.length - 1; i >= 0; i--) {
            String p = parts[i];
            if (p.length() >= 2 && p.length() <= 4 && !Set.of("com", "org", "net", "app", "tcs", "bancs", "java", "main", "core", "test").contains(p.toLowerCase())) {
                return p.toUpperCase();
            }
        }

        if (parts.length >= 4 && Set.of("com", "org", "io", "net", "dev", "app").contains(parts[0].toLowerCase())) {
            return parts[3].toUpperCase();
        }
        if (parts.length >= 3 && Set.of("com", "org", "io", "net", "dev", "app").contains(parts[0].toLowerCase())) {
            return parts[2].toUpperCase();
        }
        return parts[0].toUpperCase();
    }

    public static boolean isMessageObjectName(String name) {
        if (name == null || name.isBlank()) return false;
        String upper = name.trim().toUpperCase();
        if (upper.startsWith("MO_INP_") || upper.startsWith("MO_OUT_") || upper.startsWith("MO_")) {
            return true;
        }
        if (upper.matches("^[A-Z]{2,4}MO_.*") || upper.matches("^[A-Z]{2,4}MO$") || upper.endsWith("_MO") || upper.endsWith("MO")) {
            return true;
        }
        return false;
    }

    public static boolean isPojo(String methodName) {
        return isPojo(methodName, true, "get*, set*, is*, has*, with*");
    }

    public boolean isPojoConfigured(String methodName) {
        return isPojo(methodName, this.pojoIncludeStandardAccessors, this.pojoCustomPatterns);
    }

    private static final Set<String> STANDARD_OBJECT_POJO_METHODS = Set.of(
            "toString", "hashCode", "equals", "canEqual", "getClass", "compareTo", "clone", "finalize", "notify", "notifyAll", "wait"
    );
    private static final Set<String> HIBERNATE_CRUD_METHODS_LOWER = Set.of(
            "get", "create", "modify", "smodify", "mmodify", "mmodidy",
            "save", "update", "saveorupdate", "delete", "remove",
            "persist", "merge", "load", "refresh", "evict"
    );
    private static final Set<String> MARKER_POJO_HELPER_EXACT_LOWER = Set.of(
            "copy", "deepcopy", "shallowcopy", "builder", "tobuilder", "reset", "clear"
    );

    public static boolean isPojo(String methodName, boolean includeStandardAccessors, String customPatterns) {
        if (methodName == null || methodName.isBlank()) return false;
        String n = methodName.replaceAll("\\(.*\\)$", "").trim();
        if (n.equals("Get") || n.equals("Create") || n.equals("Modify")
                || n.equals("SModify") || n.equals("MModify") || n.equals("MModidy")) {
            return false;
        }

        if (STANDARD_OBJECT_POJO_METHODS.contains(n)) return true;

        if (includeStandardAccessors) {
            if (n.length() > 3 && n.startsWith("get") && (Character.isUpperCase(n.charAt(3)) || Character.isDigit(n.charAt(3)) || n.charAt(3) == '_')) return true;
            if (n.length() > 3 && n.startsWith("set") && (Character.isUpperCase(n.charAt(3)) || Character.isDigit(n.charAt(3)) || n.charAt(3) == '_')) return true;
            if (n.length() > 2 && n.startsWith("is") && (Character.isUpperCase(n.charAt(2)) || Character.isDigit(n.charAt(2)) || n.charAt(2) == '_')) return true;
            if (n.length() > 3 && n.startsWith("has") && (Character.isUpperCase(n.charAt(3)) || Character.isDigit(n.charAt(3)) || n.charAt(3) == '_')) return true;
        }

        if (customPatterns != null && !customPatterns.isBlank()) {
            for (String rawPat : customPatterns.split("[,\\n]+")) {
                String pat = rawPat.trim();
                if (pat.isEmpty()) continue;
                String pLower = pat.toLowerCase();
                if (pLower.equals("get*") || pLower.equals("set*") || pLower.equals("is*") || pLower.equals("has*")) continue;
                String regexStr = "^" + Pattern.quote(pat).replace("*", "\\E.*\\Q") + "$";
                try {
                    if (getCachedPattern(regexStr).matcher(n).matches()) {
                        return true;
                    }
                } catch (Exception ignored) {}
            }
        }
        return false;
    }

    /**
     * Classifies a class model, its attributes, and all of its methods, assigning archetypes and merger policies.
     */
    public void classify(JavaModel model) {
        if (model == null) return;
        classifyClass(model);
        boolean hasExplicitMarkers = hasAnyMastercraftMarkers(model);
        Map<String, AttributeModel> attrIndex = new HashMap<>();
        for (AttributeModel a : model.getAttributes()) {
            classifyAttribute(a, model, hasExplicitMarkers);
            if (a.name != null && !a.name.isBlank()) {
                attrIndex.put(a.name.toLowerCase(), a);
            }
        }
        for (MethodModel m : model.getMethods()) {
            classifyMethod(m, model, attrIndex, hasExplicitMarkers);
        }
    }

    private boolean hasAnyMastercraftMarkers(JavaModel model) {
        for (AttributeModel a : model.getAttributes()) {
            if (a != null && (a.inMastercraftMarkerBlock || matchesMastercraftMarker(a.sourceContext))) {
                return true;
            }
        }
        for (MethodModel m : model.getMethods()) {
            if (m != null && (m.inMastercraftMarkerBlock || matchesMastercraftMarker(m.sourceContext))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Classifies an AttributeModel for Mastercraft marker origin, key/constant role, and configured attribute rules.
     */
    public void classifyAttribute(AttributeModel attr, JavaModel classModel, boolean hasExplicitMarkers) {
        if (attr == null) return;
        String anns = attr.annotations != null ? attr.annotations.toLowerCase() : "";
        String mods = attr.modifiers != null ? attr.modifiers.toLowerCase() : "";
        String cBadge = classModel != null ? classModel.getArchetypeBadge() : "";

        if (anns.contains("@generated") || anns.contains("mastercraft") || anns.contains("generated")) {
            attr.mastercraftGenerated = true;
            attr.mastercraftReason = "GENERATOR_ANNOTATION";
        } else if (attr.inMastercraftMarkerBlock || matchesMastercraftMarker(attr.sourceContext)) {
            attr.mastercraftGenerated = true;
            attr.mastercraftReason = "MASTERCRAFT_MARKER";
        } else if (!hasExplicitMarkers && MASTERCRAFT_CLASS_ARCHETYPES.contains(cBadge)) {
            attr.mastercraftGenerated = true;
            attr.mastercraftReason = "MASTERCRAFT_ARCHETYPE";
        } else {
            attr.mastercraftGenerated = false;
            attr.mastercraftReason = "NONE";
        }

        String aName = attr.name != null ? attr.name.trim() : "";
        String pkg = classModel != null ? classModel.getPackageName() : attr.packageName;
        String cName = classModel != null ? classModel.getSimpleClassName() : attr.className;
        String fqn = (cName != null ? cName + "." : "") + aName;

        for (ArchetypeRule rule : rules) {
            if (!rule.enabled) continue;
            if (rule.target != ArchetypeRule.Target.ATTRIBUTE && rule.target != ArchetypeRule.Target.ANY) continue;
            if (matchesRule(aName, rule, fqn, pkg)) {
                attr.archetypeBadge = rule.badge != null && !rule.badge.isBlank() ? rule.badge : rule.label.toUpperCase();
                attr.archetypeLabel = rule.label;
                attr.archetypeCategory = rule.category;
                attr.archetypeColor = rule.color;
                return;
            }
        }

        boolean isStaticFinal = mods.contains("static") && mods.contains("final");
        if (attr.isPrimaryKey()) {
            attr.archetypeBadge = "PK-ATTR";
            attr.archetypeLabel = attr.mastercraftGenerated ? "Mastercraft Primary Key" : "Primary Key Field";
            attr.archetypeCategory = "PERSISTENCE";
            attr.archetypeColor = "#6366f1";
        } else if (isStaticFinal) {
            attr.archetypeBadge = "CONST";
            attr.archetypeLabel = attr.mastercraftGenerated ? "Mastercraft Constant" : "Class Constant";
            attr.archetypeCategory = "CONSTANT";
            attr.archetypeColor = "#8b5cf6";
        } else if (attr.mastercraftGenerated) {
            attr.archetypeBadge = "GEN-ATTR";
            attr.archetypeLabel = "Mastercraft Attribute";
            attr.archetypeCategory = "GENERATED_SCHEMA";
            attr.archetypeColor = "#0ea5e9";
        } else if (attr.isMandatory()) {
            attr.archetypeBadge = "REQ-ATTR";
            attr.archetypeLabel = "Mandatory Attribute";
            attr.archetypeCategory = "DOMAIN_FIELD";
            attr.archetypeColor = "#f59e0b";
        } else {
            attr.archetypeBadge = "ATTR";
            attr.archetypeLabel = "Custom Attribute";
            attr.archetypeCategory = "GENERAL";
            attr.archetypeColor = "#64748b";
        }
    }

    /**
     * Classifies a Java class model into an archetype (DATA-GRABBER, PERSISTENT, MSG-OBJECT, CTRL, SRV, etc.).
     */
    public void classifyClass(JavaModel model) {
        if (model == null) return;
        String className = model.getSimpleClassName();
        if (className == null || className.isBlank()) {
            className = model.getClassName();
            if (className.contains(".")) {
                className = className.substring(className.lastIndexOf('.') + 1);
            }
        }
        if (className == null || className.isBlank()) return;

        String pkg = model.getPackageName();
        String fullFqn = (pkg != null && !pkg.isBlank()) ? pkg + "." + className : className;

        // 1. Check Message Object (honors user edits, disable toggle, or deletion)
        ArchetypeRule moRule = findRuleByIdOrBadge("rule-bancs-mo", "MSG-OBJECT", ArchetypeRule.Target.CLASS);
        if (moRule != null) {
            boolean matchesMo = matchesRule(className, moRule, fullFqn, pkg)
                    || ((moRule.matchType == ArchetypeRule.MatchType.STRUCTURAL || "MO_*".equals(moRule.pattern))
                        && isMessageObjectName(className));
            if (matchesMo) {
                model.setArchetype(moRule.badge, moRule.label, moRule.category, moRule.color);
                return;
            }
        }

        // Extract method set once per class instead of re-scanning per structural check
        Set<String> methodsLower = extractMethodNamesLower(model);

        // 2. Check Persistent Class (has Get, Create, Modify/SModify/MModify methods, or PC_ convention)
        if (isPersistentClass(methodsLower, className)) {
            ArchetypeRule pcRule = findRuleByIdOrBadge("rule-bancs-pc", "PERSISTENT", ArchetypeRule.Target.CLASS);
            if (pcRule != null) {
                model.setArchetype(pcRule.badge, pcRule.label, pcRule.category, pcRule.color);
                return;
            }
        }

        // 3. Check Data Getter Class & 4 Structural Subtypes (Simple, Paging, Cursor, Paging Cursor)
        if (isDataGetterClass(methodsLower, className, pkg, fullFqn)) {
            String subtype = getDataGetterSubtype(methodsLower, className);
            String targetId = "rule-bancs-dg-simple";
            String defBadge = "DG-SIMPLE";
            String defLabel = "Simple Data Getter";
            String defColor = "#06b6d4";
            if ("PAGE_CURSOR".equals(subtype)) {
                targetId = "rule-bancs-dg-paging-cursor";
                defBadge = "DG-PAGE-CURS";
                defLabel = "Paging Cursor Data Getter";
                defColor = "#2563eb";
            } else if ("CURSOR".equals(subtype)) {
                targetId = "rule-bancs-dg-cursor";
                defBadge = "DG-CURSOR";
                defLabel = "Cursor Data Getter";
                defColor = "#0d9488";
            } else if ("PAGING".equals(subtype)) {
                targetId = "rule-bancs-dg-paging";
                defBadge = "DG-PAGING";
                defLabel = "Paging Data Getter";
                defColor = "#0284c7";
            }

            ArchetypeRule specific = findRuleByIdOrBadge(targetId, defBadge, ArchetypeRule.Target.CLASS);
            if (specific != null) {
                model.setArchetype(specific.badge, specific.label, specific.category, specific.color);
                return;
            }
            ArchetypeRule parentDg = findRuleByIdOrBadge("rule-bancs-dg", "DATA-GETTER", ArchetypeRule.Target.CLASS);
            if (parentDg != null) {
                if (isRuleExplicitlyDisabled(targetId)) {
                    model.setArchetype(parentDg.badge, parentDg.label, parentDg.category, parentDg.color);
                } else {
                    model.setArchetype(defBadge, parentDg.label, parentDg.category, defColor);
                }
                return;
            }
        }

        // 4. Match configured class rules
        for (ArchetypeRule rule : rules) {
            if (!rule.enabled) continue;
            if (rule.target != ArchetypeRule.Target.CLASS && rule.target != ArchetypeRule.Target.ANY) continue;
            if (rule.matchType == ArchetypeRule.MatchType.STRUCTURAL) continue;

            if (matchesRule(className, rule, fullFqn, pkg)) {
                model.setArchetype(rule.badge, rule.label, rule.category, rule.color);
                return;
            }
        }

        // Default / Unclassified class
        model.setArchetype("CLASS", "Java Class", "GENERAL", "#64748b");
    }

    private Set<String> extractMethodNamesLower(JavaModel model) {
        Set<String> set = new HashSet<>();
        if (model == null) return set;
        for (MethodModel m : model.getMethods()) {
            if (m != null && m.name != null && !m.name.isBlank()) {
                set.add(METHOD_PARAMS_SUFFIX.matcher(m.name).replaceAll("").trim().toLowerCase());
            }
        }
        return set;
    }

    private boolean isPersistentClass(Set<String> methods, String className) {
        if (isMessageObjectName(className)) return false;
        boolean hasGet = methods.contains("get");
        boolean hasCreate = methods.contains("create");
        boolean hasModify = methods.contains("modify") || methods.contains("smodify")
                || methods.contains("mmodify") || methods.contains("mmodidy");
        if (hasGet && hasCreate && hasModify) return true;
        return methods.isEmpty() && className.toUpperCase().startsWith("PC_");
    }

    private boolean isDataGetterClass(Set<String> methods, String className, String pkg, String fqn) {
        if (isMessageObjectName(className)) return false;
        if (methods.contains("create") && (methods.contains("modify") || methods.contains("smodify")
                || methods.contains("mmodify") || methods.contains("mmodidy"))) {
            return false;
        }
        String upper = className.toUpperCase();
        String mod = extractModule(pkg != null && !pkg.isBlank() ? pkg : fqn);
        boolean hasModPrefix = !mod.isEmpty() && (upper.startsWith(mod + "DG") || upper.startsWith(mod + "GETTER") || upper.startsWith(mod + "GRABBER"));
        if (hasModPrefix || upper.endsWith("DG") || upper.contains("DG")
                || upper.endsWith("GETTER") || upper.endsWith("DATAGETTER")
                || upper.endsWith("GRABBER") || upper.endsWith("DATAGRABBER")
                || DG_METHOD_NAME.matcher(upper).matches()) {
            return true;
        }
        boolean isCursor = methods.contains("open") && methods.contains("fetch") && methods.contains("close");
        boolean isPaging = methods.contains("getmfwd") && methods.contains("getmbwd");
        return isCursor || isPaging;
    }

    private String getDataGetterSubtype(Set<String> methods, String className) {
        boolean isCursor = methods.contains("open") && methods.contains("fetch") && methods.contains("close");
        boolean isPaging = methods.contains("getmfwd") && methods.contains("getmbwd");
        if (isCursor && isPaging) return "PAGE_CURSOR";
        if (isCursor) return "CURSOR";
        if (isPaging) return "PAGING";
        if (methods.contains("get")) return "SIMPLE";
        String upper = className != null ? className.toUpperCase() : "";
        if ((upper.contains("PAGE") || upper.contains("PAGING")) && upper.contains("CURSOR")) return "PAGE_CURSOR";
        if (upper.contains("CURSOR")) return "CURSOR";
        if (upper.contains("PAGE") || upper.contains("PAGING") || upper.contains("MFWD") || upper.contains("MBWD")) return "PAGING";
        return "SIMPLE";
    }

    /**
     * Classifies a MethodModel into an archetype and resolves its merger action.
     */
    public void classifyMethod(MethodModel method, JavaModel classModel) {
        Map<String, AttributeModel> attrIndex = new HashMap<>();
        if (classModel != null) {
            for (AttributeModel a : classModel.getAttributes()) {
                if (a != null && a.name != null && !a.name.isBlank()) {
                    attrIndex.put(a.name.toLowerCase(), a);
                }
            }
        }
        classifyMethod(method, classModel, attrIndex, hasAnyMastercraftMarkers(classModel));
    }

    private void classifyMethod(MethodModel method, JavaModel classModel,
                                Map<String, AttributeModel> attrIndex, boolean hasExplicitMarkers) {
        if (method == null) return;
        String mName = method.name != null ? method.name.trim() : "";
        String pkg = classModel != null ? classModel.getPackageName() : method.packageName;
        String className = classModel != null ? classModel.getSimpleClassName() : method.className;
        String fqn = (className != null ? className + "." : "") + mName;
        AttributeModel linkedAttr = findLinkedAttribute(mName, attrIndex);

        assignMethodArchetype(method, classModel, mName, pkg, fqn, linkedAttr);
        method.mergerAction = resolveMergerAction(method, classModel);
        finalizeMethodOriginAndBody(method, classModel, linkedAttr, hasExplicitMarkers);
    }

    private AttributeModel findLinkedAttribute(String methodName, Map<String, AttributeModel> attrIndex) {
        if (methodName == null || attrIndex == null || attrIndex.isEmpty()) return null;
        String clean = METHOD_PARAMS_SUFFIX.matcher(methodName).replaceAll("").trim();
        for (String prefix : new String[]{"get", "set", "has", "is", "with"}) {
            if (clean.length() > prefix.length() && clean.startsWith(prefix)) {
                String stem = clean.substring(prefix.length()).toLowerCase();
                AttributeModel exact = attrIndex.get(stem);
                if (exact != null) return exact;
                if (prefix.equals("is") || prefix.equals("has")) {
                    AttributeModel prefixed = attrIndex.get(clean.toLowerCase());
                    if (prefixed != null) return prefixed;
                }
            }
        }
        return null;
    }

    private static boolean isHibernateCrudMethod(String methodName) {
        if (methodName == null || methodName.isBlank()) return false;
        String clean = METHOD_PARAMS_SUFFIX.matcher(methodName).replaceAll("").trim();
        return HIBERNATE_CRUD_METHODS_LOWER.contains(clean.toLowerCase());
    }

    private static boolean isMarkerPojoHelper(String methodName) {
        if (methodName == null || methodName.isBlank()) return false;
        String lower = METHOD_PARAMS_SUFFIX.matcher(methodName).replaceAll("").trim().toLowerCase();
        return MARKER_POJO_HELPER_EXACT_LOWER.contains(lower)
                || (lower.startsWith("reset") && lower.length() > 5)
                || (lower.startsWith("clear") && lower.length() > 5)
                || (lower.startsWith("populate") && lower.length() > 8)
                || (lower.startsWith("copy") && lower.length() > 4);
    }

    private void assignMethodArchetype(MethodModel method, JavaModel classModel, String mName,
                                       String pkg, String fqn, AttributeModel linkedAttr) {
        boolean inMarker = method.inMastercraftMarkerBlock || matchesMastercraftMarker(method.sourceContext);

        // 1. Check constructors first (distinguish marker-generated constructors vs custom)
        if (method.isConstructor()) {
            method.archetypeBadge = "CTOR";
            method.archetypeLabel = inMarker ? "Mastercraft Constructor" : "Constructor";
            method.archetypeCategory = inMarker ? "GENERATED_CODE" : "GENERAL";
            method.archetypeColor = inMarker ? "#0ea5e9" : "#64748b";
            return;
        }

        // 2. Check if it's a persistent lifecycle method (Get, Create, Modify/SModify/MModify on a Persistent class)
        if (classModel != null && "PERSISTENT".equals(classModel.getArchetypeBadge()) &&
                (mName.equals("Get") || mName.equals("Create") || mName.equals("Modify")
                        || mName.equals("SModify") || mName.equals("MModify") || mName.equals("MModidy"))) {
            method.archetypeBadge = "LIFECYCLE";
            method.archetypeLabel = (inMarker ? "Mastercraft Persistent Lifecycle (" : "Persistent Lifecycle (") + mName + ")";
            method.archetypeCategory = "PERSISTENCE";
            method.archetypeColor = "#6366f1";
            return;
        }

        // 3. Check standard / configured POJO accessor or Object/POJO method (distinguishing Mastercraft vs Custom POJOs)
        if (isPojoConfigured(mName)) {
            boolean mcLinked = linkedAttr != null && linkedAttr.mastercraftGenerated;
            boolean isObjMethod = STANDARD_OBJECT_POJO_METHODS.contains(METHOD_PARAMS_SUFFIX.matcher(mName).replaceAll("").trim());
            method.archetypeBadge = "POJO";
            if (isObjMethod) {
                method.archetypeLabel = (inMarker || mcLinked) ? "Mastercraft POJO Method" : "POJO Object Method";
            } else {
                method.archetypeLabel = (inMarker || mcLinked)
                        ? "Mastercraft POJO Accessor"
                        : (linkedAttr != null ? "Custom POJO Accessor" : "Accessor / POJO");
            }
            method.archetypeCategory = "ACCESSOR";
            method.archetypeColor = (inMarker || mcLinked) ? "#0ea5e9" : "#71717a";
            return;
        }

        // 4. Check active method rules
        for (ArchetypeRule rule : rules) {
            if (!rule.enabled) continue;
            if (rule.target != ArchetypeRule.Target.METHOD && rule.target != ArchetypeRule.Target.ANY) continue;

            if (matchesRule(mName, rule, fqn, pkg)) {
                method.archetypeBadge = rule.badge != null && !rule.badge.isBlank() ? rule.badge : rule.label.toUpperCase();
                method.archetypeLabel = (inMarker && "CRUD".equals(method.archetypeBadge))
                        ? "Mastercraft " + rule.label
                        : rule.label;
                method.archetypeCategory = rule.category;
                method.archetypeColor = rule.color;
                return;
            }
        }

        // 5. Fallback for code inside Mastercraft Start..End markers (Hibernate CRUD, POJO helpers, or generated methods)
        if (inMarker) {
            if (isHibernateCrudMethod(mName)) {
                method.archetypeBadge = "CRUD";
                method.archetypeLabel = "Mastercraft CRUD Operation";
                method.archetypeCategory = "PERSISTENCE";
                method.archetypeColor = "#d946ef";
                return;
            }
            if (isMarkerPojoHelper(mName)) {
                method.archetypeBadge = "POJO";
                method.archetypeLabel = "Mastercraft POJO Method";
                method.archetypeCategory = "ACCESSOR";
                method.archetypeColor = "#0ea5e9";
                return;
            }
            method.archetypeBadge = "MC-GEN";
            method.archetypeLabel = "Mastercraft Generated Method";
            method.archetypeCategory = "GENERATED_CODE";
            method.archetypeColor = "#0ea5e9";
            return;
        }

        // 6. Default / Unclassified method
        method.archetypeBadge = "METHOD";
        method.archetypeLabel = "Member Method";
        method.archetypeCategory = "GENERAL";
        method.archetypeColor = "#64748b";
    }

    private static final Set<String> MASTERCRAFT_METHOD_ARCHETYPES = Set.of(
        "FETCH", "MUTATE", "TASK-OWN", "TASK-COMMON", "BATCH", "PRE-BATCH", "POST-BATCH",
        "DG-OP", "CRUD", "LIFECYCLE", "MC-GEN"
    );
    private static final Set<String> MASTERCRAFT_CLASS_ARCHETYPES = Set.of(
        "PERSISTENT", "DATA-GETTER", "DG-SIMPLE", "DG-PAGING", "DG-CURSOR", "DG-PAGE-CURS", "MSG-OBJECT"
    );

    private void finalizeMethodOriginAndBody(MethodModel method, JavaModel classModel,
                                             AttributeModel linkedAttr, boolean hasExplicitMarkers) {
        if (!detectLogOnlyStubs && "LOG_ONLY_STUB".equals(method.stubReason)) {
            method.stub = false;
            method.stubReason = "NONE";
        }

        // Determine Mastercraft / generator origin
        String anns = method.annotations != null ? method.annotations.toLowerCase() : "";
        String mBadge = method.getArchetypeBadge();
        String cBadge = classModel != null ? classModel.getArchetypeBadge() : "";
        String pkg = classModel != null ? classModel.getPackageName() : method.packageName;
        String mod = extractModule(pkg != null && !pkg.isBlank() ? pkg : method.className);
        boolean isDgNamedMethod = method.name != null && (
                (!mod.isEmpty() && method.name.toUpperCase().startsWith(mod + "DG"))
                || DG_METHOD_NAME.matcher(method.name.toUpperCase()).matches());

        if (anns.contains("@generated") || anns.contains("generated") || anns.contains("mastercraft")) {
            method.mastercraftGenerated = true;
            method.mastercraftReason = "GENERATOR_ANNOTATION";
        } else if (method.inMastercraftMarkerBlock || matchesMastercraftMarker(method.sourceContext)) {
            method.mastercraftGenerated = true;
            method.mastercraftReason = "MASTERCRAFT_MARKER";
        } else if (MASTERCRAFT_METHOD_ARCHETYPES.contains(mBadge)
                || isDgNamedMethod
                || (MASTERCRAFT_CLASS_ARCHETYPES.contains(cBadge) && ("LIFECYCLE".equals(mBadge) || "DG-OP".equals(mBadge) || "CRUD".equals(mBadge)))
                || (!hasExplicitMarkers && MASTERCRAFT_CLASS_ARCHETYPES.contains(cBadge) && "POJO".equals(mBadge))) {
            method.mastercraftGenerated = true;
            method.mastercraftReason = "MASTERCRAFT_ARCHETYPE";
        } else if ("POJO".equals(mBadge) && linkedAttr != null && linkedAttr.mastercraftGenerated) {
            method.mastercraftGenerated = true;
            method.mastercraftReason = "MASTERCRAFT_MARKER".equals(linkedAttr.mastercraftReason)
                    ? "MASTERCRAFT_MARKER"
                    : "MASTERCRAFT_ARCHETYPE";
        } else {
            method.mastercraftGenerated = false;
            method.mastercraftReason = "NONE";
        }

        // Finalize body classification summary
        if ("ABSTRACT_OR_INTERFACE".equals(method.bodyClassification)) {
            return;
        }
        if (method.stub) {
            method.bodyClassification = "STUB";
        } else if (method.isConstructor()) {
            method.bodyClassification = "CONSTRUCTOR";
        } else if ("POJO".equals(method.getArchetypeBadge())) {
            method.bodyClassification = "POJO_ACCESSOR";
        } else if ("CRUD".equals(mBadge) || "LIFECYCLE".equals(mBadge)) {
            method.bodyClassification = "PERSISTENCE_CRUD";
        } else if (method.mastercraftGenerated && "MASTERCRAFT_MARKER".equals(method.mastercraftReason)) {
            method.bodyClassification = "MASTERCRAFT_GENERATED";
        } else {
            method.bodyClassification = "BUSINESS_CODE";
        }
    }

    private boolean matchesMastercraftMarker(String context) {
        if (context == null || context.isEmpty() || mastercraftMarkers == null || mastercraftMarkers.isBlank()) {
            return false;
        }
        String lower = context.toLowerCase();
        for (String marker : mastercraftMarkers.split(",")) {
            String m = marker.trim().toLowerCase();
            if (!m.isEmpty() && lower.contains(m)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Resolves the merger action for a given method according to active MergerRules.
     */
    public String resolveMergerAction(MethodModel method, JavaModel classModel) {
        String badge = method.archetypeBadge != null ? method.archetypeBadge : "";
        
        // Exact badge match
        for (MergerRule r : mergerRules) {
            if (r.enabled && r.archetype.equalsIgnoreCase(badge)) {
                return r.action.name();
            }
        }

        // Category match
        if (method.archetypeCategory != null) {
            for (MergerRule r : mergerRules) {
                if (r.enabled && r.archetype.equalsIgnoreCase(method.archetypeCategory)) {
                    return r.action.name();
                }
            }
        }

        // Persistent class lifecycle fallback
        if ("LIFECYCLE".equals(badge) || (classModel != null && "PERSISTENT".equals(classModel.getArchetypeBadge()))) {
            for (MergerRule r : mergerRules) {
                if (r.enabled && r.archetype.equalsIgnoreCase("PERSISTENT")) {
                    return r.action.name();
                }
            }
        }

        // Universal fallback rule ("*")
        for (MergerRule r : mergerRules) {
            if (r.enabled && r.archetype.equals("*")) {
                return r.action.name();
            }
        }

        return MergerRule.MergeAction.MARKER_MERGE.name();
    }

    private boolean matchesRule(String name, ArchetypeRule rule, String fqn, String pkg) {
        if (name == null || rule == null || rule.pattern == null) return false;
        String pattern = rule.pattern.trim();
        ArchetypeRule.MatchType matchType = rule.matchType;

        String moduleName = extractModule(pkg != null ? pkg : fqn);

        String resolved = pattern;
        if (resolved.contains("{MODULE}") || resolved.contains("{MOD}")) {
            if (moduleName.isBlank()) {
                resolved = resolved.replace("{MODULE}", "[A-Z]{2,4}").replace("{MOD}", "[A-Z]{2,4}");
                matchType = ArchetypeRule.MatchType.REGEX;
            } else {
                resolved = resolved.replace("{MODULE}", moduleName).replace("{MOD}", moduleName);
            }
        }

        if (resolved.startsWith("/") && resolved.endsWith("/")) {
            try {
                String rx = resolved.substring(1, resolved.length() - 1);
                Pattern p = getCachedPattern(rx);
                return p.matcher(name).find() || (fqn != null && p.matcher(fqn).find());
            } catch (Exception e) {
                return false;
            }
        }

        if (matchType == ArchetypeRule.MatchType.REGEX) {
            try {
                Pattern p = getCachedPattern(resolved);
                return p.matcher(name).find() || (fqn != null && p.matcher(fqn).find());
            } catch (Exception e) {
                return false;
            }
        }

        if (resolved.contains("*") || matchType == ArchetypeRule.MatchType.GLOB) {
            String regexStr = "^" + Pattern.quote(resolved).replace("*", "\\E.*\\Q") + "$";
            try {
                Pattern p = getCachedPattern(regexStr);
                return p.matcher(name).matches();
            } catch (Exception e) {
                return false;
            }
        }

        String nLower = name.toLowerCase();
        String rLower = resolved.toLowerCase();

        if (matchType == ArchetypeRule.MatchType.PREFIX) {
            return nLower.startsWith(rLower);
        }
        if (matchType == ArchetypeRule.MatchType.SUFFIX) {
            return nLower.endsWith(rLower);
        }
        if (matchType == ArchetypeRule.MatchType.CONTAINS) {
            return nLower.contains(rLower);
        }
        if (matchType == ArchetypeRule.MatchType.EXACT) {
            return nLower.equals(rLower);
        }

        return nLower.startsWith(rLower);
    }

    private static Pattern getCachedPattern(String regex) {
        if (PATTERN_CACHE.size() > MAX_PATTERN_CACHE) {
            PATTERN_CACHE.clear();
        }
        return PATTERN_CACHE.computeIfAbsent(regex, rx -> Pattern.compile(rx, Pattern.CASE_INSENSITIVE));
    }

    private ArchetypeRule findRuleByIdOrBadge(String id, String badge, ArchetypeRule.Target target) {
        for (ArchetypeRule r : rules) {
            if (r.enabled && (r.id.equals(id) || r.badge.equalsIgnoreCase(badge))) {
                if (target == null || r.target == target || r.target == ArchetypeRule.Target.ANY) {
                    return r;
                }
            }
        }
        return null;
    }

    private boolean isRuleExplicitlyDisabled(String id) {
        for (ArchetypeRule r : rules) {
            if (r.id.equals(id) && !r.enabled) {
                return true;
            }
        }
        return false;
    }

    /**
     * Lightweight JSON parser for rules array without external library dependencies.
     */
    public static List<ArchetypeRule> parseRulesJson(String json) {
        List<ArchetypeRule> list = new ArrayList<>();
        if (json == null || json.isBlank()) return list;
        try {
            String trimmed = json.trim();
            if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) return list;
            String inner = trimmed.substring(1, trimmed.length() - 1).trim();
            if (inner.isEmpty()) return list;

            List<String> objects = splitJsonObjects(inner);
            for (String obj : objects) {
                Map<String, String> kv = parseSimpleJsonObject(obj);
                String id = kv.get("id");
                ArchetypeRule.Target target = ArchetypeRule.Target.fromString(kv.getOrDefault("target", kv.get("scope")));
                ArchetypeRule.MatchType matchType = ArchetypeRule.MatchType.fromString(kv.get("matchType"));
                String pattern = kv.getOrDefault("pattern", "");
                String label = kv.getOrDefault("label", "");
                String badge = kv.getOrDefault("badge", "");
                String category = kv.getOrDefault("category", "CUSTOM");
                String color = kv.getOrDefault("color", "#3b82f6");
                String icon = kv.getOrDefault("icon", "tag");
                String description = kv.getOrDefault("description", "");
                boolean enabled = !"false".equalsIgnoreCase(kv.get("enabled"));
                list.add(new ArchetypeRule(id, target, matchType, pattern, label, badge, category, color, icon, description, enabled));
            }
        } catch (Exception ignored) {}
        return list;
    }

    /**
     * Lightweight JSON parser for merger rules array.
     */
    public static List<MergerRule> parseMergerRulesJson(String json) {
        List<MergerRule> list = new ArrayList<>();
        if (json == null || json.isBlank()) return list;
        try {
            String trimmed = json.trim();
            if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) return list;
            String inner = trimmed.substring(1, trimmed.length() - 1).trim();
            if (inner.isEmpty()) return list;

            List<String> objects = splitJsonObjects(inner);
            for (String obj : objects) {
                Map<String, String> kv = parseSimpleJsonObject(obj);
                String id = kv.get("id");
                String archetype = kv.getOrDefault("archetype", "*");
                MergerRule.MergeAction action = MergerRule.MergeAction.fromString(kv.get("action"));
                String description = kv.getOrDefault("description", "");
                boolean enabled = !"false".equalsIgnoreCase(kv.get("enabled"));
                list.add(new MergerRule(id, archetype, action, description, enabled));
            }
        } catch (Exception ignored) {}
        return list;
    }

    private static List<String> splitJsonObjects(String inner) {
        List<String> list = new ArrayList<>();
        int depth = 0;
        int start = -1;
        boolean inQuotes = false;
        boolean escape = false;

        for (int i = 0; i < inner.length(); i++) {
            char c = inner.charAt(i);
            if (escape) {
                escape = false;
                continue;
            }
            if (c == '\\') {
                escape = true;
                continue;
            }
            if (c == '"') {
                inQuotes = !inQuotes;
                continue;
            }
            if (!inQuotes) {
                if (c == '{') {
                    if (depth == 0) start = i;
                    depth++;
                } else if (c == '}') {
                    depth--;
                    if (depth == 0 && start != -1) {
                        list.add(inner.substring(start, i + 1));
                        start = -1;
                    }
                }
            }
        }
        return list;
    }

    private static Map<String, String> parseSimpleJsonObject(String obj) {
        Map<String, String> map = new LinkedHashMap<>();
        String clean = obj.trim();
        if (clean.startsWith("{")) clean = clean.substring(1);
        if (clean.endsWith("}")) clean = clean.substring(0, clean.length() - 1);

        boolean inQuotes = false;
        boolean escape = false;
        StringBuilder curKey = new StringBuilder();
        StringBuilder curVal = new StringBuilder();
        boolean readingKey = true;

        for (int i = 0; i < clean.length(); i++) {
            char c = clean.charAt(i);
            if (escape) {
                if (readingKey) curKey.append(c); else curVal.append(c);
                escape = false;
                continue;
            }
            if (c == '\\') {
                escape = true;
                continue;
            }
            if (c == '"') {
                inQuotes = !inQuotes;
                continue;
            }
            if (!inQuotes && c == ':' && readingKey) {
                readingKey = false;
                continue;
            }
            if (!inQuotes && c == ',') {
                String k = curKey.toString().trim();
                String v = curVal.toString().trim();
                if (!k.isEmpty()) map.put(k, v);
                curKey.setLength(0);
                curVal.setLength(0);
                readingKey = true;
                continue;
            }
            if (readingKey) curKey.append(c); else curVal.append(c);
        }
        String k = curKey.toString().trim();
        String v = curVal.toString().trim();
        if (!k.isEmpty()) map.put(k, v);
        return map;
    }
}
