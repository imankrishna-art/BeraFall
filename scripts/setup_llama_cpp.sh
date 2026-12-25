#!/usr/bin/env bash
set -euo pipefail

# Shallow-clones ggml-org/llama.cpp (including tools/mtmd for Qwen2.5-VL vision)
# into app/src/main/cpp/third_party/llama.cpp for ARM64 Android builds.
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TARGET="$ROOT/app/src/main/cpp/third_party/llama.cpp"

if [ -d "$TARGET/.git" ]; then
  echo "llama.cpp already exists at $TARGET"
  exit 0
fi

mkdir -p "$(dirname "$TARGET")"
git clone --depth 1 https://github.com/ggml-org/llama.cpp.git "$TARGET"
echo "Done! Build with: gradle assembleDebug -PBERAFALL_ENABLE_LLAMA=ON"
