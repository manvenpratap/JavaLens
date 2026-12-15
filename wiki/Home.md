# Welcome to the JavaLens Wiki

> **Mission**: Local-first Java 17+ AST static analysis, configurable archetype & stub classification, semantic diffing, and marker-guided safe code merging with zero third-party dependencies.

This wiki serves as the authoritative, engineering-grade documentation for **JavaLens**.

---

## 📚 Core Documentation

* 📐 **[Architecture & System Design](Architecture-and-System-Design)**: Native embedded Mermaid diagrams covering System Architecture, Workflow, Sequence, Data Flow, Pipeline Lifecycle, Configurable Archetype Rules, and REST/CLI interfaces.
* 🚀 **[Getting Started](Home#quick-start)**: Fast path for building, launching the Foundry Web Workbench or Terminal CLI, and running automated checks.

---

## ⚡ Key Highlights

1. **Zero External Dependencies**: Compiles cleanly on JDK 17+ using only built-in `jdk.compiler`, `jdk.httpserver`, and `java.desktop` modules.
2. **Configurable Archetypes, Mastercraft & STUBs**: Inspects BaNCS (`FETCH`, `MUTATE`, `TASK-OWN`, `TASK-COMMON`, `BATCH`, `DG-*`, `MSG-OBJECT`), Spring, and DDD patterns, configurable from `.conf`, CLI flags, or the live Web Settings editor.
3. **Foundry Web & Terminal Workbenches**: Pairs a responsive Obsidian/Vellum single-file SPA (with sortable container-adaptive tables) and a `NO_COLOR`-safe 256-color ANSI terminal wizard.
4. **Lazy Multi-Format Reporting**: Emits lightweight CSVs and plain-text audits in CLI runs while generating XLSX, JSON, HTML, Markdown, XML, and ZIP bundles on demand.

---

## Quick Start

```bash
# 1. Build javalens.jar (bundles index.html, javalens.conf, samples)
./build.sh

# 2. Launch Foundry Web GUI on http://localhost:8080
./run.sh -m server

# 3. Launch Foundry Interactive Terminal CLI
./run.sh -i

# 4. Run Automated Verification (builds JAR, tests CLI/merge/reports + archetype assertions)
./run_tests.sh
```
