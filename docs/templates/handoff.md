---
scope: <spec-dir | phase-name | general>
status: open             # open | consumed | superseded
from_session: <short description of the session that wrote it>
branch: <branch or "main">
worktree: <absolute path of the worktree used>
date: YYYY-MM-DD
consumed_by: null        # session that picked it up
---

# Handoff — <scope> — YYYY-MM-DD

> Read this, then the files in "Read first", before doing anything else.
> When you pick it up, set `status: consumed` and `consumed_by`.

## 1. Goal of the work stream

<1-3 lines: what this line of work is trying to achieve.>

## 2. Done in this session

- …

## 3. Current state

- Last commit / tag: <hash, cp/... tag>
- Uncommitted changes: <none | list>
- Tests / check-docs: <result of the scripts>

## 4. Decisions taken (and where they are recorded)

| Decision | Recorded in |
|----------|-------------|

## 5. Next steps (in order)

1. …

## 6. Open questions for the user

- …

## 7. Read first

- `CLAUDE.md`
- …

## 8. User preferences and working notes

- <How the user likes to work, observed in this session.>

## 9. Out of scope for the next session

- <What the next session must not start, to avoid stepping on parallel sessions.>
