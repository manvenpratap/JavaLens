import com.javalens.Config;
import com.javalens.archetype.ArchetypeClassifier;
import com.javalens.model.AttributeModel;
import com.javalens.model.JavaModel;
import com.javalens.model.MethodModel;
import com.javalens.parser.ParserUtil;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Collectors;

public class ArchetypeConfigCheck {
    private static JavaModel model(String pkg, String cls, String... methods) {
        JavaModel m = new JavaModel(cls + ".java", pkg);
        m.setClassName(pkg + "." + cls);
        m.setSimpleClassName(cls);
        for (String name : methods) {
            m.addMethod(new MethodModel(cls + ".java", pkg, cls, name, "void", "public", "", 0, "", "", "method", ""));
        }
        return m;
    }

    public static void main(String[] args) throws Exception {
        ArchetypeClassifier c = new ArchetypeClassifier("bancs", null, null, true, "get*, set*, is*, has*, with*");

        // 1. Data Getter 4 structural subtypes + DG-OP
        JavaModel dgSimple = model("com.tcs.bancs.am", "AccountDG", "Get");
        c.classify(dgSimple);
        assert "DG-SIMPLE".equals(dgSimple.getArchetypeBadge()) : dgSimple.getArchetypeBadge();

        JavaModel dgPaging = model("com.tcs.bancs.am", "AccountListDG", "GetMFwd", "GetMBwd");
        c.classify(dgPaging);
        assert "DG-PAGING".equals(dgPaging.getArchetypeBadge()) : dgPaging.getArchetypeBadge();
        assert "DG-OP".equals(dgPaging.getMethods().get(0).archetypeBadge) : dgPaging.getMethods().get(0).archetypeBadge;

        JavaModel dgCursor = model("com.tcs.bancs.am", "CursorReader", "Open", "Fetch", "Close");
        c.classify(dgCursor);
        assert "DG-CURSOR".equals(dgCursor.getArchetypeBadge()) : dgCursor.getArchetypeBadge();

        JavaModel dgPageCursor = model("com.tcs.bancs.am", "FullCursorDG", "Open", "Fetch", "Close", "GetMFwd", "GetMBwd");
        c.classify(dgPageCursor);
        assert "DG-PAGE-CURS".equals(dgPageCursor.getArchetypeBadge()) : dgPageCursor.getArchetypeBadge();

        // 2. Persistent Class with SModify/MModify + LIFECYCLE + CRUD on non-persistent
        JavaModel pc = model("com.tcs.bancs.dp", "DepositContract", "Get", "Create", "SModify", "withBalance");
        c.classify(pc);
        assert "PERSISTENT".equals(pc.getArchetypeBadge()) : pc.getArchetypeBadge();
        assert "LIFECYCLE".equals(pc.getMethods().get(2).archetypeBadge) : pc.getMethods().get(2).archetypeBadge;
        assert "POJO".equals(pc.getMethods().get(3).archetypeBadge) : pc.getMethods().get(3).archetypeBadge;

        JavaModel helper = model("com.example", "OrderHelper", "Save", "Delete");
        c.classify(helper);
        assert "CRUD".equals(helper.getMethods().get(0).archetypeBadge) : helper.getMethods().get(0).archetypeBadge;

        // 3. .conf configurability (custom archetype rule + pojo.includeStandardAccessors=false)
        Path tmpConf = Files.createTempFile("javalens-arch-check", ".conf");
        try {
            Files.writeString(tmpConf,
                "archetypes.preset=bancs\n" +
                "pojo.includeStandardAccessors=false\n" +
                "pojo.customPatterns=with*\n" +
                "archetypes.rulesJson=[{\"id\":\"custom-gw\",\"target\":\"CLASS\",\"matchType\":\"SUFFIX\",\"pattern\":\"*Gateway\",\"label\":\"Gateway\",\"badge\":\"GW\",\"category\":\"INTEGRATION\",\"color\":\"#0ea5e9\",\"enabled\":true}]\n"
            );
            Config cfg = new Config();
            cfg.loadProperties(tmpConf.toString());
            ArchetypeClassifier loaded = ArchetypeClassifier.getInstance();
            JavaModel gw = model("com.example", "PayGateway", "getToken", "withTimeout");
            loaded.classify(gw);
            assert "GW".equals(gw.getArchetypeBadge()) : gw.getArchetypeBadge();
            assert !"POJO".equals(gw.getMethods().get(0).archetypeBadge) : "Standard accessor should not be POJO when disabled";
            assert "POJO".equals(gw.getMethods().get(1).archetypeBadge) : "Custom with* pattern should be POJO";
        } finally {
            Files.deleteIfExists(tmpConf);
            new Config().load();
        }

        // 4. Real AST ParserUtil check for Method Archetypes, Mastercraft Generated & STUBs
        Path tmpDir = Files.createTempDirectory("javalens-ast-check");
        Path tmpJava = tmpDir.resolve("SampleService.java");
        try {
            Files.writeString(tmpJava,
                "package com.tcs.bancs.am;\n" +
                "import java.util.*;\n" +
                "public class SampleService {\n" +
                "    private double balance;\n" +
                "    public void emptyStub() {}\n" +
                "    public String nullReturnStub() { return null; }\n" +
                "    public List<String> emptyListStub() { return Collections.emptyList(); }\n" +
                "    public void throwStub() { throw new UnsupportedOperationException(\"TODO\"); }\n" +
                "    public void logStub() { System.out.println(\"placeholder\"); }\n" +
                "    public double getBalance() { return this.balance; }\n" +
                "    public double computeFee(double amt) { double fee = amt * 0.02; return fee; }\n" +
                "    public String AMETFetchAccount(String id) { return \"ACC-\" + id; }\n" +
                "    // START_MERGE\n" +
                "    public int mergedCounter() { int x = 1; return x + 1; }\n" +
                "    // END_MERGE\n" +
                "    @javax.annotation.processing.Generated(\"Mastercraft\")\n" +
                "    public void generatedHook() { int y = 2; System.out.println(y); }\n" +
                "}\n"
            );
            JavaModel parsed = ParserUtil.parseFile(tmpJava, tmpDir);
            Map<String, MethodModel> byName = parsed.getMethods().stream()
                .collect(Collectors.toMap(m -> m.name, m -> m));

            assert byName.get("emptyStub").stub && "EMPTY_BODY".equals(byName.get("emptyStub").stubReason);
            assert byName.get("nullReturnStub").stub && "RETURN_DEFAULT".equals(byName.get("nullReturnStub").stubReason);
            assert byName.get("emptyListStub").stub && "RETURN_DEFAULT".equals(byName.get("emptyListStub").stubReason);
            assert byName.get("throwStub").stub && "UNSUPPORTED_THROW".equals(byName.get("throwStub").stubReason);
            assert byName.get("logStub").stub && "LOG_ONLY_STUB".equals(byName.get("logStub").stubReason);

            assert !byName.get("getBalance").stub && "POJO".equals(byName.get("getBalance").getArchetypeBadge())
                && "POJO_ACCESSOR".equals(byName.get("getBalance").getBodyClassification());
            assert !byName.get("computeFee").stub && "BUSINESS_CODE".equals(byName.get("computeFee").getBodyClassification())
                && !byName.get("computeFee").mastercraftGenerated;

            assert byName.get("AMETFetchAccount").mastercraftGenerated
                && "FETCH".equals(byName.get("AMETFetchAccount").getArchetypeBadge())
                && "MASTERCRAFT_ARCHETYPE".equals(byName.get("AMETFetchAccount").mastercraftReason);
            assert byName.get("mergedCounter").mastercraftGenerated
                && "MASTERCRAFT_MARKER".equals(byName.get("mergedCounter").mastercraftReason);
            assert byName.get("generatedHook").mastercraftGenerated
                && "GENERATOR_ANNOTATION".equals(byName.get("generatedHook").mastercraftReason);

            // 5. Custom Mastercraft Start & End Markers via Config (.conf)
            Path customMcConf = Files.createTempFile("javalens-mc-marker", ".conf");
            Path customJava = tmpDir.resolve("CustomMcMarkers.java");
            try {
                Files.writeString(customMcConf,
                    "mastercraft.start_marker=// MC_BEGIN\n" +
                    "mastercraft.end_marker=// MC_END\n"
                );
                Files.writeString(customJava,
                    "package com.example;\n" +
                    "public class CustomMcMarkers {\n" +
                    "    // MC_BEGIN\n" +
                    "    public int insideCustomBlock() { int v = 5; return v + 1; }\n" +
                    "    // MC_END\n" +
                    "    public int outsideCustomBlock() { int v = 7; return v + 2; }\n" +
                    "}\n"
                );
                Config mcCfg = new Config();
                mcCfg.loadProperties(customMcConf.toString());
                JavaModel customParsed = ParserUtil.parseFile(customJava, tmpDir);
                Map<String, MethodModel> customByName = customParsed.getMethods().stream()
                    .collect(Collectors.toMap(m -> m.name, m -> m));
                assert customByName.get("insideCustomBlock").mastercraftGenerated
                    && "MASTERCRAFT_MARKER".equals(customByName.get("insideCustomBlock").mastercraftReason);
                assert !customByName.get("outsideCustomBlock").mastercraftGenerated;
            } finally {
                Files.deleteIfExists(customMcConf);
                Files.deleteIfExists(customJava);
                new Config().load();
            }

            // 6. Disabling built-in rule-bancs-mo & saving/loading custom REGEX rule with backslashes
            Path customRuleConf = Files.createTempFile("javalens-rules-roundtrip", ".conf");
            try {
                String customRules = "["
                    + "{\"id\":\"rule-bancs-mo\",\"target\":\"CLASS\",\"matchType\":\"GLOB\",\"pattern\":\"MO_*\",\"label\":\"Message Object\",\"badge\":\"MSG-OBJECT\",\"category\":\"MESSAGE_DTO\",\"color\":\"#14b8a6\",\"icon\":\"fileText\",\"description\":\"MO\",\"enabled\":false},"
                    + "{\"id\":\"rule-custom-rx\",\"target\":\"CLASS\",\"matchType\":\"REGEX\",\"pattern\":\"^Order\\\\d+$\",\"label\":\"Order Entity\",\"badge\":\"ORD-RX\",\"category\":\"DOMAIN\",\"color\":\"#ec4899\",\"icon\":\"code\",\"description\":\"Regex test\",\"enabled\":true}"
                    + "]";
                Config saveCfg = new Config();
                saveCfg.setArchetypePreset("bancs");
                saveCfg.setArchetypesRulesJson(customRules);
                saveCfg.saveProperties(customRuleConf.toString());

                Config reloadCfg = new Config();
                reloadCfg.loadProperties(customRuleConf.toString());

                JavaModel moDisabled = new JavaModel("MO_Account.java", "com.example");
                moDisabled.setClassName("com.example.MO_Account");
                moDisabled.setSimpleClassName("MO_Account");
                ArchetypeClassifier.getInstance().classifyClass(moDisabled);
                assert "CLASS".equals(moDisabled.getArchetypeBadge()) : "Disabled rule-bancs-mo should fall back to CLASS, got " + moDisabled.getArchetypeBadge();

                JavaModel orderRx = new JavaModel("Order42.java", "com.example");
                orderRx.setClassName("com.example.Order42");
                orderRx.setSimpleClassName("Order42");
                ArchetypeClassifier.getInstance().classifyClass(orderRx);
                assert "ORD-RX".equals(orderRx.getArchetypeBadge()) : "Regex rule should classify Order42 as ORD-RX, got " + orderRx.getArchetypeBadge();
            } finally {
                Files.deleteIfExists(customRuleConf);
                new Config().load();
            }

            // 7. BaNCS Mastercraft marker-enclosed attributes, constructors, POJOs, and Hibernate CRUD methods
            Path bancsJava = tmpDir.resolve("TRBTAccountEntity.java");
            try {
                Files.writeString(bancsJava,
                    "package com.tcs.bancs.tr;\n" +
                    "public class TRBTAccountEntity {\n" +
                    "    private String customNote;\n" +
                    "    // START_MERGE\n" +
                    "    private String id;\n" +
                    "    private double ledgerBalance;\n" +
                    "    public TRBTAccountEntity() {}\n" +
                    "    public TRBTAccountEntity(String id) { this.id = id; }\n" +
                    "    public String getId() { return id; }\n" +
                    "    public double getLedgerBalance() { return ledgerBalance; }\n" +
                    "    public String toString() { return id; }\n" +
                    "    public int hashCode() { return id != null ? id.hashCode() : 0; }\n" +
                    "    public void resetFields() { this.ledgerBalance = 0.0; }\n" +
                    "    public void Get() { this.ledgerBalance = 1.0; }\n" +
                    "    public void Create() { this.ledgerBalance = 2.0; }\n" +
                    "    public void Modify() { this.ledgerBalance = 3.0; }\n" +
                    "    public void Delete() { this.ledgerBalance = 4.0; }\n" +
                    "    public void Save() { this.ledgerBalance = 5.0; }\n" +
                    "    public void Persist() { this.ledgerBalance = 6.0; }\n" +
                    "    // END_MERGE\n" +
                    "    public void setLedgerBalance(double b) { this.ledgerBalance = b; }\n" +
                    "    public String getCustomNote() { return customNote; }\n" +
                    "    public double customBusinessCalc() { return ledgerBalance * 1.1; }\n" +
                    "}\n"
                );
                JavaModel bancsParsed = ParserUtil.parseFile(bancsJava, tmpDir);
                assert "PERSISTENT".equals(bancsParsed.getArchetypeBadge()) : bancsParsed.getArchetypeBadge();
                Map<String, AttributeModel> attrsByName = bancsParsed.getAttributes().stream()
                    .collect(Collectors.toMap(a -> a.name, a -> a));
                Map<String, MethodModel> methsByName = bancsParsed.getMethods().stream()
                    .collect(Collectors.toMap(m -> m.name + "#" + m.parameterCount, m -> m));

                assert !attrsByName.get("customNote").mastercraftGenerated
                    && "ATTR".equals(attrsByName.get("customNote").getArchetypeBadge());
                assert attrsByName.get("id").mastercraftGenerated
                    && "MASTERCRAFT_MARKER".equals(attrsByName.get("id").mastercraftReason)
                    && "PK-ATTR".equals(attrsByName.get("id").getArchetypeBadge());
                assert attrsByName.get("ledgerBalance").mastercraftGenerated
                    && "MASTERCRAFT_MARKER".equals(attrsByName.get("ledgerBalance").mastercraftReason)
                    && "GEN-ATTR".equals(attrsByName.get("ledgerBalance").getArchetypeBadge());

                // Constructors inside markers
                MethodModel noArgCtor = methsByName.get("<init>#0");
                MethodModel argCtor = methsByName.get("<init>#1");
                assert noArgCtor.mastercraftGenerated && "MASTERCRAFT_MARKER".equals(noArgCtor.mastercraftReason)
                    && "CTOR".equals(noArgCtor.getArchetypeBadge()) && "CONSTRUCTOR".equals(noArgCtor.getBodyClassification());
                assert argCtor.mastercraftGenerated && "MASTERCRAFT_MARKER".equals(argCtor.mastercraftReason)
                    && "Mastercraft Constructor".equals(argCtor.getArchetypeLabel());

                // Getters, setters & other POJO methods inside markers
                assert methsByName.get("getId#0").mastercraftGenerated
                    && "POJO".equals(methsByName.get("getId#0").getArchetypeBadge())
                    && "Mastercraft POJO Accessor".equals(methsByName.get("getId#0").getArchetypeLabel());
                assert methsByName.get("getLedgerBalance#0").mastercraftGenerated
                    && "MASTERCRAFT_MARKER".equals(methsByName.get("getLedgerBalance#0").getMastercraftReason());
                assert methsByName.get("toString#0").mastercraftGenerated
                    && "MASTERCRAFT_MARKER".equals(methsByName.get("toString#0").mastercraftReason)
                    && "POJO".equals(methsByName.get("toString#0").getArchetypeBadge())
                    && "POJO_ACCESSOR".equals(methsByName.get("toString#0").getBodyClassification());
                assert methsByName.get("hashCode#0").mastercraftGenerated
                    && "MASTERCRAFT_MARKER".equals(methsByName.get("hashCode#0").mastercraftReason)
                    && "POJO".equals(methsByName.get("hashCode#0").getArchetypeBadge());
                assert methsByName.get("resetFields#0").mastercraftGenerated
                    && "MASTERCRAFT_MARKER".equals(methsByName.get("resetFields#0").mastercraftReason)
                    && "POJO".equals(methsByName.get("resetFields#0").getArchetypeBadge());

                // Hibernate-like Get, Create, Modify, Delete, Save, Persist inside markers
                assert methsByName.get("Get#0").mastercraftGenerated
                    && "MASTERCRAFT_MARKER".equals(methsByName.get("Get#0").mastercraftReason)
                    && "LIFECYCLE".equals(methsByName.get("Get#0").getArchetypeBadge())
                    && "PERSISTENCE_CRUD".equals(methsByName.get("Get#0").getBodyClassification());
                assert methsByName.get("Create#0").mastercraftGenerated
                    && "MASTERCRAFT_MARKER".equals(methsByName.get("Create#0").mastercraftReason)
                    && "LIFECYCLE".equals(methsByName.get("Create#0").getArchetypeBadge())
                    && "PERSISTENCE_CRUD".equals(methsByName.get("Create#0").getBodyClassification());
                assert methsByName.get("Modify#0").mastercraftGenerated
                    && "MASTERCRAFT_MARKER".equals(methsByName.get("Modify#0").mastercraftReason)
                    && "LIFECYCLE".equals(methsByName.get("Modify#0").getArchetypeBadge())
                    && "PERSISTENCE_CRUD".equals(methsByName.get("Modify#0").getBodyClassification());
                assert methsByName.get("Delete#0").mastercraftGenerated
                    && "MASTERCRAFT_MARKER".equals(methsByName.get("Delete#0").mastercraftReason)
                    && "CRUD".equals(methsByName.get("Delete#0").getArchetypeBadge())
                    && "PERSISTENCE_CRUD".equals(methsByName.get("Delete#0").getBodyClassification());
                assert methsByName.get("Save#0").mastercraftGenerated
                    && "CRUD".equals(methsByName.get("Save#0").getArchetypeBadge());
                assert methsByName.get("Persist#0").mastercraftGenerated
                    && "CRUD".equals(methsByName.get("Persist#0").getArchetypeBadge());

                // Outside markers: linked setter inherits Mastercraft, custom attr accessor & business code stay Custom
                assert methsByName.get("setLedgerBalance#1").mastercraftGenerated
                    && "Mastercraft POJO Accessor".equals(methsByName.get("setLedgerBalance#1").getArchetypeLabel());
                assert !methsByName.get("getCustomNote#0").mastercraftGenerated
                    && "Custom POJO Accessor".equals(methsByName.get("getCustomNote#0").getArchetypeLabel());
                assert !methsByName.get("customBusinessCalc#0").mastercraftGenerated
                    && "BUSINESS_CODE".equals(methsByName.get("customBusinessCalc#0").getBodyClassification());
            } finally {
                Files.deleteIfExists(bancsJava);
            }
        } finally {
            Files.deleteIfExists(tmpJava);
            Files.deleteIfExists(tmpDir);
        }

        System.out.println("PASS: All codelens archetypes, Mastercraft, STUBs, and .conf rules verified.");
    }
}
