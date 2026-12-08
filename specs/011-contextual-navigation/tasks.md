---
spec: "011"
status: done             # draft | approved | in-progress | done
---

# Tasks — Spec 011 Contextual navigation

> Each task is a self-contained brief: a sub-agent receives ONLY this block plus
> the files it links. It must be executable without the orchestrator's context.
>
> Common rules for every task: work only in your worktree; do not read, list or open anything outside it
> (secrets live in the main checkout); change only your Allowed files, by any means (no `sed -i`, redirections,
> `tee`, `cp` or `mv` into other files); add no dependencies (plan §1: none; stop and report if one seems
> needed); every new source file starts with `SPDX-License-Identifier: AGPL-3.0-or-later`; run `scripts/test.sh`
> levels in the foreground with the output redirected to a log and check `$?`; Node comes from nvm
> (`source ~/.bashrc >/dev/null 2>&1` before `npm`). Scenario tags and the `@pending` rule: plan §4. Routes
> changed → regenerate `openapi/openapi.json` (`./gradlew openApiUpdate`) and `web/src/api/schema.d.ts`
> (`npm run api:generate` in `web/`). A Vitest timeout ("Cargando la campaña…", 5 s) is a known intermittent
> failure: rerun once before reporting it. In Playwright, a keyboard pick in a Mantine selector waits as
> `pickWithKeys` in `web/e2e/relations.spec.ts` does (plan §5). Write the report with
> `scripts/new-doc.sh report 011-contextual-navigation Tnn` (≤ 60 lines, with "Agent-introduced assumptions" and
> the file of each of your `@Tnn` scenarios).
>
> Tasks are few and large on purpose (plan §1). Small fixes found at merge time are the orchestrator's.

## T01 — Backend: the PCs of a location, sheet reads performance

