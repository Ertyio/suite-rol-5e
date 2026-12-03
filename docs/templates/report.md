---
spec: "000"
task: T00
agent: <implementer | test-writer | reviewer | researcher>
model: <model id>
branch: <branch>
status: done             # done | partial | blocked | failed
date: YYYY-MM-DD
---

# Report — Spec 000 / T00

> Hard limit: 60 lines. The orchestrator reads this instead of the transcript.

## Outcome

<1-3 lines: what was achieved vs the task's "Done when".>

## Changes

| File | Change |
|------|--------|

## Verification

| Command                     | Exit | Notes          |
|-----------------------------|------|----------------|
| scripts/test.sh core        | 0    | 42 passed      |

## Deviations from the brief

- None / <what and why>

## Agent-introduced assumptions

- None / <decisions not in the brief, for the orchestrator to confirm>

## Out-of-scope observations (NOT acted upon)

- <Bugs, smells or ideas noticed outside scope. The orchestrator decides.>

## Open questions / blockers

- …
