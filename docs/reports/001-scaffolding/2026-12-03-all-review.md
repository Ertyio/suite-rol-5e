---
spec: "001"
task: all
reviewer_model: claude-opus-5-5
branch_reviewed: spec/001-scaffolding (cp/001-scaffolding/plan-approved..build-done)
verdict: changes-requested
date: 2026-12-03
---
# Review — Spec 001 / all
## 1. Spec conformance
Evidence: review checkout `test.sh` 0, `test.sh all` 0, `check-docs.sh` 0. Clean clone: `setup.sh` twice 0, tree clean; `test.sh` run 1 FAIL (Gradle daemon OOM-killed), run 2 0. Faults injected only in that clone. CI run 47219425278 on 545e9e5: `build` and `secrets` green, gitleaks "no leaks found" (63c0b4f..545e9e5).
| Req | Covered by | Impl. | Notes |
|-----|------------|-------|-------|
| FR-001-004 | CI + review runs | yes | fake java 17 / node 24: exit 1, names found and expected; unknown level exits 2 |
| FR-005, FR-006 | 2 Cucumber scenarios | yes | each fails when the route / `installProblemDetails` is removed (injected) |
| FR-007, FR-008 | ConfigTest, ServerTest | yes | `ss`: listens on 127.0.0.1 only; data folder created |
| FR-009, FR-010 | Playwright (3), StaticWebTest | yes | deep link serves the app; `<title>` bypasses i18n (F8) |
| FR-011, FR-012 | OpenApiToolTest + `openApiCheck`; contract.fixture.ts | yes | edited contract: exit 1 naming file and `openApiUpdate`; dropped `@ts-expect-error`: TS2339 |
| FR-013 | SqliteDatabasesTest | partial | `migrate` branch never runs (F6) |
| FR-014 | Konsist + 5 fixtures | **no (in practice)** | rules correct, but Gradle does not re-run them when only production sources change (F1) |
| FR-015-017 | licence fixtures, guard.test.mjs, review run | yes | bad subject and staged `ghp_` token rejected; LICENSE and accepted ADR edits exit 2; Prettier hook formats |
| FR-018, FR-019 | CI, agent files | partial | push run green, nightly cannot be dispatched off `main` (F10); agent path limits are prompt-only (F11) |
| FR-020, FR-021 | review run; PR #2 | yes | proxy works; SIGTERM stops both; draft PR #2 open, `gh pr list` query returns it |
| NFR-001 | none | **no** | `setup.sh` does not resolve Gradle dependencies (F3) |
| NFR-002-006 | timings, pins, reports | yes / partial | fast level about 35 s (clone, run 2); app starts in 0.34 s; SPDX gaps and no wrapper checksum (F7) |
## 2. Test quality
- [ ] Every scenario fails if the behaviour is removed: yes for code changes, no for `.feature` edits or Konsist-scope changes (F1, F2); the version step is near-tautological (F5)
- [ ] Spec edge cases tested: config precedence, Problem Details, path traversal covered; migration path missing (F6)
- [x] Coverage thresholds: N/A in M0 (spec §3)
- [x] No test weakened, skipped or deleted (only placeholders replaced; no `skip`/`only`/`@Disabled`)
## 3. Scope discipline
- [x] Only allowed files: all sub-agent excursions were reported or approved (T01 SPDX line in 4 scripts, T06 `build-logic/build.gradle.kts`, T08 `web/src/app/*` approved by the orchestrator); every other excursion is an orchestrator commit (plan §7)
- [x] Nothing out of scope: no `core`/`features` modules, thresholds, packaging or Dev Container
- [x] Dependencies: licences named in T01/T07/T09/T10, both licence gates pass; ArcMutate (proprietary, key-gated, CI-only) still needs the owner's ADR-0008 confirmation (T10)
## 4. Findings
| # | Sev | File:line | Finding | Suggested fix |
|---|-----|-----------|---------|---------------|
| F1 | blocker | tests/architecture/build.gradle.kts:13 | Scanned `src/main` dirs and fixtures are not task inputs: adding `rest/utils/Bad.kt` that imports `java.sql` gave `:tests:architecture:test` FROM-CACHE and `test.sh` exit 0. CI restores the same cache (gradle-check took 3 s) | declare `inputs.files(fileTree(rootDir){include("{core,features,adapters,apps}/**/src/main/**")})` + fixtures (RELATIVE); re-run the injection |
| F2 | blocker | build-logic/src/main/kotlin/suite.acceptance-tests.gradle.kts:10 | `features/` is not a test input: editing `system-info.feature` gave FROM-CACHE PASS, which breaks the "the `.feature` changes first" flow | `tasks.test { inputs.dir("features") }` (RELATIVE) |
| F3 | major | scripts/setup.sh:68 | Only runs `./gradlew --version`: dependencies, POMs (licence check, see T09) and toolchain download on the first `test.sh` (inferred) | resolve every configuration in `setup.sh`; prove with `test.sh` using `--offline` |
| F4 | minor | gradle.properties:6 | Cold `check` on 7.7 GB WSL: daemon OOM-killed (dmesg; T05/T06 also saw it) | cap `org.gradle.workers.max`, test and TestKit heaps |
| F5 | minor | tests/acceptance/src/test/kotlin/…/ServerWorld.kt:37 | Server is given `loadAppInfo()` and the step compares against the same value | compare with the `gradle.properties` version |
| F6 | minor | adapters/persistence-sqlite/src/main/kotlin/…/SqliteDatabases.kt:32 | `migrate` path untested; a database newer than the app is accepted silently | test with a fake 2-version schema; fail when `current > version` |
| F7 | minor | web/index.html:1; gradle/wrapper/gradle-wrapper.properties | No SPDX header in index.html, `junit-platform.properties` or `web/.prettierignore` (`check-spdx.sh` skips html/properties/yml); the wrapper has no `distributionSha256Sum` (NFR-006) | add the headers and extend the patterns; add the checksum |
| F8 | minor | web/index.html:6 | `<title>` hard-coded (TD-14); no lint rule against literal JSX (an injected literal passed Vitest and ESLint) | title from i18n; `react/jsx-no-literals` |
| F9 | minor | web/e2e/system-info.spec.ts:6 | Cites "La página de inicio…" as a scenario of system-info.feature; no such scenario exists | add the scenario, or fix the citation and spec §6 |
| F10 | minor | .github/workflows/nightly.yml:10 | Not dispatchable until on `main`, so §6 FR-018 is unmet; local `test.sh mutation` is green | owner accepts; dispatch right after the merge |
| F11 | minor | .claude/agents/*.md | FR-019 path limits and reviewer read-only are prompts only; the guard ignores Bash | amend FR-019 wording, or enforce with a path hook |
| F12 | minor | .githooks/pre-commit:65,79 | Prettier checks the working tree, not the index; ktlint runs project-wide | check the `git show :file` copy; run ktlint per module |
| F13 | minor | build-logic/src/main/kotlin/suite.mutation.gradle.kts:41 | `failWhenNoMutations` breaks `mutationTest` for a domain module with no code; the ArcMutate key lookup (env var / `.arcmutate/`) is untested | skip pitest without main sources; verify when the key arrives |
| F14 | minor | web/scripts/licences.mjs:138; build-logic/src/main/kotlin/…/licences/LicenceRules.kt:78 | Prints "fails as expected" before the outcome is checked; several POM licences are treated as OR (permissive) | print after the comparison; owner confirms OR, or require all |
| F15 | minor | .github/workflows/ci.yml:93,105 | Calls `node`/`npx` directly; ADR-0012 §3 allows only repository scripts | wrap in a script, or record the exception |
| F16 | minor | web/package-lock.json | npm audit: 0 runtime; 18 dev-only (17 moderate, 1 high: `tar` via license-checker) | owner triage: accept as dev-only, or bump |
## 5. Cross-check with implementer reports
- T05/T06 say the scenarios and rules fail when behaviour is removed; that holds only when the classpath changes, and neither report saw F1/F2.
- T06 lists a `java.util.UUID` exception and `…persistence.sqlite`; T09 "18 exceptions"; T13 "range by creation date": all superseded (00fa812, 1398b38, C01, 3372a7c); the code is correct.
- T07 "all texts from es.json": not `<title>` (F8). T08 cites a scenario that does not exist (F9). T11 SIGINT exit 130: could not reproduce here; SIGTERM confirmed. Orchestrator items: ESLint 9 / TS 5.9 pins accepted (C04), no finding; the others kept as minor (F8, F10-F14).
## Agent-introduced assumptions
- The severity scale and the blocker bar (a gate that passes silently) are mine; F3 is inferred from code, not run with an empty `GRADLE_USER_HOME`.
Not performed: dev.sh Ctrl+C in a TTY; offline run from an empty Gradle home; ArcMutate with a key; nightly dispatch; a real second `branch.sh pr`; actionlint.
