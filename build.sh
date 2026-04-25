#!/bin/bash
# ─────────────────────────────────────────────
# build.sh — Lost & Found Portal
# Usage: ./build.sh [clean|test|run]
# ─────────────────────────────────────────────

set -e
PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

echo "═══════════════════════════════════════════"
echo " Lost & Found Portal — Build Script"
echo "═══════════════════════════════════════════"
echo " Project: $PROJECT_ROOT"
echo ""

GOAL="${1:-run}"

case "$GOAL" in
  clean)
    echo "[1/1] Cleaning build artifacts..."
    mvn -f "$PROJECT_ROOT/pom.xml" clean
    echo "✅ Clean complete."
    ;;

  test)
    echo "[1/2] Compiling..."
    mvn -f "$PROJECT_ROOT/pom.xml" clean compile
    echo "[2/2] Running tests..."
    mvn -f "$PROJECT_ROOT/pom.xml" test
    echo "✅ All tests complete."
    ;;

  run)
    echo "[1/3] Compiling source..."
    mvn -f "$PROJECT_ROOT/pom.xml" clean compile -q

    if [ $? -ne 0 ]; then
      echo "❌ Compilation failed. Fix errors and retry."
      exit 1
    fi
    echo "✅ Compilation successful."

    echo "[2/3] Running unit tests..."
    mvn -f "$PROJECT_ROOT/pom.xml" test -q
    echo "✅ Tests passed."

    echo "[3/3] Launching application..."
    java -cp "$PROJECT_ROOT/target/classes:$PROJECT_ROOT/target/dependency/*" \
         com.lostfound.Application
    ;;

  package)
    echo "[1/2] Building fat JAR..."
    mvn -f "$PROJECT_ROOT/pom.xml" clean package -DskipTests
    JAR=$(ls "$PROJECT_ROOT"/target/*-runnable.jar 2>/dev/null | head -1)
    if [ -z "$JAR" ]; then
      echo "❌ JAR not found. Check Maven shade plugin config."
      exit 1
    fi
    echo "✅ JAR built: $JAR"
    echo "[2/2] Running JAR..."
    java -jar "$JAR"
    ;;

  *)
    echo "Usage: $0 [clean|test|run|package]"
    echo "  clean   — Remove build artifacts"
    echo "  test    — Compile and run unit tests"
    echo "  run     — Compile, test, and launch GUI (default)"
    echo "  package — Build runnable fat JAR and launch"
    exit 1
    ;;
esac
