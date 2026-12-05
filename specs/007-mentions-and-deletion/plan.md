---
spec: "007"
status: draft            # draft | approved | superseded
---

# Plan — Spec 007 <Name>

> The HOW. The spec is the WHAT. If writing this plan reveals a gap in the spec,
> fix the spec first.

## 1. Approach

<Short narrative of the solution. Which layer(s) it touches: core domain / application / platform adapters / UI.>

## 2. Components and contracts

| Component | Layer | New / changed | Public interface (signatures, events, schemas) |
|-----------|-------|---------------|------------------------------------------------|

## 3. Data model

<Entities, value objects, persistence changes. Migrations if any.>

## 4. Test strategy

| Level | Location | What it proves | Script |
|-------|----------|----------------|--------|
| Acceptance (API) | `tests/acceptance/features/` + `tests/acceptance/src/test/kotlin` | FR-xxx behave as specified, against the real server in-process | `scripts/test.sh acceptance` |
| Unit | `<module>/src/test/kotlin` | Domain rules, pure logic, routes (`testApplication`) | `scripts/test.sh <module path>` |
| Integration | `adapters/<name>/src/test/kotlin` | Adapter behaviour against the real dependency in a temporary folder | `scripts/test.sh <module path>` |
| Architecture | `tests/architecture` | Module and dependency rules (Konsist) | `scripts/test.sh` |
| Build logic | `build-logic/src/test/kotlin` | Convention plugins and checks (TestKit) | `scripts/test.sh` |
| Web unit | `web/src/**/*.test.tsx` | Components and client logic (Vitest + Testing Library) | `scripts/test.sh web` |
| E2E | `web/e2e/` | UI journeys on the production build (Playwright); cite the scenario | `scripts/test.sh e2e` |
| Mutation | PIT (Kotlin), Stryker (web) | Test strength (report only) | `scripts/test.sh mutation` |
| Coverage | Kover | Report only; thresholds defined per spec | part of `scripts/test.sh` |

Rules for this section:

- Any change to persistence (schema, migrations, transactions, adapters) also runs `scripts/test.sh e2e` in the task
  that makes it, not only at the end: slow schema work shows up as e2e timeouts.
- Wall-clock performance targets (NFRs with a time limit) are measured locally or in the nightly workflow, not as a
  gate of every push: shared CI runners are slower and noisy. If one must run on every push, state the margin it
  leaves on CI.

## 5. Risks and mitigations

| Risk | Mitigation |
|------|------------|

## 6. Out of scope (technical)

- <Refactors, optimisations or abstractions NOT to be done now.>

## 7. Task breakdown guidance

<How to split into tasks so that parallel tasks never touch the same files.>
