---
spec: "002"
status: approved         # draft | approved | superseded
---

# Plan — Spec 002 CI fast path for documentation-only branches

> The HOW. The spec is the WHAT. If writing this plan reveals a gap in the spec,
> fix the spec first.

## 1. Approach

A small Bash script decides `docs-only` or `full` from git alone; the `build` job of `ci.yml` runs it first and
gates its other steps on the result with step-level `if:` conditions. The job itself is never skipped, so the
required check `build` always reports (FR-006) and no behaviour of GitHub for skipped jobs is relied on.
Platform only: no Kotlin, web or domain code changes.

## 2. Components and contracts

| Component | Layer | New / changed | Public interface |
|-----------|-------|---------------|------------------|
| `scripts/ci-changes.sh` | scripts | new | `scripts/ci-changes.sh [--base <ref>] [--branch <name>] [<commit>]`. Defaults: `<commit>` = `HEAD`; `--branch` = current branch (`git symbolic-ref --short -q HEAD`, empty when detached); `--base` = `origin/main`. The default branch name is the base without its `origin/` prefix. Stdout: exactly one line, `docs-only` or `full`. Stderr: `base: <merge-base sha> (<base ref>)` and, for `full`, the reason (default branch / no changes / no merge base / up to 10 non-documentation paths). Exit 0 with a decision; 2 on wrong usage (unknown option, missing value). |
| Documentation paths | `ci-changes.sh` | new | one regular expression in the script: `^(docs/|specs/)`, `^[^/]+\.md$`, `^\.github/pull_request_template\.md$` |
| Changed paths | `ci-changes.sh` | new | `git diff --name-only --no-renames <merge-base> <commit>` (a rename is a deletion plus an addition, so both paths count) |
| `scripts/tests/ci-changes.test.sh` | scripts | new | Bash, self-contained: builds a temporary repository with a local bare `origin`, runs the cases of spec §6 and prints one line per case; exit 0 only if all pass. Uses `-c commit.gpgsign=false` and a local identity inside the temporary repository only. |
| `scripts/test.sh` | scripts | changed | fast level gains the step `ci-scripts` (`bash scripts/tests/ci-changes.test.sh`), before `spdx` |
| `.github/workflows/ci.yml`, job `build` | CI | changed | `actions/checkout` with `fetch-depth: 0`; step `changes` (id `changes`) runs the script with `--base "origin/$DEFAULT_BRANCH" --branch "$BRANCH"`, both passed through `env:` (never `${{ }}` inside `run:`, branch names are untrusted input), and writes `mode=<decision>` to `$GITHUB_OUTPUT`; new steps `Documentation checks` (`scripts/check-docs.sh`, `scripts/check-spdx.sh`) with `if: steps.changes.outputs.mode == 'docs-only'`; every existing step gets `if: steps.changes.outputs.mode == 'full'` (the upload keeps `failure()` as well). A failing `changes` step fails the job (red, never a silent fast path). Job and check names unchanged. |
| `CLAUDE.md` (Scripts) | docs | changed | one line for `scripts/ci-changes.sh` |

## 3. Data model

None.

## 4. Test strategy

| Level | Location | What it proves | Script |
|-------|----------|----------------|--------|
| Script test | `scripts/tests/ci-changes.test.sh` | FR-001-FR-003: docs-only, code, mixed, rename from code into `docs/`, deletion of a code file, root `.md`, `.md` in a subfolder, `.github/pull_request_template.md`, default branch, empty diff, missing base, wrong usage (exit 2) | `scripts/test.sh` (step `ci-scripts`) |
| CI, full path | this spec's own pushes (they change scripts and the workflow) | FR-005, FR-006 | GitHub Actions |
| CI, fast path | the spec's closing branch (spec status only), after the merge | FR-004, FR-006, NFR-001 (≤ 2 min, mergeable) | GitHub Actions |
| Fault injection | orchestrator | a code file added to a docs-only test branch makes the script print `full` | by hand |

## 5. Risks and mitigations

| Risk | Mitigation |
|------|------------|
| Code reaches `main` untested after a cancelled run | compare the whole branch with the merge base, never the previous push (spec §8) |
| Shallow clone: merge base unknown | `fetch-depth: 0`; a missing base gives `full` (FR-002) |
| Script injection through a branch name | branch and base passed as environment variables, quoted |
| A future test reads documentation (e.g. `check-docs.sh` rules) | `check-docs.sh` and `check-spdx.sh` run on the fast path; anything else is `full` |
| `fetch-depth: 0` slows the checkout | the repository is small; measured in the CI runs of this spec |

## 6. Out of scope (technical)

- No partial paths for other areas, no third-party path filter action, no change to `secrets` or `nightly.yml`.

## 7. Task breakdown guidance

One task (T01): the files are few and all depend on the script's contract. The closing verification of the fast
path is done by the orchestrator after the merge, not by a task.
