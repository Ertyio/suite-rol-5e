---
spec: "001"
task: all                # or "all" for a spec-level review
reviewer_model: claude-opus-5-5
branch_reviewed: spec/001-scaffolding (cp/001-scaffolding/build-done..5f3ce76)
verdict: approved   # approved | changes-requested | rejected
date: 2026-12-04
---

# Review — Spec 001 / all

> Targeted re-check of the findings F1-F16 of `2026-12-03-all-review.md` after T15 (review fixes) and T16 (owner
> decisions R01-R08). Done by the orchestrator (not an independent read-only reviewer), with the scripts and fault
> injection on the task branches before merging them. Sections 1-3 cover only what changed since `build-done`.

## 1. Spec conformance

| Requirement | Covered by scenario | Implemented | Notes |
|-------------|---------------------|-------------|-------|
| FR-009, FR-010 | `@ui` scenario, Playwright; `documentTitle.test.ts` | yes | title from the catalog; a literal `Hola` in `NotFoundPage.tsx` fails `test.sh web` (exit 1, `react/jsx-no-literals`) |
| FR-013 | SqliteDatabasesTest | partial | F6 (migration path, database newer than the app) moved to M1a (owner R01) |
| FR-014 | Konsist + fixtures | yes | untracked `rest/utils/Bad.kt` importing `java.sql`: `test.sh tests/architecture` exit 1; removed: exit 0 |
| FR-017, FR-019 | `guard.test.mjs` (34 hook tests) | yes | real repo: T16 worktree file outside its allowed files, its `tasks.md` and `LICENSE` exit 2; allowed glob, own report, session worktree, main checkout and scratchpad exit 0; about 30 ms per call |
| FR-018 | CI push run | yes / after merge | push run on `5f3ce76` uses `scripts/install-browser-deps.sh`; nightly dispatch on `main` after the merge (owner R04) |
| NFR-001 | `setup.sh` | yes (agent evidence) | T15 proved `test.sh all` inside `unshare -rn` with a Gradle home filled only by `setup.sh`; not repeated by me |

## 2. Test quality

- [x] Every scenario fails if the behaviour is removed: `.feature` step edited (`... XYZZY`) gives UndefinedStepException, `test.sh acceptance` exit 1 (F2); the version step compares with `gradle.properties` (F5)
- [x] Edge cases from the spec are tested (F6 deferred by the owner)
- [x] Coverage thresholds met: N/A in M0 (spec §3)
- [x] No test was weakened, skipped or deleted; the `@ui` scenario is filtered out of Cucumber by tag (reported as skipped) and run by Playwright

## 3. Scope discipline

- [x] Only "Allowed files" were modified (T15 diff checked in session 3; T16: 22 files, all in its list)
- [x] Nothing from "Out of scope" was implemented
- [x] No new dependencies without an ADR: `eslint-plugin-react` 7.37.5 (MIT, dev only), approved by the owner (R02); `npm audit` unchanged at 16 dev-only advisories, 0 production

## 4. Findings

| # | Severity (blocker/major/minor) | File:line | Finding | Suggested fix |
|---|--------------------------------|-----------|---------|---------------|
| F1, F2 | closed | — | fixed in T15; both injections fail the suite | — |
| F3, F4, F5, F7, F12-F14, F16 | closed | — | fixed in T15 (C06 for F16); checksum, worker cap, 512m test heap, SPDX check exit 0 | — |
| F6 | deferred | — | owner R01: first spec of M1a | — |
| F8, F9, F11, F14 (OR), F15 | closed | — | fixed in T16 (R02, R03, R05, R06, R07) | — |
| F10 | closed after merge | `.github/workflows/nightly.yml` | dispatched on `main` after the merge (R04): run 47237999902 green, plain PIT, `mutation-reports` uploaded | — |
| N1 | minor | `.claude/hooks/guard.mjs` | the task-scope rule sees only the edit tools; a sub-agent can still write with Bash or edit the main checkout | keep the orchestrator's verification; revisit in M1a if it happens |
| N2 | minor | `scripts/setup.sh` | an empty Gradle home needs about 1.3 GB and several minutes; TestKit builds do not get `--offline` | none for M0 |

## 5. Cross-check with implementer report

T16 reported `scripts/test.sh all` exit 1 (Gradle daemon lost to memory) and did not capture the exit code of the
literal-text injection. I re-ran both: `test.sh all` 11/11 PASS (exit 0) after stopping two orphan daemons of an
earlier session, and the injection exits 1. T16 states it never accessed a real ArcMutate key file; its worktree had
none at the end (checked). No other discrepancy.

## Agent-introduced assumptions

- Re-check by the orchestrator instead of a second Opus reviewer (handoff option); the verdict is mine.
- F10 counts as satisfied once the nightly dispatch on `main` is green; if it fails, a fix follows on a new branch.
