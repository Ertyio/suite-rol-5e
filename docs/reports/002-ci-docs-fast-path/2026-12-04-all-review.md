---
spec: "002"
task: all
reviewer_model: claude-opus-5-5
branch_reviewed: spec/002-ci-docs-fast-path (cp/002-ci-docs-fast-path/plan-approved..cp/002-ci-docs-fast-path/build-done)
verdict: approved
date: 2026-12-04
---

# Review — Spec 002 / all

> The reviewer sees: spec, plan, tasks, feature files and the diff. It does NOT
> see the implementer's report until after writing sections 1-3.

## 1. Spec conformance

| Requirement | Covered by scenario | Implemented | Notes |
|-------------|---------------------|-------------|-------|
| FR-001 | yes (script test) | yes | Merge base with `--base`, `--no-renames`, deletions counted. Probed in a scratch clone: paths with spaces and non-ASCII under `docs/` give `docs-only`. Quoted paths (`"`, newline) give `full`, which is the safe result. `x/docs/a.md` and `.github/CODEOWNERS.md` give `full`. |
| FR-002 | partly | yes | The empty-diff and missing-base cases are tested. The default-branch cases are tautological (F1). |
| FR-003 | no (stderr is discarded) | yes | Checked by hand: base line, reason, and a 10-path limit (15 code files gave 10 lines). Exit 2 on wrong usage is tested. |
| FR-004 | n/a (CI) | yes | `ci.yml:93-97`. Can only be proven after the merge with a documentation-only branch, so this is pending, not failed. |
| FR-005 | n/a (CI) | yes | Run 47242640840 on 5f66e2f: `Decide`=success (`full`, base 11235a1, 4 paths), `Documentation checks`=skipped, every old step ran, green in 4m23s. |
| FR-006 | n/a (CI) | yes | Job and check names `build`/`secrets` unchanged. The job has no new `if`. `secrets` and the nightly workflow are untouched. |
| NFR-001 | n/a | pending | Needs the post-merge documentation-only run. |
| NFR-002 | review | yes | No new action or dependency. `${{ }}` appears only in `env:` (`DEFAULT_BRANCH`, `BRANCH`), never inside `run:`. `permissions: contents: read` unchanged. |
| NFR-003 | partly | yes, with gaps | Bad commit, missing base and a failed diff all give `full`. Two fail-open edge cases remain (F2, F3), and neither can be reached today. |

## 2. Test quality

- [ ] Every scenario fails if the behaviour is removed: not all. Removing the default-branch check (`ci-changes.sh:48`) still gives OK, and so does removing the merge-base guard (`:55`, the diff guard catches it). Each of these fault injections made the expected case fail: dropping `specs/`, dropping `--no-renames`, dropping the empty-diff guard, loosening the root `.md` rule to any `.md`, and dropping the PR template.
- [x] The edge cases from spec §6 are tested (all 21 cases pass locally).
- [ ] Coverage thresholds: not applicable to Bash. I did not run `scripts/test.sh` (no Gradle or npm, by instruction).
- [x] No test was weakened, skipped or deleted.

## 3. Scope discipline

- [x] Only "Allowed files" were modified in 0a71565. The report (2f55d61) and the `tasks.md` status (5f66e2f) are process documents. The README needs no change: it does not describe the CI steps.
- [x] Nothing from "Out of scope" was implemented (`secrets`, nightly and the ruleset are untouched).
- [x] No new dependencies.

## 4. Findings

| # | Severity (blocker/major/minor) | File:line | Finding | Suggested fix |
|---|--------------------------------|-----------|---------|---------------|
| F1 | minor | scripts/tests/ci-changes.test.sh:78,80 | The `default-branch` cases pass without the default-branch rule: `main` against `origin/main` has an empty diff, so the result is `full` anyway. FR-002's first clause is not really tested. | Add a docs-only commit on local `main` that is not pushed to `origin`, then expect `full --branch main`. |
| F2 | minor | .github/workflows/ci.yml:88-91,99-138 | The old steps are gated on `mode == 'full'` (as the plan says). If the script ever printed a single unexpected word, neither path would run and `build` would be green with no checks. Not reachable with today's script. | In the step, reject anything other than `docs-only` or `full` (`case … *) exit 1`), or gate the full steps on `!= 'docs-only'`. |
| F3 | minor | scripts/ci-changes.sh:62 | `\|\| true` hides a `grep` error (exit 2). An empty `other` then becomes `docs-only`. The regex is constant, so this cannot happen today, but it is fail-open. | Treat only exit 1 as "no match", e.g. `other="$(grep …)" \|\| [[ $? == 1 ]] \|\| full "grep failed"`. |
| F4 | minor | scripts/tests/ci-changes.test.sh:39 | FR-003 stderr (the base line, the 10-path limit) is never asserted. | Add one case that captures stderr: check for `base:` and that 15 code files give at most 10 path lines. |

## 5. Cross-check with implementer report

- Its 21 cases and its `specs/` fault injection (3 FAIL) both match my runs exactly.
- It says the task branch gives `full` with 4 paths on stderr. The CI log of run 47242640840 agrees.
- It says `scripts/test.sh` exits 0 with 7 steps PASS. I did not re-check this (Gradle and npm not run). The green CI full path is indirect evidence.
- It says "README CI section not touched: outside Allowed files". That is accurate, but the real reason is that no change is needed: `README.md` does not describe the CI steps (spec §2 asks for a change only if it does).
- It lists "Deviations: none". I agree: the job-level `env` and the extra `failure() &&` condition fit plan §2.
- It does not mention F1-F4.

Checks not performed:
- `scripts/test.sh` (full fast level).
- The fast path in CI (FR-004, NFR-001). It is pending a post-merge documentation-only branch.
- Behaviour with git older than 2.28 (`init -b`). Local git is 2.34.1.

## Agent-introduced assumptions

- I classified F1-F4 as minor because none can be reached with today's script and the full CI path is green.
- Quoted git paths (`"`, newline, tab) giving `full` counts as acceptable fail-safe behaviour.
- The CI evidence for FR-005 is run 47242640840 only. I assumed its log reflects the tagged `build-done` commit 5f66e2f, which matches its `headSha`.
