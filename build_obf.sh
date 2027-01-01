#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

echo "=========================================================="
echo "     BUILD & OBFUSCATE ARMY2PROMAX (LINUX/MACOS BUILDER)"
echo "=========================================================="
echo "[*] Project dir: $SCRIPT_DIR"

if ! command -v javac >/dev/null 2>&1; then
  echo "[ERROR] javac not found in PATH! Please install JDK 17+."
  exit 1
fi

java -version 2>&1 | head -n 1

echo ""
echo "[STEP 1/2] Compiling build tools (PostProcessor, BuildAndObfuscate)..."
javac -encoding UTF-8 -cp "lib/asm-9.6.jar:lib/asm-tree-9.6.jar:tools/proguard.jar" -d tools tools/PostProcessor.java tools/BuildAndObfuscate.java

echo ""
echo "[STEP 2/2] Running Build, ProGuard Obfuscation, String Encryption & Anti-Decompile..."
java -cp "tools:lib/asm-9.6.jar:lib/asm-tree-9.6.jar:tools/proguard.jar" tools.BuildAndObfuscate

if [ ! -f "Army237Max_Release/Army237Max.jar" ]; then
  echo "[ERROR] Army237Max_Release/Army237Max.jar was not generated!"
  exit 1
fi

ls -lh Army237Max_Release/Army237Max.jar
echo "[OK] Army237Max_Release/Army237Max.jar ready!"
