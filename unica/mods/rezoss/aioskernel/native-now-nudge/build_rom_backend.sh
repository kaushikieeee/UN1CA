#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Build the API-capable Qwen backend; Gemma is not a ROM build option.
set -euo pipefail
: "${SRC_DIR:?Source buildenv.sh dm3q first}"
OUTPUT=${1:?Usage: build_rom_backend.sh NEW_OUTPUT_APK}
[[ ! -e "$OUTPUT" ]] || { echo "Refusing existing output: $OUTPUT" >&2; exit 1; }
ROOT=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
case "${UNICA_LOCAL_LLM_BACKEND:-qwen}" in
    qwen) exec bash "$ROOT/build_qwen_backend.sh" "$OUTPUT" ;;
    *) echo "Only the non-Gemma Qwen backend is supported in ROM builds" >&2; exit 1 ;;
esac
