---
spec: "001"
status: draft            # draft | approved | in-progress | done
---

# Tasks — Spec 001 <Name>

> Each task is a self-contained brief: a sub-agent receives ONLY this block plus
> the files it links. It must be executable without the orchestrator's context.

## T01 — <imperative title>

- **Branch / worktree:** `task/001-scaffolding/01-<task-slug>` (create with `scripts/branch.sh task 001-scaffolding 01-<task-slug>`)
- **Agent / model tier:** implementer · low-cost
- **Depends on:** —
- **Read first:** spec §2-§4, plan §2, `<feature file>`
- **Scope:**
  - …
- **Out of scope:**
  - Do not modify files outside "Allowed files".
  - Do not add dependencies.
  - …
- **Allowed files:**
  - `src/...`
  - `tests/core/...`
- **Done when:**
  - [ ] `scripts/test.sh core` exits 0
  - [ ] Scenarios tagged `@T01` pass
  - [ ] Report written with `scripts/new-doc.sh report 001-scaffolding T01`
- **Status:** todo   <!-- todo | in-progress | review | done | blocked -->

## T02 — …
