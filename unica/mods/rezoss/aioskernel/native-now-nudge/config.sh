# SPDX-License-Identifier: GPL-3.0-or-later
# API-capable Qwen backend is the only supported ROM variant; no Gemma APK is packaged.
if [[ "$TARGET_CODENAME" == "dm3q" ]]; then
    UNICA_ENABLE_NATIVE_NOW_NUDGE="${UNICA_ENABLE_NATIVE_NOW_NUDGE:-true}"
else
    UNICA_ENABLE_NATIVE_NOW_NUDGE="${UNICA_ENABLE_NATIVE_NOW_NUDGE:-false}"
fi

# Local generation only. Explicitly selected API providers are unaffected.
export UNICA_LOCAL_LLM_BACKEND="qwen"

export UNICA_ENABLE_NATIVE_NOW_NUDGE
