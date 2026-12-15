#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
OUT_ZIP="${1:-$ROOT_DIR/dist/javalens-eclipse-project.zip}"

cd "$ROOT_DIR"

# Clean compile production (Java 17 bytecode) + test sources separately
rm -rf bin bin-test
./build.sh
mkdir -p bin-test
javac --release 17 -encoding UTF-8 -cp javalens.jar -d bin-test test/ArchetypeConfigCheck.java
java -ea -cp "javalens.jar:bin-test" ArchetypeConfigCheck

# Stage clean Eclipse project tree under top-level javalens/
STAGE_DIR="$(mktemp -d)"
trap 'rm -rf "$STAGE_DIR"' EXIT
PKG_DIR="$STAGE_DIR/javalens"
mkdir -p "$PKG_DIR"

ITEMS=(
  .project
  .classpath
  .settings
  .eclipse
  .gitignore
  src
  test
  bin
  bin-test
  javalens.jar
  index.html
  tooltip.js
  tooltip.css
  javalens.conf
  analyzer.properties
  build.sh
  build.bat
  run.sh
  run.bat
  test.sh
  test.bat
  run_tests.sh
  package_eclipse.sh
  pipeline.sh
  pipeline.config.json
  samples
  test_workspace
  tests
  docs
  wiki
  README.md
  PROJECT_CONTEXT.md
  PRODUCT.md
  DESIGN.md
  AGENTS.md
)

for item in "${ITEMS[@]}"; do
  [ -e "$ROOT_DIR/$item" ] && cp -R "$ROOT_DIR/$item" "$PKG_DIR/$item"
done

mkdir -p "$PKG_DIR/dist"
cp "$ROOT_DIR/index.html" "$PKG_DIR/dist/index.html"

# Scrub local OS/runtime artifacts from staged package
find "$PKG_DIR" -name ".DS_Store" -delete
rm -rf "$PKG_DIR/tests/screenshots" "$PKG_DIR/tests/__pycache__" "$PKG_DIR/.pytest_cache"

mkdir -p "$(dirname "$OUT_ZIP")"
rm -f "$OUT_ZIP"
(cd "$STAGE_DIR" && zip -qr "$OUT_ZIP" javalens)

echo "Created Eclipse project package: $OUT_ZIP ($(wc -c < "$OUT_ZIP" | tr -d ' ') bytes)"
