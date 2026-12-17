# JavaLens — Project Context & System Architecture

**Last Updated:** 2026-12-18 04:24:22

> **Precision AST Static Analysis, Archetype Classification & Merge Telemetry Engine**  
> High-performance zero-external-dependency codebase intelligence workbench powered by the standard JDK Java Compiler Tree API (`com.sun.source.tree`), pairing a **Foundry Obsidian / Drafting Vellum** single-file Web UI with a 256-color **Foundry CLI**.

---

## 🏛️ System Architecture

Interactive Archify HTML: [`docs/diagrams/architecture.html`](./docs/diagrams/architecture.html)  
Specification: [`docs/diagrams/architecture.json`](./docs/diagrams/architecture.json)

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

---

## 🔄 Codebase Synthesis & Merge Workflow

Interactive Archify HTML: [`docs/diagrams/workflow.html`](./docs/diagrams/workflow.html)  
Specification: [`docs/diagrams/workflow.json`](./docs/diagrams/workflow.json)

```mermaid
flowchart LR
    A["1. Source & .conf\n(v1/v2 & Rules)"] --> B["2. Compiler AST\n(com.sun.source.tree)"]
    B --> C["3. Archetype & Stubs\n(Mastercraft, DG & POJO)"]
    C --> D["4. Delta Classifier\n(Added, Modified, Removed)"]
    D --> E["5. Policy Merger\n(Marker Splice & Preserve)"]
    E --> F["6. Unified Reports\n(CSV + On-Demand Exports)"]
```

---

## ⚡ Semantic Comparison & Report Sequence

Interactive Archify HTML: [`docs/diagrams/sequence.html`](./docs/diagrams/sequence.html)  
Specification: [`docs/diagrams/sequence.json`](./docs/diagrams/sequence.json)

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

---

## 🌊 AST Synthesis Data Flow Pipeline

Interactive Archify HTML: [`docs/diagrams/dataflow.html`](./docs/diagrams/dataflow.html)  
Specification: [`docs/diagrams/dataflow.json`](./docs/diagrams/dataflow.json)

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

---

## ⏱️ Analysis & Merge Pipeline Lifecycle

Interactive Archify HTML: [`docs/diagrams/lifecycle.html`](./docs/diagrams/lifecycle.html)  
Specification: [`docs/diagrams/lifecycle.json`](./docs/diagrams/lifecycle.json)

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

---

## Implemented Capabilities (Current Status)
- **JDK 17 Compiler Tree Core**: Multi-threaded `.java` parsing extracting attributes, constructors, methods, annotations, throws, and signature hashes (`JavaAnalyzer`, `ParserUtil`).
- **Configurable Archetype, Mastercraft & STUB Engine**: BaNCS, Spring, and DDD presets plus runtime-editable JSON rules (`ArchetypeClassifier`, `ArchetypeRule`, `MergerRule`), 4 Data Getter subtypes (`DG-SIMPLE`, `DG-PAGING`, `DG-CURSOR`, `DG-PAGE-CURS`), Mastercraft boundary markers, and boilerplate/log-only STUB flagging.
- **Foundry Web UI (`index.html` / `dist/index.html`)**: Light Vellum & Dark Obsidian parity (`meta[name="color-scheme"]`), custom `3A` Framed Tile SVG logo & favicon, `Object.groupBy` package explorer, sortable accessible tables (`commandfor="--sort"` + fallback), `@container (width < 36rem)` stacked mobile cards, side-by-side semantic diff viewer, and lazy multi-format report downloads.
- **Foundry Terminal CLI (`CliTheme`, `InteractiveCli`)**: 256-color copper/amber ANSI theme respecting `NO_COLOR`, aligned Unicode summary cards and tables, shared progress bars, interactive `.conf` + archetype settings menu, and `[S]` Web Server quick-launch.
- **Verification & Packaging**: `./build.sh` fat JAR (`javalens.jar`), `./test.sh` 7-stage CLI/merge/report integration suite, `test/ArchetypeConfigCheck.java` assertions, and `./pipeline.sh` health & distribution parity automation.
