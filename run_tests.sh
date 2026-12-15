#!/usr/bin/env bash
set -euo pipefail

if [ -d "/Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home/bin" ]; then
    export PATH="/Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home/bin:$PATH"
fi

# Fast smoke mode runs the unit/archetype assertion check only.
if [[ "${1:-}" == "-m" && "${2:-}" == "smoke" ]] || [[ "${1:-}" == *"smoke"* ]]; then
    ./build.sh >/dev/null
    mkdir -p bin-test
    javac -cp javalens.jar -d bin-test test/ArchetypeConfigCheck.java
    java -ea -cp "javalens.jar:bin-test" ArchetypeConfigCheck
    exit 0
fi

./test.sh
mkdir -p bin-test
javac -cp javalens.jar -d bin-test test/ArchetypeConfigCheck.java
java -ea -cp "javalens.jar:bin-test" ArchetypeConfigCheck
