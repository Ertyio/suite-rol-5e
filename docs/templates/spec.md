---
id: "000"
slug: <slug>
status: draft            # draft | approved | in-progress | implemented | superseded
stories: []              # [US-001, US-004]
adrs: []                 # [ADR-0002]
branch: spec/000-<slug>
owner_session: <session name>
approved_by: null        # human approval is required before status: approved
---

# Spec 000 — <Name>

## 1. Problem

<What user problem this solves, in 3-6 lines. Link the stories instead of repeating them.>

### Owner's decisions → requirements

> Every owner answer that shaped this spec (question docs, chat), quoted literally, with the FRs that fulfil it. An
> option text written by the agent is not, by itself, a decision about the mechanism: check it against the goal the
> owner stated. When two answers imply different mechanisms (for example "a basic category" and "a button under the
> label"), do not choose: list the clash in §9 "Open questions".

| Source and answer (quoted) | FR(s) |
|----------------------------|-------|
| <doc NN, R01-A: "…"> | FR-001 |

### DM walkthrough

> 2-4 concrete cases taken from the owner's answers and examples, told screen by screen in plain words: what the game
> master opens, picks, writes and sees, with the UI texts in Spanish. The owner reviews this before the FRs. Each case
> becomes a `@ui` scenario (§6), and every step must be possible with the FRs as written.

1. <"Elira es miembro del Gremio y su maestra": opens "Nueva relación", picks …, writes …, saves, sees …>

## 2. Scope

- <Capability that MUST exist when this spec is implemented.>

### Principles check (introduction.md, Niveles de valor)

Answer each question; every "yes" needs a justification here.

| Question | Answer |
|----------|--------|
| Does it force classifying anything during the session? | no |
| Does it pass knowledge on through group membership or a relation? | no |
| Does it rewrite anything already communicated to a character? | no |
| Does it need AI to be useful? | no |
| Does it expose the game master's current sheets to a player? | no |
| Does it make anyone write the same thing twice? | no |

## 3. Out of scope

- <Things explicitly NOT done here, even if they look related or easy.>
- <Future work goes here with a pointer, not into the code.>

## 4. Functional requirements

| ID     | Requirement (EARS style: "When <trigger>, the system shall <response>") | Story  |
|--------|--------------------------------------------------------------------------|--------|
| FR-001 |                                                                          | US-000 |

## 5. Non-functional requirements

| ID      | Requirement (measurable)               |
|---------|----------------------------------------|
| NFR-001 | e.g. works fully offline               |

## 6. Acceptance

Executable scenarios (source of truth for "done"):

- `tests/acceptance/features/<area>/<file>.feature` — tags `@spec-000`

| Requirement | Scenario(s)               |
|-------------|---------------------------|
| FR-001      | "<scenario title>"        |

## 7. Domain terms

<New or refined terms. Must be added to docs/discussion/glossary.md.>

## 8. Agent-introduced assumptions

> Details the agent added without the owner asking for or deciding them (values, formats, limits,
> behaviours). The owner confirms or strikes them before `approved`. Write "None" if there are none.

- …

## 9. Open questions

- [ ] …

## 10. Changelog

- YYYY-MM-DD — created
