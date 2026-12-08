#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-or-later
# Validate documentation rules. Exit 0 = ok, 1 = errors found.
set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
errors=0
err()  { echo "ERROR  $*"; errors=$((errors + 1)); }
warn() { echo "WARN   $*"; }
rel()  { echo "${1#$ROOT/}"; }

# introduction.md size
intro="$ROOT/docs/discussion/introduction.md"
if [[ -f "$intro" ]]; then
  lines=$(wc -l < "$intro")
  (( lines > 300 )) && err "$(rel "$intro") has $lines lines (max 300)"
  (( lines > 200 && lines <= 300 )) && warn "$(rel "$intro") has $lines lines (target < 200)"
else
  err "missing docs/discussion/introduction.md"
fi

# specs: required files and sections
for dir in "$ROOT"/specs/*/; do
  [[ -d "$dir" ]] || continue
  name="$(basename "$dir")"
  [[ "$name" =~ ^[0-9]{3}-[a-z0-9-]+$ ]] || err "spec dir not named NNN-slug: $name"
  for f in spec.md plan.md tasks.md; do [[ -f "$dir$f" ]] || err "$name: missing $f"; done
  [[ -f "${dir}spec.md" ]] && for h in "## 2. Scope" "## 3. Out of scope" "## 6. Acceptance"; do
    grep -qF "$h" "${dir}spec.md" || err "$name/spec.md: missing section '$h'"
  done
  # From spec 011 on (owner, 2026-12-08): the decisions table and the DM walkthrough, in decisions.md.
  if [[ "$name" =~ ^([0-9]{3})- ]] && (( 10#${BASH_REMATCH[1]} >= 11 )); then
    if [[ -f "${dir}decisions.md" ]]; then
      for h in "## Owner's decisions → requirements" "## DM walkthrough"; do
        grep -qF "$h" "${dir}decisions.md" || err "$name/decisions.md: missing section '$h'"
      done
    else
      err "$name: missing decisions.md"
    fi
  fi
done

# stories and ADRs: out-of-scope section
for f in "$ROOT"/docs/discussion/stories/US-*.md "$ROOT"/docs/discussion/adr/[0-9]*.md; do
  [[ -f "$f" ]] || continue
  grep -q "^## Fuera de alcance" "$f" || err "$(rel "$f"): missing '## Fuera de alcance'"
done

# reports: length limit
for f in "$ROOT"/docs/reports/*/*-report.md; do
  [[ -f "$f" ]] || continue
  lines=$(wc -l < "$f"); (( lines > 60 )) && err "$(rel "$f") has $lines lines (max 60)"
done

# feature files: Spanish Gherkin
while IFS= read -r f; do
  head -n 5 "$f" | grep -q "^# language: es" || err "$(rel "$f"): first lines must declare '# language: es'"
done < <(find "$ROOT/tests" \( -name build -o -name node_modules -o -name .gradle \) -prune -o -type f -name '*.feature' -print 2>/dev/null)

if (( errors > 0 )); then echo "check-docs: $errors error(s)"; exit 1; fi
echo "check-docs: ok"
