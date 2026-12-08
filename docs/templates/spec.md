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

The owner's decisions behind this spec, with the FRs that fulfil them, and the DM walkthrough are in
[`decisions.md`](decisions.md).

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
