#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-or-later
# Run the project checks by level. Contract: specs/001-scaffolding/plan.md §2.3.
#
# Usage:
#   scripts/test.sh                  fast level: gradle-check (`check` without the acceptance tests), web-check,
#                                    web-licences, claude-hooks, ci-scripts, spdx, docs
#   scripts/test.sh core             `check` of every :core:* project
#   scripts/test.sh <module path>    e.g. apps/api, adapters/persistence-sqlite, or `web`
#   scripts/test.sh acceptance [--tags <expr>]
#                                    Cucumber acceptance tests (:tests:acceptance:test); with --tags, only the
#                                    scenarios matching the Cucumber tag expression, e.g. '@T02 or @spec-014'
#   scripts/test.sh e2e [<file>...]  web build, backend distribution, Playwright; with files (relative to web/, e.g.
#                                    e2e/concepts.spec.ts), only those
#   scripts/test.sh mutation         PIT (Gradle `mutationTest`) and StrykerJS (`npm run mutation`)
#   scripts/test.sh all              fast + acceptance + e2e + mutation
#
# The acceptance tests are not in the fast level (process audit, 2026-12-11): they are a level of their own, run by
# a task for its own scenarios, by the orchestrator per batch of merges and before build-done, and by CI on every push.
#
# Output: one line per step, `PASS|FAIL|SKIP <step> (<seconds>s)`, then `OK` or `FAILED: <steps>`.
# Exit 0 only if no step failed. A step whose entry point does not exist yet prints SKIP, so later
# tasks add entry points (Gradle tasks, npm scripts, config files) without editing this script.
# Before the first web step, `npm ci` runs in web/ (step `web-deps`) when web/node_modules is missing
# or older than web/package-lock.json; it fails, and the web steps are skipped, unless the Node major
# matches .nvmrc. Up-to-date dependencies print no line.
set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT" || exit 2

LOG_DIR="$(mktemp -d)"
trap 'rm -rf "$LOG_DIR"' EXIT
FAILED=()

# --- step helpers -------------------------------------------------------------------------------

record() { # status step started
  printf '%s %s (%ss)\n' "$1" "$2" "$((SECONDS - $3))"
}

skip() { # step
  record SKIP "$1" "$SECONDS"
}

# run_step <step> <command...>: run, hide output unless the step fails.
run_step() {
  local step="$1"; shift
  local started=$SECONDS log="$LOG_DIR/${step//\//_}.log"
  if "$@" >"$log" 2>&1; then
    record PASS "$step" "$started"
  else
    record FAIL "$step" "$started"
    FAILED+=("$step")
    tail -n 40 "$log" | sed 's/^/    | /'
  fi
}

# True when the Gradle task path exists (checked with --dry-run, so nothing is executed).
gradle_task_exists() {
  local out
  out="$(./gradlew --console=plain -q --dry-run "$1" 2>&1)" && return 0
  grep -qE "not found in|Cannot locate tasks|Task '.*' not found" <<<"$out" && return 1
  return 0 # another error: let the real run report it
}

gradle_step() { # step task...
  local step="$1"; shift
  if gradle_task_exists "$1"; then
    run_step "$step" ./gradlew --console=plain "$@"
  else
    skip "$step"
  fi
}

# True when web/package.json defines the npm script.
npm_script_exists() {
  [[ -f web/package.json ]] && node -e \
    'process.exit(require("./web/package.json").scripts?.[process.argv[1]] ? 0 : 1)' "$1" 2>/dev/null
}

# web-deps: install web dependencies once per run when web/node_modules is missing or older than
# web/package-lock.json (npm writes node_modules/.package-lock.json on every install).
WEB_DEPS="" # "" = not checked yet, ok, failed

install_web_deps() {
  local expected found
  expected="$(tr -d 'v \r\n' < .nvmrc 2>/dev/null)"; expected="${expected%%.*}"
  found="$(node --version 2>/dev/null)"; found="${found#v}"; found="${found%%.*}"
  if [[ -z "$expected" || "$found" != "$expected" ]]; then
    echo "web-deps: Node major ${found:-none} found, ${expected:-unknown} expected (.nvmrc); use nvm," \
      "then rerun (web dependencies were not installed)"
    return 1
  fi
  npm --prefix web ci
}

