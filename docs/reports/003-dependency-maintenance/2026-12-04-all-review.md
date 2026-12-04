---
spec: "003"
task: all
reviewer_model: claude-opus-5-5
branch_reviewed: spec/003-dependency-maintenance (plan-approved..build-done = 022c6f5..2ba0454)
verdict: approved
date: 2026-12-04
---

# Review — Spec 003 / all

## 1. Spec conformance

| Requirement | Covered by scenario | Implemented | Notes |
|-------------|---------------------|-------------|-------|
| FR-001 | n/a (no .feature, spec §6) | yes | `buildEnvironment` of the root and the five subprojects: freemarker 2.3.35, jackson-core/databind 2.21.9, guava 33.7.2-jre, plexus-utils 4.0.3, log4j-api/core 2.25.6 in all five; root has none (spec §8). No plugin version changed. |
| FR-002 | n/a | yes | `ktlint` configuration in all five modules: logback-core/classic 1.3.16 -> 1.5.38; slf4j-api 2.0.17 is compatible. |
| FR-003 | n/a | yes | Declared once in `gradle/libs.versions.toml` (`*-patched`), each commented ("remove when … >= <spec minimum>"); `because(...)` in build-logic. |
| FR-004 | n/a | yes | `:apps:api` runtimeClasspath: no `(c)` lines, none of the constrained modules (logback 1.6.8). Byte-level diff against `main` not run by the reviewer. |
| FR-005 | n/a | yes | `tar@7`, `glob@13`, `minimatch@10` selectors kept: tar 8.1.2, glob 14.0.7, minimatch 11.0.10; minimatch 3.1.5 / 5.1.9 untouched (outside `>=7.0.0`); `npm ls --all` exit 0. |
| FR-006 | n/a | yes | Lock entries neither `dev` nor `devOptional`: 42 vs 42, 0 differences. |
| FR-007 | n/a | yes | T03 table: 50 alerts, 1 critical / 25 high / 21 medium / 3 low; every resolved version ≥ the spec §4 minimum. |
| NFR-001 | — | yes | No new coordinates; the lock only removes packages; `web-licences` PASS. |
| NFR-002/003 | — | partly verified | `scripts/test.sh` (fast) exit 0; `./gradlew openApiCheck` exit 0; `all`/`mutation`/CI not run by the reviewer. |

## 2. Test quality

- [x] No test added by design (plan §4); T01's fault injection reported, not re-run.
- [x] Edge cases: other minimatch major lines untouched; constraints only raise (no downgrade seen).
- [ ] Coverage thresholds: `test.sh coverage` not run; Kover runs in `gradle-check`, which passed.
- [x] No test weakened, skipped or deleted (no test files in the diff).

## 3. Scope discipline

- [x] Only allowed files changed; the fallback files (root `build.gradle.kts`/`settings.gradle.kts`) untouched.
- [x] Nothing out of scope: no plugin, runtime library, ESLint/TS, CI or Dependabot change; no new dependency.

## 4. Findings

| # | Severity | File:line | Finding | Suggested fix |
|---|----------|-----------|---------|---------------|
| 1 | minor | T02 report (Changes) | The 2.0.2 -> 3.0.3 package is `path-scurry` (glob 14), not a tar dependency; tar 8.1.2 has none. | Correct the wording. |
| 2 | minor | build-logic/build.gradle.kts:23-33 | `because` strings repeat the "brings X" versions of the catalog comments: two places to update on removal. FR-003 still met. | Optional: "spec 003, see libs.versions.toml". |
| 3 | info | build-logic/build.gradle.kts | `implementation` constraints also raise build-logic's compile and TestKit classpaths; consistent, no runtime effect. | None. |
| 4 | info | web/package-lock.json | tar 8.1.2 needs Node >= 22; the project requires Node >= 26. | None. |

## 5. Cross-check with implementer report

- T01 (`partial` in its worktree: pre-existing long-path `ConventionPluginsTest` failure, no `node_modules`); its
  evidence matches the reviewer's for all five projects, ktlint and runtimeClasspath. T03 reports `test.sh all` 0.
- T02 matches the diff except F1; production tree identical. T03 counts 44 non-dev entries, 42 when `devOptional`
  is also excluded: 0 differences either way. Live alert list not checked by the reviewer.

## Orchestrator resolution

- F1 fixed in the T02 report. F2 not applied (optional, no requirement broken; touching build code would need a
  new task). F3, F4: no action. `test.sh all` exit 0 on `2ba0454` (T03); CI is checked on the pull request.

## Agent-introduced assumptions

- `plan-approved` (022c6f5) treated as `main` for the "before" state: no diff under build-logic, gradle, apps,
  adapters or web. FR-006 checked on lock entries that are neither `dev` nor `devOptional`.
