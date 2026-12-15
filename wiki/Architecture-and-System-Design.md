# JavaLens — Architecture & System Design

> **Executive Overview**: High-performance, zero-external-dependency static analysis, archetype classification, semantic diffing, and marker-guided merge engine for Java 17+ repositories. Powered directly by the standard OpenJDK Compiler Tree API (`com.sun.source.tree`), JavaLens provides an interactive **Foundry Obsidian / Drafting Vellum** Web UI and a 256-color **Foundry Terminal CLI**.

All system architectures, synthesis workflows, comparison sequences, data pipelines, and engine lifecycles are embedded below as native Mermaid diagrams.

---

## 🏛️ 1. System Architecture

```mermaid
flowchart TD
    User["Developer / CI Pipeline\n(Foundry CLI & Web GUI :8080)"]

    subgraph JVMBoundary["Java 17+ JVM (Zero Third-Party Libraries)"]
        Runtime["JavaLens Runtime\n(CliTheme Wizard & Embedded HttpServer)"]
        Cfg["Config Manager\n(javalens.conf & Presets)"]

        subgraph ASTCore["Pure JDK AST & Archetype Core"]
            Tree["Compiler Tree API\n(com.sun.source.tree)"]
            Arch["Archetype Classifier\n(Rules, Mastercraft & STUBs)"]
            Diff["Semantic Diff Engine\n(AST Delta Comparator)"]
            Merge["Marker Merge Engine\n(Policy-Guided Splicing)"]
        end

        Web["Foundry Web UI\n(Single-file index.html)"]
        Reports["Multi-Format Reports\n(CSV, XLSX, JSON, HTML, ZIP)"]
    end

    User -->|"CLI / HTTP"| Runtime
    Runtime -->|"load .conf"| Cfg
    Runtime -->|"parse AST"| Tree
    Tree -->|"classify"| Arch
    Arch -->|"compare"| Diff
    Arch -->|"apply policies"| Merge
    Merge -->|"emit CSV/XLSX"| Reports
    Runtime -->|"AST telemetry"| Web
```

### Architectural Breakdown & Component Responsibilities
* **Zero External Dependencies**: Built strictly with standard OpenJDK modules (`java.compiler`, `jdk.compiler`, `jdk.httpserver`, `java.desktop`). No Maven/Gradle runtime dependencies or third-party JARs.
* **Java Compiler Tree API Core (`com.sun.source.tree`)**: Parses Java source files directly into AST trees (`CompilationUnitTree`, `ClassTree`, `MethodTree`, `VariableTree`) to extract exact signatures, annotations, exceptions, modifiers, and statement structures.
* **Archetype, Mastercraft & STUB Classifier (`com.javalens.archetype`)**: Supports BaNCS, Spring, and DDD presets alongside user-defined JSON rules (`PREFIX`, `REGEX`, `GLOB`, `STRUCTURAL`, `ANNOTATION`, `ANY`). Automatically flags Mastercraft generated blocks (`// START_MERGE` .. `// END_MERGE` or marker tokens) and empty/log-only STUB methods.
* **Semantic Diff & Policy-Guided Merge Engine**: Compares v1/v2 member signatures cleanly and applies per-archetype merger actions (`MARKER_MERGE`, `PRESERVE_EXISTING`, `CLEAN_OVERWRITE`, `ADD_IF_MISSING`, `SKIP`) alongside primary-key and mandatory-field change tracking.
* **Foundry Web GUI & Embedded HTTP Server**: `WebServer` serves the single-file Obsidian/Vellum SPA (`index.html`), live streaming endpoints (`/api/analyze`, `/api/compare`, `/api/merge`, `/api/generate-report`), live archetype/merger JSON rule persistence (`/api/archetypes`), and on-demand exports (`/api/report-download`).
* **Foundry Terminal CLI (`CliTheme`, `InteractiveCli`)**: Provides a `NO_COLOR`-aware 256-color terminal experience with rounded Unicode summary cards, colorized CSV previews, shared progress bars, and grouped `--help` / config menus.

---

## 🔄 2. Codebase Synthesis & Merge Workflow

```mermaid
flowchart LR
    A["1. Source & .conf\n(v1/v2 & Rules)"] --> B["2. Compiler AST\n(com.sun.source.tree)"]
    B --> C["3. Archetype & Stubs\n(Mastercraft, DG & POJO)"]
    C --> D["4. Delta Classifier\n(Added, Modified, Removed)"]
    D --> E["5. Policy Merger\n(Marker Splice & Preserve)"]
    E --> F["6. Unified Reports\n(CSV + On-Demand Exports)"]
```

