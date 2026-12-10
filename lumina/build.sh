#!/usr/bin/env bash
# Builds the mod jar (build/libs/) and the stand-alone packs (build/packs/).
# Validates the GLSL first when glslangValidator is installed.
set -euo pipefail
cd "$(dirname "$0")"
if command -v glslangValidator >/dev/null; then ./gradlew validateShaders; else echo "(glslangValidator not installed - skipping GLSL check)"; fi
./gradlew build
ls -lh build/libs build/packs
