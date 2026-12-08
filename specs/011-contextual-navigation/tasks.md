---
spec: "011"
status: draft            # draft | approved | in-progress | done
---

# Tasks — Spec 011 <Name>

> Each task is a self-contained brief: a sub-agent receives ONLY this block plus
> the files it links. It must be executable without the orchestrator's context.

## T01 — <imperative title>

- **Branch / worktree:** `task/011-contextual-navigation/01-<task-slug>` (create with `scripts/branch.sh task 011-contextual-navigation 01-<task-slug>`)
- **Agent / model tier:** implementer · low-cost
- **Depends on:** —
- **Read first:** spec §2-§4, plan §2, `<feature file>`
- **Scope:**
  - …
- **Out of scope:**
  - Do not modify files outside "Allowed files".
  - Do not add dependencies.
  - …
- **Allowed files:**   <!-- enforced by .claude/hooks/guard.mjs: every backtick span in this item is a pattern relative to the
       repository root; * = within one path segment, ** = any depth, {a,b} = alternatives, trailing / = whole folder;
       the task report docs/reports/<scope>/*-T<nn>-report.md is always allowed; use no other backticks in this item -->
  - `src/...`
  - `tests/core/...`
  - `tests/acceptance/features/<area>/<file>.feature`   <!-- every feature file holding this task's @T<nn> scenarios,
       so the task may remove their @pending tag -->
- **Done when:**
  - [ ] `scripts/test.sh core` exits 0
  - [ ] Scenarios tagged `@T01` pass
  - [ ] Report written with `scripts/new-doc.sh report 011-contextual-navigation T01`
- **Status:** todo   <!-- todo | in-progress | review | done | blocked -->

## T02 — …