### Operational Workflow Stages
1. **Configuration & Discovery**: Resolves CLI flags and `javalens.conf` directives, compiling archetype and merger policies (`Config.syncClassifier()`).
2. **Compiler AST Parsing**: Recursively parses baseline (`v1`) and generated (`v2`) `.java` files via worker thread pools.
3. **Archetype, Mastercraft & STUB Classification**: Tags each class/method (including BaNCS 4 Data Getter structural subtypes `DG-SIMPLE`, `DG-PAGING`, `DG-CURSOR`, `DG-PAGE-CURS`, POJO accessors, Mastercraft markers, and stub methods).
4. **Semantic Delta Classification**: Categorizes member evolution into `ADDED`, `MODIFIED`, `UNCHANGED`, or `REMOVED`.
5. **Policy-Guided Merge & Audit**: Splices marked code blocks cleanly while preserving untouched baseline code and tracking byte/line deltas, PK changes, and mandatory field audits.
6. **Unified Reporting**: Outputs `javalens_report.csv`, `merge_results.csv`, `javalens_summary.txt`, and `java_report_data.js`; secondary formats (`xlsx`, `json`, `html`, `md`, `xml`, `zip`) build lazily on demand.

---

## ⚡ 3. Semantic Comparison & Report Sequence

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Developer
    participant Core as JavaLens Core
    participant Tree as AST + Archetypes
    participant Diff as Comparator & Merge
    participant Report as Report Engine

    Dev->>Core: javalens.jar -m report -e v1 -g v2
    Core->>Tree: Parse AST & classify archetypes/stubs
    Tree-->>Core: Classified class & method signatures
    Core->>Diff: Diff signatures & merge marked blocks
    Diff-->>Core: Delta map & merge_results telemetry
    Core->>Report: Write javalens_report.csv & summary
    Report-->>Dev: Colorized CLI Cards / Web Audit Table
```

### Execution Sequence Details
* **Step 1**: Developer launches batch CLI (`-m report` / `-m compare`), Interactive Wizard (`-i`), or Web Workbench (`-m server`).
* **Steps 2–3**: `ParserUtil` parses compilation units while `ArchetypeClassifier` annotates class/method badges, Mastercraft flags, stub flags, and resolved merger policies.
* **Steps 4–5**: `CompareEngine` and `MergeEngine` compute semantic deltas and apply marker/policy rules while auditing byte size, line count, PKs, and mandatory fields.
* **Steps 6–7**: `ReportGenerator` writes lightweight CSVs and plain summary tables, while `CliTheme` or `WebServer` renders interactive telemetry in terminal cards or sortable browser tables.

---

## 🌊 4. AST Synthesis Data Flow Pipeline

```mermaid
flowchart LR
    subgraph S1["1. Sources & Rules"]
        Java["Java & .conf Inputs\n(.java trees & rules)"]
    end
    subgraph S2["2. AST & Archetypes"]
        Tree["AST + Archetype Core\n(signatures, MC & stubs)"]
    end
    subgraph S3["3. Comparator"]
        Diff["Delta Comparator\n(semantic diff engine)"]
    end
    subgraph S4["4. Merger"]
        Merge["Policy Marker Merger\n(safe block splicing)"]
    end
    subgraph S5["5. Outputs"]
        CSV["CSV & Export Bundles\n(CSV, XLSX, HTML, ZIP)"]
        GUI["Foundry Web & CLI\n(index.html & CliTheme)"]
    end

    Java -->|"parse & classify"| Tree
    Tree -->|"classified AST"| Diff
    Diff -->|"changes & policies"| Merge
    Merge -->|"activity report"| CSV
    Merge -->|"telemetry"| GUI
```

### Data Pipeline Mechanics & Invariants
* **Bounded-Heap Streaming**: Compilation units are parsed and serialized via background CSV writer queues without retaining full AST token graphs across repositories.
* **Single Source of Truth Rules**: Archetype and merger rules flow identically across `.conf` persistence, headless CLI flags, Java unit assertions, and `/api/archetypes` Web UI edits.
* **Non-Destructive Marker Splicing**: Source formatting and custom business logic outside marked spans remain untouched, governed by per-archetype merger policies.

---

## ⏱️ 5. Analysis & Merge Pipeline Lifecycle

```mermaid
stateDiagram-v2
    [*] --> Boot: Load javalens.conf
    Boot --> Dispatch: syncClassifier
    Dispatch --> Parse_AST: run
    Dispatch --> Web_Server: server (:8080)
    Dispatch --> Foundry_CLI: wizard (-i)
    Foundry_CLI --> Parse_AST: exec
    Parse_AST --> Diff_Merge: AST
    Diff_Merge --> Complete: emit CSV
    Complete --> [*]
```

### State Transitions & Operational Modes
* **`Boot`**: Resolves configuration precedence (`-c`, `JAVALENS_CONF`, `./javalens.conf`, `./analyzer.properties`, `~/.javalens.conf`, bundled JAR defaults) and initializes `ArchetypeClassifier`.
* **`Dispatch`**: Routes execution to batch analysis/compare/merge/report modes, interactive Foundry wizard (`-i`), or embedded HTTP workbench (`-m server`).
* **`Parse_AST`**: Runs parallel JDK Compiler Tree extraction with Mastercraft and stub telemetry.
* **`Diff_Merge`**: Performs signature diffing and policy-aware block splicing.
* **`Complete`**: Writes run-folder CSV artifacts, `javalens_summary.txt`, and `java_report_data.js` before exiting cleanly (`0`).
