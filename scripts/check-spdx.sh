#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-or-later
# Check that every source file carries "SPDX-License-Identifier: AGPL-3.0-or-later" within its
# first 5 lines (ADR-0008, NFR-004). Checks tracked and untracked (not ignored) files.
# Generated and vendored files are excluded. Exit 0 = ok, 1 = files without the header.
set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT" || exit 2

HEADER="SPDX-License-Identifier: AGPL-3.0-or-later"
missing=0
checked=0

while IFS= read -r f; do
  [[ -f "$f" ]] || continue
  case "$f" in
    gradlew | gradlew.bat | gradle/wrapper/* ) continue ;;                      # vendored by Gradle
    */node_modules/* | node_modules/* | */build/* | build/* | */dist/* ) continue ;;
    */.gradle/* | .gradle/* | */generated/* | */*.d.ts ) continue ;;            # generated
  esac
  checked=$((checked + 1))
  if ! head -n 5 "$f" | grep -qF "$HEADER"; then
    echo "MISSING  $f"
    missing=$((missing + 1))
  fi
done < <(git ls-files -co --exclude-standard -- \
  '*.kt' '*.kts' '*.ts' '*.tsx' '*.js' '*.mjs' '*.sh' '*.sq' '*.sqm' '*.css' \
  '*.html' '*.properties' '*.yml' '*.yaml' '.*ignore' '*/.*ignore')

if (( missing > 0 )); then
  echo "check-spdx: $missing file(s) without '$HEADER' (of $checked checked)"
  exit 1
fi
echo "check-spdx: ok ($checked files)"
