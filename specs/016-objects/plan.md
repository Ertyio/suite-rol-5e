---
spec: "016"
status: draft            # draft | approved | superseded
---

# Plan — Spec 016 <Name>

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

- **One behaviour, one main level** (owner, 2026-12-11, process audit). Each behaviour has one main test level, and
  at most one more where the risk is different:
  - domain rules → unit tests in the module + one `@api` scenario;
  - UI texts, states and component logic → Vitest;
  - e2e (`@ui`) only for what needs browser and server together: a screen against the real API, keyboard, navigation,
    layout, and the DM walkthrough. An e2e that only checks that a text appears belongs in Vitest;
  - a route test (`testApplication`) does not repeat an `@api` scenario; it covers what a scenario cannot (limits,
    headers, malformed input, path traversal).
  The table of §8 says the main level of each FR sentence.
- Any change to persistence (schema, migrations, transactions, adapters) also runs `scripts/test.sh e2e` in the task
  that makes it, not only at the end: slow schema work shows up as e2e timeouts.
- Wall-clock performance targets (NFRs with a time limit): the spec's limits apply locally; on CI (`CI=true`) the
  test allows 3× (CLAUDE.md). Shared CI runners are slower and noisy.

## 5. Risks and mitigations

| Risk | Mitigation |
|------|------------|

## 6. Out of scope (technical)

- <Refactors, optimisations or abstractions NOT to be done now.>

## 7. Task breakdown guidance

<Keep this plan under ~25,016 characters (CLAUDE.md, "Reading"): detail that only one task needs goes in its task
block in `tasks.md`.>

<How to split into tasks so that parallel tasks never touch the same files.>

- Parallel tasks: check how each consumer reads the other's output (e.g. the web's client is generated from the
  OpenAPI of the backend tasks, so a web task cannot run before the routes it calls exist).
- New routes follow the paths and shapes of the existing ones for the same kind of link.

## 8. Traceability (second reading, before launching any task)

> Filled by the orchestrator after `tasks.md` and T02's feature files exist, checked against the code. Every sentence
> of every FR that states a behaviour gets a row; a row with an empty cell is a gap to fix before launching.

| FR (sentence) | Main test level (§4) | Scenario(s) | Task (`@Tnn`) | Scenario's file in that task's Allowed files | Fixed UI texts / §8 assumptions for the brief |
|---------------|----------------------|-------------|---------------|----------------------------------------------|-----------------------------------------------|
