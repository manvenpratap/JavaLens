import com.javalens.Config;
import com.javalens.archetype.ArchetypeClassifier;
import com.javalens.model.JavaModel;
import com.javalens.model.MethodModel;
import java.nio.file.Files;
import java.nio.file.Path;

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
        System.out.println("PASS: All codelens archetypes and .conf rules verified.");
    }
}
