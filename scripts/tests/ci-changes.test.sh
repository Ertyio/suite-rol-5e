#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-or-later
# Test of scripts/ci-changes.sh (spec 002 plan §4) on a temporary repository with a local bare
# `origin`. Prints one PASS/FAIL line per case; exit 0 only if every case passes.
set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
SCRIPT="$ROOT/scripts/ci-changes.sh"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
fails=0

git init -q --bare "$TMP/origin.git"
git init -q -b main "$TMP/repo"
cd "$TMP/repo" || exit 2
# Local identity and no signing, inside the temporary repository only.
git config user.email test@example.invalid
git config user.name test
git config commit.gpgsign false
git remote add origin "$TMP/origin.git"
mkdir -p docs src sub .github
echo a >README.md; echo a >docs/a.md; echo a >src/Main.kt; echo a >sub/n.md
git add -A; git commit -q -m base
git push -q origin main
git fetch -q origin

# change <branch> <command...>: new branch from main, run the command, commit everything.
change() {
  local b="$1"; shift
  git checkout -q main; git checkout -q -b "$b"
  "$@"
  git add -A; git commit -q --allow-empty -m "$b"
}

# expect <name> <expected> [script args...]
expect() {
  local name="$1" want="$2"; shift 2
  local out code
  out="$("$SCRIPT" "$@" 2>/dev/null)"; code=$?
  if [[ "$code" == 0 && "$out" == "$want" ]]; then echo "PASS $name"
  else echo "FAIL $name (exit $code, stdout '$out', wanted '$want')"; fails=$((fails + 1)); fi
}

expect_exit() { # name code args...
  local name="$1" want="$2"; shift 2
  "$SCRIPT" "$@" >/dev/null 2>&1; local code=$?
  if [[ "$code" == "$want" ]]; then echo "PASS $name"
  else echo "FAIL $name (exit $code, wanted $want)"; fails=$((fails + 1)); fi
}

change t-docs bash -c 'echo b >>docs/a.md; mkdir -p specs; echo s >specs/s.md; echo b >>README.md'
expect docs-only docs-only --branch t-docs t-docs

change t-code bash -c 'echo b >>src/Main.kt'
expect code full --branch t-code t-code

change t-mixed bash -c 'echo b >>docs/a.md; echo b >>src/Main.kt'
expect mixed full --branch t-mixed t-mixed

change t-rename git mv src/Main.kt docs/Main.kt
expect rename-code-into-docs full --branch t-rename t-rename

change t-delete git rm -q src/Main.kt
expect delete-code full --branch t-delete t-delete

change t-root-md bash -c 'echo x >CLAUDE.md'
expect root-md docs-only --branch t-root-md t-root-md

change t-sub-md bash -c 'echo b >>sub/n.md'
expect md-in-subfolder full --branch t-sub-md t-sub-md

change t-template bash -c 'echo x >.github/pull_request_template.md'
expect pr-template docs-only --branch t-template t-template

change t-workflow bash -c 'mkdir -p .github/workflows; echo x >.github/workflows/ci.yml'
expect workflow full --branch t-workflow t-workflow

# A docs-only commit on local main, not pushed: only the default-branch rule gives full.
git checkout -q main
echo b >>docs/a.md; git add -A; git commit -q -m "docs on main"
expect default-branch-unpushed-docs full --branch main main
git reset -q --hard origin/main
expect default-branch full --branch main main
git checkout -q main
expect default-branch-current full

change t-empty true
expect empty-diff full --branch t-empty t-empty

expect missing-base full --base origin/nope --branch t-docs t-docs
expect unknown-commit full --branch t-docs does-not-exist

# Default branch inferred from the current branch, and commit defaulting to HEAD.
git checkout -q t-docs
expect current-branch docs-only
git checkout -q t-code
expect current-branch-code full

# Detached HEAD without --branch: decided by the diff.
git checkout -q --detach t-docs
expect detached docs-only

expect_exit usage-unknown-option 2 --bogus
expect_exit usage-missing-value 2 --base
expect_exit usage-two-commits 2 a b

# Exactly one stdout line.
lines="$("$SCRIPT" --branch t-code t-code 2>/dev/null | wc -l)"
if [[ "$lines" == 1 ]]; then echo "PASS one-stdout-line"; else echo "FAIL one-stdout-line ($lines)"; fails=$((fails + 1)); fi

# FR-003 stderr: a base line, and at most 10 non-documentation paths.
change t-many bash -c 'mkdir -p many; for i in $(seq 1 15); do echo x >many/f$i.kt; done'
err="$("$SCRIPT" --branch t-many t-many 2>&1 >/dev/null)"
listed="$(grep -c '^  many/' <<<"$err" || true)"
if grep -q '^base: ' <<<"$err" && [[ "$listed" == 10 ]]; then echo "PASS stderr-base-and-path-limit"
else echo "FAIL stderr-base-and-path-limit (listed $listed)"; fails=$((fails + 1)); fi

if (( fails > 0 )); then echo "FAILED: $fails case(s)"; exit 1; fi
echo OK
