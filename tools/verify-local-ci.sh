#!/usr/bin/env bash
# Git for Windows entry point; reuse the Windows-native acceptance implementation.
set -euo pipefail
if [[ $# -ne 1 || ! "$1" =~ ^[0-9a-fA-F]{40}$ ]]; then
    echo "Usage: bash tools/verify-local-ci.sh <full-expected-commit-sha>" >&2
    exit 2
fi
case "$(uname -s)" in
    MINGW*|MSYS*) ;;
    *) echo "This verification requires Git Bash on Windows." >&2; exit 2 ;;
esac
if ! command -v cygpath >/dev/null 2>&1; then
    echo "Git for Windows cygpath is required." >&2
    exit 2
fi
if ! command -v pwsh >/dev/null 2>&1; then
    echo "PowerShell 7 (pwsh) is required by the existing Windows native acceptance scripts." >&2
    exit 2
fi
script_dir="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)"
script_win="$(cygpath -aw "$script_dir/verify-local-ci.ps1")"
if [[ "${JAVA_HOME:-}" == /* ]]; then
    export JAVA_HOME="$(cygpath -aw "$JAVA_HOME")"
fi
# Pass the already-converted Windows path without MSYS argument conversion.
MSYS2_ARG_CONV_EXCL='*' exec pwsh -NoProfile -File "$script_win" -ExpectedCommit "$1"
