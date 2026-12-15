# Product Specification

## Platform
JVM Web Workbench & CLI (`JDK 17+` HTTP server + single-file `index.html` UI + CLI batch modes)

## Users
Enterprise Java engineers (including TCS BaNCS / Mastercraft codebases), AST reviewers, and migration engineers analyzing legacy vs. generated Java services.

## Product Purpose
Local-first Java AST static analysis, structural archetype classification (including Mastercraft markers and STUB detection), v1 vs. v2 semantic comparison, marker-guided code merging, and deterministic CSV/XLSX/JSON/HTML telemetry reporting.

## Operating Context
- **Web Workbench**: Local server (`./run.sh -m server`, port `8080`) serving `index.html` for interactive directory browsing, live diff/merge execution, configurable archetype/marker rules (`javalens.conf`), and telemetry exploration.
- **CLI & Automation**: Batch `./run.sh --mode analyze|compare|merge|report` pipelines with configurable threads, markers, and archetype presets.
