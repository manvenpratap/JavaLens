# JavaLens — Precision AST Static Analysis, Archetype & Telemetry Engine

[![Java 17+](https://img.shields.io/badge/Java-17%2B-blue.svg)](https://openjdk.org/)
[![License](https://img.shields.io/badge/license-MIT-green.svg)](LICENSE)
[![Zero Dependencies](https://img.shields.io/badge/dependencies-zero-brightgreen.svg)]()
[![Architecture](https://img.shields.io/badge/architecture-stream--based-purple.svg)]()

**JavaLens** is a local-first, zero-external-dependency static analysis, archetype classification, semantic diff, and marker-guided codebase merge platform for **Java 17+** repositories. Powered directly by the OpenJDK **Java Compiler Tree API** (`com.sun.source.tree`), it pairs a **Foundry Obsidian & Drafting Vellum** single-file Web UI with a 256-color **Foundry Terminal CLI** and batch CSV/XLSX/ZIP reporting pipeline.

---

## Key Capabilities

* **Codebase AST Extraction**: Multi-threaded compilation-unit scanner extracting fields, modifiers, initializers, annotations, constructors, method signatures, parameter arity, throws clauses, and statement counts.
* **Configurable Archetypes, Mastercraft & STUB Detection**: Classifies BaNCS (`FETCH`, `MUTATE`, `TASK-OWN`, `TASK-COMMON`, `BATCH`, `PRE-BATCH`, `POST-BATCH`, `DG-SIMPLE`, `DG-PAGING`, `DG-CURSOR`, `DG-PAGE-CURS`, `DG-OP`, `CRUD`, `PERSISTENT`, `MSG-OBJECT`), Spring, and DDD presets plus custom rules (`PREFIX`, `REGEX`, `GLOB`, `STRUCTURAL`, `ANNOTATION`, `ANY`). Automatically flags **Mastercraft** generated code blocks/markers and empty/log-only **STUB** methods.
* **Policy-Guided Semantic Merge Engine**: Splices marked blocks (`// START_MERGE ... // END_MERGE`) between versions while applying per-archetype policies (`MARKER_MERGE`, `PRESERVE_EXISTING`, `CLEAN_OVERWRITE`, `ADD_IF_MISSING`, `SKIP`) and auditing byte/line deltas, primary keys, and mandatory attributes.
* **Unified Activity Report Pipeline**: Executes end-to-end **baseline scan -> feature scan -> semantic delta compare -> policy merge -> post-merge audit**, emitting lightweight CSVs first and generating XLSX, JSON, HTML, Markdown, XML, and ZIP bundles on demand.
* **Foundry Web GUI (`-m server`)**: Embedded HTTP server hosting `index.html` (`dist/index.html` parity) with a custom `3A` Framed Tile (`J>`) SVG identity, Light Vellum / Dark Obsidian modes (`meta[name="color-scheme"]`), `Object.groupBy()` package tree, accessible sortable & `@container`-responsive stacked tables, live diff inspector, live archetype/merger rule editor (`/api/archetypes`), and dockable execution stream.
* **Foundry Interactive CLI (`-i`) & Batch Mode**: 256-color copper/amber ANSI terminal workbench (`CliTheme`, `NO_COLOR`-safe) featuring `[J>]` header cards, grouped `--help`, shared progress bars, interactive `.conf`/archetype settings, `[S]` Web Server launch, and rounded Unicode preview tables.
* **Self-Contained Fat JAR**: `./build.sh` compiles modular sources into `javalens.jar` bundled with `index.html`, `README.md`, `javalens.conf`, `analyzer.properties`, and `samples/`.

---

## 🏛️ System Architecture & Compiled Archify Diagrams

JavaLens architecture, synthesis workflows, comparison sequences, data pipelines, and lifecycles are modeled and verified with [Archify](https://github.com/tt-a1i/archify):

* 📐 **System Architecture**: [Interactive HTML View](./docs/diagrams/architecture.html) | [Spec](./docs/diagrams/architecture.json)
* 🔄 **Synthesis Workflow**: [Interactive HTML View](./docs/diagrams/workflow.html) | [Spec](./docs/diagrams/workflow.json)
* ⚡ **Compare Sequence**: [Interactive HTML View](./docs/diagrams/sequence.html) | [Spec](./docs/diagrams/sequence.json)
* 🌊 **Data Flow Pipeline**: [Interactive HTML View](./docs/diagrams/dataflow.html) | [Spec](./docs/diagrams/dataflow.json)
* ⏱️ **Pipeline Lifecycle**: [Interactive HTML View](./docs/diagrams/lifecycle.html) | [Spec](./docs/diagrams/lifecycle.json)

For native Mermaid blueprints and repository context, see [**`PROJECT_CONTEXT.md`**](./PROJECT_CONTEXT.md) and [**`wiki/Architecture-and-System-Design.md`**](./wiki/Architecture-and-System-Design.md).

---

## Requirements

* **JDK 17 or higher** (OpenJDK, Eclipse Temurin, Amazon Corretto, or Oracle JDK).
* **Zero external libraries**: Built strictly on standard JDK modules (`jdk.compiler`, `java.desktop`, `jdk.httpserver`).

---

## Quick Start

### 1. Build the Self-Contained JAR
```bash
# macOS / Linux
./build.sh

# Windows
build.bat
```

### 2. Launch the Foundry Web Workbench (Recommended)
```bash
./run.sh -m server
```
Open **[http://localhost:8080](http://localhost:8080)** in your browser (uses Obsidian Dark by default and adapts to Vellum Light).

### 3. Launch the Interactive Terminal Workbench
```bash
./run.sh -i
# or press [S] inside the CLI menu to start the Web Server in-session
```
Set `NO_COLOR=1` in the environment to disable ANSI colors automatically for log piping.

### 4. Run Directly via CLI
```bash
# Unified 5-Stage Pipeline & Report
./run.sh --mode report --existing samples/v1 --generated samples/v2 --output-dir ./java_analysis_output

# Scan a codebase with BaNCS archetypes
./run.sh --mode analyze --source samples/v1 --archetype-preset bancs --output-dir ./java_analysis_output

# Compare two versions
./run.sh --mode compare --existing samples/v1 --generated samples/v2 --output-dir ./diff_report

# Marker-guided merge
./run.sh --mode merge --existing samples/v1 --generated samples/v2 --start-marker "// START_MERGE" --end-marker "// END_MERGE"
```

---

## Execution Modes & CLI Reference

| Flag | Long Flag | Description | Default |
| :--- | :--- | :--- | :--- |
| `-m` | `--mode` | Mode: `analyze`, `compare`, `merge`, `interactive`, `server`, `report` | `analyze` |
| `-i` | `--interactive` | Launch interactive Foundry terminal workbench | `false` |
| `-s` | `--source` | Source folder or file to scan (`analyze` mode) | `.` |
| `-e` / `-o` | `--existing` / `--old` | Baseline Java files folder/file (`compare`, `merge`, `report`) | `javalens.conf` |
| `-g` / `-n` | `--generated` / `--new` | Newly generated Java files folder/file | `javalens.conf` |
| | `--start-marker` | Boundary start marker for merge blocks | `// START_MERGE` |
| | `--end-marker` | Boundary end marker for merge blocks | `// END_MERGE` |
| `-d` | `--output-dir` | Base directory for run artifacts and CSV reports | `java_analysis_output` |
| `-t` | `--threads` | Parallel parser worker thread count | Available CPU cores |
| `-p` | `--port` | Embedded Web GUI port (`--mode server`) | `8080` |
| `-c` | `--config` | Path to `.conf` or properties file | `javalens.conf` |
| | `--archetype-preset` | Archetype preset (`bancs`, `spring`, `ddd`) | `bancs` |
| | `--archetype-rules` | Custom class/method archetype rules JSON or file path | Preset rules |
| | `--merger-rules` | Custom archetype merger policy JSON or file path | Preset policies |
| | `--pojo-accessors` | Classify `get*`/`set*`/`is*`/`has*` as `POJO` (`true`/`false`) | `true` |
| | `--pojo-patterns` | Comma-separated POJO wildcard patterns | `get*, set*, is*, has*, with*` |
| | `--save-config [path]` | Write current configuration to `.conf` file and exit | `javalens.conf` |
| `-h` | `--help` | Print colorized Foundry CLI help reference | — |

---

## Unified Activity Report Pipeline

The **Unified Activity Report** (`--mode report`) consolidates all engine steps into one automated workflow:

1. **Baseline Scan**: Parses attributes, methods, archetypes, and stubs in `--existing` (`v1`).
2. **Feature Scan**: Parses incoming files in `--generated` (`v2`).
3. **AST Comparison**: Writes `comparison_attributes.csv` and `comparison_methods.csv`.
4. **Policy-Guided Merge**: Splices marked blocks according to archetype merger policies (`merge_results.csv`).
5. **Re-Analysis & Classification**: Parses merged files and emits `javalens_report.csv` (`NEWLY_ADDED`, `ORIGINAL`, `MODIFIED_BY_MERGE`, `REMOVED`) plus plain-text `javalens_summary.txt`.

Secondary formats (**Excel `.xlsx`**, **JSON**, **HTML**, **Markdown**, **XML**, and **ZIP bundle**) are generated lazily on demand via the Web UI or `ReportGenerator`.

---

## Configuration & Archetype System (`javalens.conf`)

### Precedence Order
1. Explicit CLI flag (`-c <path>` / `--config <path>`)
2. Environment variable (`JAVALENS_CONF`)
3. Local `./javalens.conf`
4. Legacy `./analyzer.properties`
5. User home `~/.javalens.conf`
6. Bundled classpath `javalens.conf` inside `javalens.jar`

### Core Directives
```properties
mode=analyze
source.folder=samples/v1
existing.path=samples/v1
generated.path=samples/v2
output.dir=java_analysis_output
threads=12
server.port=8080

# Merge & Mastercraft Markers
merge.start_marker=// START_MERGE
merge.end_marker=// END_MERGE
mastercraft.start_marker=// START_MERGE
mastercraft.end_marker=// END_MERGE
analysis.mastercraftMarkers=Mastercraft,Auto-generated,@generated,CodeGen
analysis.detectLogOnlyStubs=true

# POJO & Archetypes
pojo.includeStandardAccessors=true
pojo.customPatterns=get*, set*, is*, has*, with*
archetypes.preset=bancs
archetypes.rulesJson=[...]
merger.rulesJson=[...]
```

---

## REST API Reference

| Endpoint | Method | Purpose |
| :--- | :--- | :--- |
| `/` / `/index.html` | `GET` | Serves single-file Foundry Web UI (`index.html`) |
| `/README.md` / `/readme` | `GET` | Serves repository documentation |
| `/java_report_data.js` | `GET` | Latest run payload for dashboard auto-load |
| `/api/config` | `GET` / `POST` | Reads or persists `.conf` settings |
| `/api/config/load` | `POST` | Loads an arbitrary `.conf` file from disk |
| `/api/config/download` | `GET` | Downloads active `javalens.conf` |
| `/api/archetypes` | `GET` / `POST` | Lists presets/rules/policies or updates runtime rules & markers |
| `/api/analyze` | `POST` | Executes AST scan with chunked log streaming |
| `/api/compare` | `POST` | Executes semantic v1/v2 comparison with streaming output |
| `/api/merge` | `POST` | Executes marker/policy merge with streaming output |
| `/api/generate-report` | `POST` | Runs the 5-stage Unified Report pipeline |
| `/api/report-csv` | `GET` | Downloads `javalens_report.csv` |
| `/api/report-download` | `GET` | Generates and downloads `?format=csv\|xlsx\|json\|html\|md\|xml\|zip` |
| `/api/file` | `GET` | Reads workspace source file for code inspection & diff panes |
| `/api/browse` | `POST` | Opens native OS file/directory picker dialog |

---

## Output CSV Formats

* **`java_attributes.csv`**: `file, package, class, attribute_name, attribute_type, modifiers, annotations, initializer`
* **`java_methods.csv`**: `file, package, class, method_name, return_type, modifiers, parameters, parameter_count, throws, annotations, kind, archetype_badge, archetype_label, archetype_category, archetype_color, merger_action, body_classification, is_stub, stub_reason, is_mastercraft, mastercraft_reason, statement_count`
* **`comparison_attributes.csv`**: `status, file, package, class, attribute_name, attribute_type_old, attribute_type_new, modifiers_old, modifiers_new, annotations_old, annotations_new, initializer_old, initializer_new`
* **`comparison_methods.csv`**: `status, file, package, class, method_name, return_type_old, return_type_new, modifiers_old, modifiers_new, parameters_old, parameters_new, throws_old, throws_new, annotations_old, annotations_new, kind_old, kind_new, archetype_badge, archetype_label, archetype_category, archetype_color, merger_action`
* **`merge_results.csv`**: `file, status, existing_size_bytes, merged_size_bytes, delta_bytes, existing_lines, merged_lines, delta_lines, type_changes, primary_key_changes, mandatory_changes, archetype_summary, modifications_detail, size_summary, message`
* **`javalens_report.csv`**: `file, package, class, member_type, member_name, type, modifiers, annotations, extra_info, in_old_version, in_new_version, in_merged_output, status, archetype_badge, archetype_category, merger_policy`

---

## Automated Verification & Pipeline

Run full verification (integration tests + `ArchetypeConfigCheck.java` + distribution parity):

```bash
# Full self-analyzing pipeline check and test run
./pipeline.sh doctor --check-only
./pipeline.sh test --summary

# Or run tests directly
./run_tests.sh          # Runs ./test.sh + ArchetypeConfigCheck
./run_tests.sh -m smoke # Runs build + ArchetypeConfigCheck assertions only
./test.sh               # 7-stage end-to-end CLI, XLSX/JSON/HTML, and .conf suite
```

---

## Project Structure

```
javalens/
├── src/com/javalens/
│   ├── JavaAnalyzer.java               # Main entrypoint, parallel AST analyze engine
│   ├── Config.java                     # CLI/conf parser, persistence, archetype sync, --help
│   ├── archetype/                      # ArchetypeClassifier, ArchetypePreset, ArchetypeRule, MergerRule
│   ├── cli/                            # CliTheme (Foundry ANSI UI) & InteractiveCli wizard
│   ├── engine/                         # CompareEngine, MergeEngine, ReportGenerator
│   ├── model/                          # JavaModel, AttributeModel, MethodModel
│   ├── parser/                         # ParserUtil (JDK Tree API & report payload writer)
│   └── web/                            # WebServer (HTTP APIs & chunked streaming)
├── test/
│   └── ArchetypeConfigCheck.java       # Assert-based archetype, Mastercraft, STUB & .conf tests
├── docs/diagrams/                      # Archify interactive HTML & JSON specs (5 core diagrams)
├── wiki/                               # Authoritative GitHub Wiki Markdown & native Mermaid pages
├── index.html                          # Foundry Obsidian/Vellum single-file SPA Web UI
├── dist/index.html                     # Distribution-synced HTML copy (via ./pipeline.sh package)
├── javalens.conf                       # Primary configuration & archetype rule definitions
├── pipeline.sh / pipeline.config.json  # Universal Pipeline runner & configuration
├── build.sh / build.bat                # JDK 17 compilation & javalens.jar packager
├── run.sh / run.bat                    # Launch wrappers
└── run_tests.sh / test.sh / test.bat   # Automated verification runners
```

---

## License

This project is open-source software licensed under the **MIT License**.