ensure_web_deps() {
  [[ -n "$WEB_DEPS" ]] && { [[ "$WEB_DEPS" == ok ]]; return; }
  WEB_DEPS=ok
  [[ -f web/package-lock.json ]] || return 0
  [[ -f web/node_modules/.package-lock.json && \
     ! web/package-lock.json -nt web/node_modules/.package-lock.json ]] && return 0
  run_step web-deps install_web_deps
  [[ "${FAILED[*]:-}" == *web-deps* ]] && WEB_DEPS=failed
  [[ "$WEB_DEPS" == ok ]]
}

npm_step() { # step script [required-file [script args...]]
  local step="$1" script="$2" required="${3:-web/package.json}"
  shift $(( $# < 3 ? $# : 3 ))
  if [[ -f "$required" ]] && npm_script_exists "$script" && ensure_web_deps; then
    run_step "$step" npm --prefix web run --silent "$script" ${1:+--} "$@"
  else
    skip "$step"
  fi
}

# --- levels -------------------------------------------------------------------------------------

level_fast() {
  gradle_step gradle-check check -x :tests:acceptance:test
  npm_step web-check check
  npm_step web-licences licences web/licences.config.json
  if compgen -G ".claude/hooks/*.test.mjs" >/dev/null; then
    run_step claude-hooks node --test .claude/hooks/
  else
    skip claude-hooks
  fi
  run_step ci-scripts bash scripts/tests/ci-changes.test.sh
  run_step spdx scripts/check-spdx.sh
  run_step docs scripts/check-docs.sh
}

level_core() {
  local found=0 f dir
  for f in core/*/build.gradle.kts; do
    [[ -f "$f" ]] || continue
    found=1
    dir="$(dirname "$f")"
    gradle_step "$dir" ":${dir//\//:}:check"
  done
  (( found )) || skip core
}

level_module() { # path
  local path="${1%/}"
  if [[ "$path" == web ]]; then
    npm_step web check
  elif [[ -f "$path/build.gradle.kts" ]]; then
    gradle_step "$path" ":${path//\//:}:check"
  else
    echo "Unknown level or module path: $1" >&2
    echo "Levels: (none) core acceptance e2e mutation all, or a module path (apps/api, web, ...)" >&2
    exit 2
  fi
}

level_acceptance() { # [--tags <expr>]
  if [[ "${1:-}" == --tags ]]; then
    [[ -n "${2:-}" ]] || { echo "acceptance --tags needs a tag expression" >&2; exit 2; }
    gradle_step acceptance :tests:acceptance:test "-PacceptanceTags=$2"
  elif [[ -n "${1:-}" ]]; then
    echo "Unknown acceptance option: $1 (use --tags <expr>)" >&2
    exit 2
  else
    gradle_step acceptance :tests:acceptance:test
  fi
}

level_e2e() { # [<file>...] relative to web/
  npm_step web-build build web/playwright.config.ts
  if [[ -f web/playwright.config.ts ]]; then
    gradle_step api-dist :apps:api:installDist
  else
    skip api-dist
  fi
  npm_step web-e2e e2e web/playwright.config.ts "$@"
}

# ArcMutate key: when ARCMUTATE_LICENCE is set and no key file exists at the repository root, write it
# to the gitignored arcmutate-licence.txt (mode 600; never printed) so the tools find it as a file.
prepare_arcmutate_key() {
  [[ -n "${ARCMUTATE_LICENCE:-}" ]] || return 0
  [[ -s arcmutate-licence.txt || -s .arcmutate/licence.txt ]] && return 0
  ( umask 077; printf '%s\n' "$ARCMUTATE_LICENCE" >arcmutate-licence.txt ) || return 0
  chmod 600 arcmutate-licence.txt
}

level_mutation() {
  prepare_arcmutate_key
  gradle_step gradle-mutation mutationTest
  npm_step web-mutation mutation web/stryker.config.json
  # Report mode: say where the reports are (step output is hidden on success).
  local report
  for report in */build/reports/pitest/index.html */*/build/reports/pitest/index.html \
    web/reports/mutation/index.html; do
    [[ -f "$report" ]] && echo "  report: $report"
  done
}

# --- main ---------------------------------------------------------------------------------------

case "${1:-}" in
  "")         level_fast ;;
  core)       level_core ;;
  acceptance) level_acceptance "${@:2}" ;;
  e2e)        level_e2e "${@:2}" ;;
  mutation)   level_mutation ;;
  all)        level_fast; level_acceptance; level_e2e; level_mutation ;;
  -h|--help)  sed -n '3,26p' "$0" | sed 's/^# \{0,1\}//'; exit 0 ;;
  *)          level_module "$1" ;;
esac

if (( ${#FAILED[@]} > 0 )); then
  echo "FAILED: ${FAILED[*]}"
  exit 1
fi
echo OK
