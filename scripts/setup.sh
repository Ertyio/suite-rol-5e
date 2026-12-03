#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-or-later
# Verify the toolchain and prepare the working copy. Idempotent (FR-001): a second run changes
# nothing. It checks tools, it does not install system software (TD-04).
#   - JDK: major version 21
#   - Node: major version from .nvmrc
#   - gitleaks: warning only
#   - Gradle wrapper, `npm ci` in web/ (if present), Playwright Chromium (if configured),
#     git hooks path (if .githooks/ exists)
# Exit 0 = ready; non-zero = a required tool is missing or has the wrong major version (FR-002).
set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT" || exit 2

JAVA_EXPECTED=21
errors=0

fail() { echo "ERROR  $*" >&2; errors=$((errors + 1)); }
warn() { echo "WARN   $*" >&2; }
info() { echo "OK     $*"; }

# --- JDK ----------------------------------------------------------------------------------------
if command -v java >/dev/null 2>&1; then
  java_full="$(java -version 2>&1 | sed -n '1s/.*"\(.*\)".*/\1/p')"
  java_major="${java_full%%.*}"
  [[ "$java_major" == 1 ]] && java_major="$(cut -d. -f2 <<<"$java_full")" # legacy 1.8 style
  if [[ "$java_major" == "$JAVA_EXPECTED" ]]; then
    info "java $java_full"
  else
    fail "java: found ${java_full:-unknown} (major ${java_major:-unknown}), expected major $JAVA_EXPECTED (Temurin, via SDKMAN)"
  fi
else
  fail "java: found none, expected major $JAVA_EXPECTED (Temurin, via SDKMAN)"
fi

# --- Node ---------------------------------------------------------------------------------------
node_expected="$(tr -d 'v \r\n' < .nvmrc 2>/dev/null)"
node_expected="${node_expected%%.*}"
if [[ -z "$node_expected" ]]; then
  fail ".nvmrc: missing or empty, cannot tell the expected Node major"
elif command -v node >/dev/null 2>&1; then
  node_full="$(node --version 2>/dev/null)"
  node_major="${node_full#v}"; node_major="${node_major%%.*}"
  if [[ "$node_major" == "$node_expected" ]]; then
    info "node $node_full"
  else
    fail "node: found ${node_full:-unknown}, expected major $node_expected (from .nvmrc; use nvm)"
  fi
else
  fail "node: found none, expected major $node_expected (from .nvmrc; use nvm)"
fi

if (( errors > 0 )); then
  echo "setup: $errors problem(s); nothing was installed" >&2
  exit 1
fi

# --- gitleaks (warning only) --------------------------------------------------------------------
if command -v gitleaks >/dev/null 2>&1; then
  info "gitleaks $(gitleaks version 2>/dev/null | head -n 1)"
else
  warn "gitleaks not found: the pre-commit secret scan will not run locally (CI still scans)"
fi

# --- Backend ------------------------------------------------------------------------------------
echo "Preparing Gradle..."
./gradlew --console=plain --version >/dev/null || { echo "ERROR  ./gradlew failed" >&2; exit 1; }
info "gradle wrapper"

# NFR-001: after setup, scripts/test.sh must work without network. Resolve (download) every resolvable
# configuration of every project and of the included build-logic: compile and runtime classpaths, the lint,
# coverage, PIT and plugin tool configurations. The init script only exists for this run.
RESOLVE_INIT="$(mktemp --suffix=.init.gradle.kts)"
trap 'rm -f "$RESOLVE_INIT"' EXIT
cat >"$RESOLVE_INIT" <<'INIT'
// SPDX-License-Identifier: AGPL-3.0-or-later
allprojects {
    tasks.register("resolveAllDependencies") {
        notCompatibleWithConfigurationCache("resolves configurations while the task runs")
        doLast {
            val unresolved = mutableListOf<String>()
            configurations.filter { it.isCanBeResolved }.forEach { configuration ->
                try {
                    configuration.resolve()
                } catch (e: Exception) {
                    unresolved += "${project.path} ${configuration.name}: ${e.message?.lineSequence()?.firstOrNull()}"
                }
            }
            if (unresolved.isNotEmpty()) throw GradleException("Unresolved configurations:\n" + unresolved.joinToString("\n"))
        }
    }
}
if (gradle.parent == null) {
    gradle.rootProject {
        tasks.named("resolveAllDependencies") {
            gradle.includedBuilds.forEach { dependsOn(it.task(":resolveAllDependencies")) }
        }
    }
}
INIT
./gradlew --console=plain --no-configuration-cache -I "$RESOLVE_INIT" resolveAllDependencies >/dev/null \
  || { echo "ERROR  could not resolve every Gradle configuration (re-run: ./gradlew -I <init script> resolveAllDependencies)" >&2; exit 1; }
# The licence check reads the POM of every dependency (an artifact resolution query), which resolving the
# configurations does not download. Running it caches them; it also downloads the toolchain if needed.
./gradlew --console=plain licenceCheck >/dev/null \
  || { echo "ERROR  ./gradlew licenceCheck failed while caching POMs" >&2; exit 1; }
info "gradle dependencies, POMs and toolchain cached (offline-ready)"

# --- Frontend -----------------------------------------------------------------------------------
if [[ -f web/package.json ]]; then
  echo "Installing web dependencies..."
  if [[ -f web/package-lock.json ]]; then
    npm --prefix web ci --no-audit --no-fund || { echo "ERROR  npm ci failed" >&2; exit 1; }
  else
    warn "web/package-lock.json missing: running npm install"
    npm --prefix web install --no-audit --no-fund || { echo "ERROR  npm install failed" >&2; exit 1; }
  fi
  info "web dependencies"
  if [[ -f web/playwright.config.ts ]]; then
    (cd web && npx --no-install playwright install chromium) \
      || { echo "ERROR  playwright install failed" >&2; exit 1; }
    info "playwright chromium"
  fi
fi

# --- Git hooks ----------------------------------------------------------------------------------
if [[ -d .githooks ]]; then
  git config core.hooksPath .githooks
  info "git hooks: core.hooksPath=.githooks"
fi

echo "setup: ready"