- **Branch / worktree:** `task/011-contextual-navigation/01-backend` (create with `scripts/branch.sh task 011-contextual-navigation 01-backend`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** — (runs in parallel with T02)
- **Read first:** spec 011 §2 (API shape), FR-010, FR-011, NFR-001-NFR-004; plan 011 §1, §2.1, §2.2, §4, §9; `features/links/src/main/kotlin/io/github/ertyio/suiterol/features/links/application/LinkUseCases.kt` (`NpcsOfLocation`) and `CharacterUseCases.kt` (`PcFrequents`, `PcsOfLocation`); their tests; `adapters/rest/src/main/kotlin/io/github/ertyio/suiterol/rest/LinkRoutes.kt` (`GET …/locations/{locationId}/npcs`) and `CharacterRoutes.kt`; `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Composition.kt` (`npcsOfLocation`); `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/SearchPerformanceTest.kt` (pattern and the CI 3× rule)
- **Scope:**
  - `features/links`: `PcsAtLocation` and `PcAtLocation` (plan §2.1) with unit tests (plan §4)
  - `apps/api`: wiring; REST: `GET /api/campaigns/{campaignId}/locations/{locationId}/player-characters?includeContained=` (plan §2.2) with route tests (200, 400, 404); regenerate `openapi/openapi.json` and `web/src/api/schema.d.ts`
  - `SheetReadsPerformanceTest` (NFR-003, plan §4): 200 links on an NPC and on a location; every read their sheets make (list them in the report, from `web/src/features/npcs/` and `web/src/features/locations/`, plus `GET /relations?entityId=&kind=FREE`) and the new route with `includeContained=true` over 100 contained locations; medians printed; limit 300 ms, 3× on CI
- **Out of scope:** web (T03, T04); `.feature` files and steps (T02; the orchestrator enables the `@T01` scenarios after both merges); `PcsOfLocation`; any schema change (report a gap instead).
- **Allowed files:**
  - `features/links/src/`, `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
- **Done when:**
  - [x] `scripts/test.sh features/links`, `scripts/test.sh apps/api`, `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0
  - [x] The report lists the reads measured and their local medians
- **Status:** done   <!-- todo | in-progress | review | done | blocked -->

## T02 — Feature files and Cucumber step definitions

- **Branch / worktree:** `task/011-contextual-navigation/02-acceptance-scenarios` (create with `scripts/branch.sh task 011-contextual-navigation 02-acceptance-scenarios`)
- **Agent / model tier:** test-writer · Sonnet
- **Depends on:** — (runs in parallel with T01)
- **Read first:** spec 011 (all); `specs/011-contextual-navigation/decisions.md` (DM walkthrough); plan 011 §1, §2.2 (the new route's shape), §4, §8 (every row), §9; US-020; `tests/acceptance/features/locations/locations.feature`, `tests/acceptance/features/relations/relations-section.feature`, `tests/acceptance/features/journeys/relations-section.feature` (style); `tests/acceptance/src/test/kotlin/io/github/ertyio/suiterol/acceptance/` (`ServerWorld.kt`, the location, frequents, PC and free-relation steps)
- **Scope:**
  - New files `navigation/contextual-navigation.feature` and `journeys/contextual-navigation.feature`, and new scenarios in `locations/locations.feature`, Spanish Gherkin (`# language: es`): one scenario per row of plan §8 (titles may be refined; give the final titles in the report), the walkthrough's four cases as written in `decisions.md`, and the two keyboard scenarios of plan §9; tags `@spec-011 @FR-nnn @Tnn @pending` plus `@api` or `@ui`
  - `@Tnn` as plan §8 says: `@T01` for every `@api` scenario; `@T03` or `@T04` for each `@ui` scenario (walkthrough 1 `@T04`; 2, 3, 4 `@T03`)
  - Fixed texts: the last column of plan §8 and the UI texts of spec §4 (exact)
  - Step definitions in English Kotlin for every `@api` scenario, using the route of plan §2.2 and the existing ones; reuse `ServerWorld` and the earlier steps
- **Out of scope:** Playwright specs (written by T03 and T04); production code.
- **Allowed files:**
  - `tests/acceptance/features/navigation/contextual-navigation.feature`, `tests/acceptance/features/journeys/contextual-navigation.feature`, `tests/acceptance/features/locations/locations.feature`
  - `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [x] `scripts/test.sh acceptance` exits 0 (new scenarios are pending; the others still run)
  - [x] Temporarily running without the `@pending` filter compiles every step and fails only on the missing route (say so in the report)
- **Status:** done

## T03 — Web: groups on every sheet, the "Relaciones" group, the location's gaps

- **Branch / worktree:** `task/011-contextual-navigation/03-web-groups` (create with `scripts/branch.sh task 011-contextual-navigation 03-web-groups`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01 (the web client of the new route), T02 (the scenarios)
- **Read first:** spec 011 §2-§4, NFR-005, §8; plan 011 §1, §2.3, §4, §5, §8, §9; the sheets and their sections: `web/src/features/{npcs,player-characters,locations,organizations,information,character-classes}/`, `web/src/components/` (`InformationBlock.tsx`, `MentionedInBlock.tsx`, `RelationItem.tsx`, `EntitySelect.tsx`, `CommonKnowledgeBlock.tsx`); `web/src/features/relations/` (`RelationsPage.tsx`, `search.ts`, `relationText.ts`, `RelationDialog.tsx`); `web/src/i18n/es.json`; `web/e2e/` (the specs of those sheets and `relations.spec.ts`); the `@T03` scenarios of the three feature files of plan §8
- **Scope:**
  - `SheetGroup` and `KindIcon` (plan §2.3) and every group of the spec §4 table on them, in place (FR-001-FR-004); Roles, "Dentro de" and the common knowledge block unchanged
  - `FreeRelationsGroup` on every sheet that is not a PC, the PC's tab "Relaciones (n)" and the highlighted free relations in "Destacadas" (FR-005, FR-007, FR-008); "Gestionar en Relaciones"; "Añadir en Relaciones" and the `new=true` parameter of the section (FR-006)
  - Location: "PJs que la conocen" with the shared "Incluir las ubicaciones contenidas", "Añadir…" for NPCs and PCs, "×" with confirmation on own rows (FR-010, FR-011, plan §9); information item: "Mencionada en" after "Sobre" (FR-012)
  - Every item a link to its sheet (FR-009); everything usable with the keyboard only (NFR-005)
  - Vitest tests (plan §4), one per fixed text; Playwright specs for every `@T03` scenario, walkthrough cases 2, 3 and 4 included; remove their `@pending`. Earlier tests changed by a new required behaviour are adapted and listed in the report
- **Out of scope:** the history, the PC tab in the URL, scroll and state restoration, the header buttons (T04; keep "Ver todos" and unfolded state as plain `useState`); the section's own rows, filters and dialog beyond `new`; backend changes (report any gap).
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/navigation/contextual-navigation.feature`, `tests/acceptance/features/journeys/contextual-navigation.feature`, `tests/acceptance/features/locations/locations.feature`
- **Done when:**
  - [x] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0; no `@T03` scenario is `@pending`
- **Status:** done

## T04 — Web: history buttons and the same state on back and forward

- **Branch / worktree:** `task/011-contextual-navigation/04-web-history` (create with `scripts/branch.sh task 011-contextual-navigation 04-web-history`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T03
- **Read first:** spec 011 FR-013-FR-015, NFR-005, §3, §8; plan 011 §1 (history), §2.4, §4, §5, §9; the T03 report; `web/src/app/` (`router.tsx`, `CampaignShell.tsx`); `web/src/components/SheetGroup.tsx`, `web/src/components/RelationItem.tsx`; `web/src/features/player-characters/PcSheet.tsx`; `web/src/features/npcs/AttitudeBlock.tsx`; `web/src/features/relations/search.ts`; `web/src/i18n/es.json`; the `@T04` scenarios of `tests/acceptance/features/navigation/contextual-navigation.feature` and `tests/acceptance/features/journeys/contextual-navigation.feature`
- **Scope:**
  - The PC's tab in the URL (`tab`, FR-013); `scrollRestoration` (FR-015); `useEntryState` in `SheetGroup` and in every unfolded row FR-015 names (FR-015); "Atrás" and "Adelante" in the campaign header with their disabled rules (FR-014)
  - Keyboard only for ← → (NFR-005)
  - Vitest tests (plan §4); Playwright specs for every `@T04` scenario, walkthrough case 1 included; remove their `@pending`
- **Out of scope:** restoring dialogs, the search overlay or unsaved text, and keeping history after closing the app (spec §3); the groups' content (T03); backend changes.
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/navigation/contextual-navigation.feature`, `tests/acceptance/features/journeys/contextual-navigation.feature`
- **Done when:**
  - [x] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0; no `@T04` scenario is `@pending`
  - [x] `grep -rn "@pending" tests/acceptance/features` finds no `@spec-011` scenario
- **Status:** done

## T05 — Review fixes: icon names in PC tabs, stronger e2e checks, performance seed, small web fixes

- **Branch / worktree:** `task/011-contextual-navigation/05-review-fixes` (create with `scripts/branch.sh task 011-contextual-navigation 05-review-fixes`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01-T04
- **Read first:** `docs/reports/011-contextual-navigation/2026-12-08-all-review.md` (findings F1-F5, F7-F10); spec 011 FR-002, FR-003, FR-011, FR-014, NFR-003, NFR-005; plan 011 §4, §9 (to the end); the T03 and T04 reports; `web/src/features/player-characters/PcSheet.tsx`, `web/src/components/` (`KindIcon.tsx`, `SheetGroup.tsx`, `RelationItem.tsx`), `web/src/app/` (`useEntryState.ts`, `useScrollFollow.ts`, `HistoryButtons.tsx`), `web/src/features/locations/LocationPeople.tsx`; `web/e2e/contextual-navigation.spec.ts`, `web/e2e/keyboard.ts`; `tests/acceptance/features/navigation/contextual-navigation.feature`, `tests/acceptance/features/journeys/contextual-navigation.feature`; `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/SheetReadsPerformanceTest.kt`
- **Scope:**
  - F1 (FR-002, NFR-005): the kind of each PC tab that holds a group reaches assistive tech (e.g. `aria-describedby` to the kind's name) and the icon's tooltip is reachable without a mouse; Vitest and e2e assert the accessible name or description, not only `data-kind`
  - F2: walkthrough 1's test checks that every group title carries its icon and the three tooltip texts, and scrolls to Elira as the scenario says
  - F3: walkthrough 2's test presses "Atrás" in the header, as the scenario says
  - F4: the Alt+← / Alt+→ steps of the two `@T04` scenarios are reworded to what the test does (the browser's back and forward); Alt+← / Alt+→ stay in the owner's manual test
  - F5 (NFR-005): the keyboard scenarios reach the icon, "Ver todos", "Añadir…", "×" and ← → with Tab presses, not `locator.focus()` or `page.goto`
  - F7 (NFR-003): the seed of `SheetReadsPerformanceTest` includes mentions and information inside the 200 links; report the new medians
  - F8: `useEntryState` prunes old `entry-state:*` keys (keep a bounded number of entries) and `useScrollFollow` bounds its `positions` map; following also stops on a user scroll far from the target
  - F9: `RelationItem`'s `stateId` is required
  - F10: a failed write in "PJs que la conocen" shows its message in that group; the "×" confirmation keeps the name while it closes
- **Out of scope:** F6 (order of "Relaciones" on the information item and the class: noted for the end-of-M1a review by the owner); F11, F12 (orchestrator); any other behaviour change; backend production code.
- **Allowed files:**
  - `web/src/`, `web/e2e/`, `apps/api/src/test/`
  - `tests/acceptance/features/navigation/contextual-navigation.feature`, `tests/acceptance/features/journeys/contextual-navigation.feature`
- **Done when:**
  - [x] `scripts/test.sh web`, `scripts/test.sh apps/api`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0
  - [x] The report maps every finding F1-F5, F7-F10 to its change and test
- **Status:** done
