---
spec: "002"
status: in-progress      # draft | approved | in-progress | done
---

# Tasks — Spec 002 CI fast path for documentation-only branches

> Each task is a self-contained brief: a sub-agent receives ONLY this block plus
> the files it links. It must be executable without the orchestrator's context.

## T01 — Decide docs-only or full in CI

- **Branch / worktree:** `task/002-ci-docs-fast-path/01-ci-changes` (create with `scripts/branch.sh task 002-ci-docs-fast-path 01-ci-changes`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** —
- **Read first:** spec 002 (all), plan 002 §2, §4, §5; `.github/workflows/ci.yml`; `scripts/test.sh`; ADR-0012 point 3 (amended)
- **Scope:**
  - `scripts/ci-changes.sh` with the contract of plan §2 (SPDX header, `set -euo pipefail`, usage text on `-h`)
  - `scripts/tests/ci-changes.test.sh` with every case of plan §4, and the `ci-scripts` step in the fast level of `scripts/test.sh`
  - `ci.yml` job `build` as in plan §2; `CLAUDE.md` Scripts section: one line for the new script
- **Out of scope:**
  - Do not modify files outside "Allowed files". Do not add dependencies or third-party actions.
  - `secrets` job, `nightly.yml`, ruleset settings, the README status table.
- **Allowed files:**
  - `scripts/ci-changes.sh`, `scripts/tests/ci-changes.test.sh`, `scripts/test.sh`
  - `.github/workflows/ci.yml`, `CLAUDE.md`
- **Done when:**
  - [ ] `scripts/tests/ci-changes.test.sh` passes every case; breaking the documentation pattern (e.g. dropping `specs/`) makes it fail (restored afterwards)
  - [ ] `scripts/ci-changes.sh --base origin/main` on this task branch prints `full` (it changes scripts) with the paths on stderr
  - [ ] `scripts/test.sh` exits 0 and shows `PASS ci-scripts`; `scripts/check-docs.sh` exits 0
  - [ ] Report written with `scripts/new-doc.sh report 002-ci-docs-fast-path T01`
- **Status:** in-progress   <!-- todo | in-progress | review | done | blocked -->
