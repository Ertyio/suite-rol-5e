---
spec: "016"
status: approved         # draft | approved | in-progress | done
---

# Tasks — Spec 016 Objects, "Tiene" and "Está en"

> Each task is a self-contained brief: a sub-agent receives ONLY this block plus
> the files it links. It must be executable without the orchestrator's context.
>
> Common rules for every task: work only in your worktree; do not read, list or open anything outside it
> (secrets live in the main checkout); change only your Allowed files, by any means (no `sed -i`, redirections,
> `tee`, `cp` or `mv` into other files); add no dependency (stop and report if you need one); every new source file
> starts with `SPDX-License-Identifier: AGPL-3.0-or-later`; run `scripts/test.sh` levels in the foreground with the
> output redirected to a log and check `$?`, never poll with `pgrep -f`; never run `./gradlew --stop`; Node comes from
> nvm (`source ~/.bashrc >/dev/null 2>&1` before `npm`). Read the folder `CLAUDE.md` of every folder you change
> (`web/`, `tests/acceptance/`, `adapters/persistence-sqlite/`). Scenario tags and the `@pending` rule: plan §4.
> Routes changed → clean-build `adapters/rest` and `apps/api`, regenerate `openapi/openapi.json`
> (`./gradlew openApiUpdate`) and `web/src/api/schema.d.ts` (`npm run api:generate` in `web/`). Schema changes are new
> migrations only. Never edit `tests/architecture/src/test/kotlin/io/github/ertyio/suiterol/architecture/EntityTypeRule.kt`:
> if the rule `entity-type-named-outside` fails, build references with the helpers of `LinkUseCases.kt` (plan §1); if
> that is impossible, stop and report. A Vitest timeout ("Cargando la campaña…", 5 s) is a known intermittent
> failure: rerun once before reporting it. Write the report with `scripts/new-doc.sh report 016-objects Tnn` (≤ 60
> lines, with "Agent-introduced assumptions" and the file of each of your `@Tnn` scenarios).
>
> Tasks are few and large on purpose (plan §1). Small fixes found at merge time are the orchestrator's.

## T01 — Feature files and Cucumber step definitions

- **Branch / worktree:** `task/016-objects/01-acceptance-scenarios` (create with `scripts/branch.sh task 016-objects 01-acceptance-scenarios`)
- **Agent / model tier:** test-writer · Sonnet
- **Depends on:** — (runs in parallel with T02)
- **Read first:** spec 016 (all); `specs/016-objects/decisions.md` (DM walkthrough); plan 016 §1, §2.4 (routes and shapes), §3 (format), §4, §8 (every row), §9, §10; US-036 (`docs/discussion/stories/`); `format/v2/FORMATO.md` (entries of `frecuenta`, `actitudes`, `sobre`); style: `tests/acceptance/features/concepts/world-concepts.feature`, `tests/acceptance/features/organizations/`, `tests/acceptance/features/relations/`, `tests/acceptance/features/portability/format-v2.feature`, `tests/acceptance/features/journeys/world-concepts.feature`; `tests/acceptance/src/test/kotlin/io/github/ertyio/suiterol/acceptance/` (`ServerWorld.kt`, `Kind.kt`, `Labels.kt` and the steps of concepts, organizations, memberships, frequents, attitudes, information, free relations, relation search, mentions, search, deletion, campaigns, package v2); `tests/acceptance/CLAUDE.md`
- **Scope:**
  - New files `items/objects.feature`, `items/holds-and-located-in.feature`, `information/about-objects.feature`, `portability/format-v2-objects.feature` and `journeys/objects.feature`, Spanish Gherkin (`# language: es`): one scenario per row of plan §8 (titles may be refined; give the final ones in the report), the walkthrough's three cases as written in `decisions.md`; tags `@spec-016 @FR-nnn @Tnn @pending` plus `@api` or `@ui`, with the task of the "Task" column (where a row names two tasks, `@api` takes the backend one and `@ui` the web one)
  - Fixed texts: the last column of plan §8, the UI texts of spec §4 (exact) and the messages of plan §3 and §9
  - Quantities in Gherkin as the game master writes them ("2,5"); the steps convert them to the API's text with a point (plan §1)
  - Step definitions in English Kotlin for every `@api` scenario, with the routes of plan §2.4 (entity type `ITEM`, kinds `HOLDS`, `LOCATED_IN`); packages built in the test as the package v2 steps do; reuse `ServerWorld` and the earlier steps; extend `Kind.kt` and `Labels.kt` with the object
- **Out of scope:** Playwright specs (T04, T05); production code.
- **Allowed files:**
  - `tests/acceptance/features/items/`, `tests/acceptance/features/information/about-objects.feature`, `tests/acceptance/features/portability/format-v2-objects.feature`, `tests/acceptance/features/journeys/objects.feature`
  - `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh acceptance` exits 0 (the new scenarios are pending; the others still run)
  - [ ] Running once without the `@pending` filter compiles every step and fails only on the missing routes or values (say so in the report)
  - [ ] Report written with `scripts/new-doc.sh report 016-objects T01`
- **Status:** done

## T02 — Objects backend: entity, "Trata de", format v2 for the object file

- **Branch / worktree:** `task/016-objects/02-objects-backend` (create with `scripts/branch.sh task 016-objects 02-objects-backend`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** — (runs in parallel with T01; enables its `@T02` scenarios once merged)
- **Read first:** spec 016 §2-§5 (FR-001-FR-008, FR-020-FR-022, NFR-001-NFR-004); plan 016 §1, §2.1-§2.5, §3, §4, §5, §10; `docs/discussion/modules.md` "Añadir un tipo de entidad"; `core/entity-graph/src/main/kotlin/io/github/ertyio/suiterol/core/entitygraph/` (`EntityType.kt`, `LinkKind.kt`, `EntityTypeDefinition.kt`, `PackageEntry.kt`); `features/concepts/` (all: the template); `features/links/src/main/kotlin/` (`application/MentionUseCases.kt` `LinkImpact`, `AboutUseCases.kt`, `LinksPortingKeys.kt`, `LinksChecks.kt`); `features/portability/src/main/kotlin/` (`domain/PackageLayout.kt`, `domain/FormatSample.kt`, `domain/FormatDocuments.kt`); `adapters/persistence-sqlite/src/main/sqldelight/` (`migrations/10.sqm`, `worldConcept.sq`) and the concept repository and its tests; `adapters/persistence-sqlite/CLAUDE.md`; `adapters/rest/src/main/kotlin/io/github/ertyio/suiterol/rest/` (`ConceptRoutes.kt`, `ConceptBody.kt`, `DeletionRoutes.kt`, `CampaignGateway.kt`); `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/` (`Composition.kt`, `Server.kt`, `types/EntityTypes.kt`, `types/WorldConceptWiring.kt`, `types/CampaignContext.kt`); `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/` (`FormatDocumentsTest.kt`, the performance tests); the `@T02` scenarios once T01 is merged into the session branch (ask the orchestrator if they are not there)
- **Scope:**
  - `core/entity-graph`: plan §2.1 with tests and the API dump; every `when` the new entries break gets its branch
  - New module `features/items` (plan §2.2) in `settings.gradle.kts` and the build files of `apps/api`, `adapters/rest`, `adapters/persistence-sqlite`, with its unit tests
  - Migration `11.sqm` (plan §3, the whole schema of the spec, `link.quantity`/`link.unit` and both unique indexes included) with a migration test; the object repository with integration tests; `PortingRoundTripTest` enumerates the object
  - `LinkImpact` counts `holds` and `locatedIn` (plan §2.3, T02 row); `sobre` admits `objetos/`
  - REST routes and DTOs of plan §2.4 marked T02 (the impact without `holders`/`locations`), with `testApplication` tests only for what scenarios do not cover; wiring of plan §2.5; the performance tests get objects in their data
  - Format v2 for the object file (plan §3): folder, index label, keys, sections, sample; `formatUpdate` regenerates `format/v2/`; `format/v1/` unchanged; a test that a v2 package without objects imports
  - Regenerate `openapi/openapi.json` and `web/src/api/schema.d.ts`; remove `@pending` from every `@T02` scenario once it passes
- **Out of scope:** `Quantity`, "Tiene" and "Está en" use cases, routes, rows, porting keys (T03; only the enum entries, the migration and the zero counts here); web components (T04); `core/campaign`; step definitions (the orchestrator's; report a wrong one with the exact fix).
- **Allowed files:**
  - `settings.gradle.kts`
  - `core/entity-graph/src/`, `core/entity-graph/api/`, `core/entity-graph/MODULE.md`
  - `features/items/`
  - `features/links/src/`, `features/search/src/`, `features/portability/src/`, `features/knowledge/src/`
  - `features/concepts/src/test/`, `features/information/src/`, `features/npcs/src/`, `features/player-characters/src/`, `features/locations/src/`, `features/organizations/src/`, `features/character-classes/src/` (only the branches plan §2.1 requires)
  - `adapters/persistence-sqlite/src/`, `adapters/persistence-sqlite/build.gradle.kts`
  - `adapters/rest/src/`, `adapters/rest/build.gradle.kts`
  - `apps/api/src/`, `apps/api/build.gradle.kts`
  - `format/v2/`
  - `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/items/objects.feature`, `tests/acceptance/features/information/about-objects.feature`, `tests/acceptance/features/portability/format-v2-objects.feature`
- **Done when:**
  - [ ] `scripts/test.sh core`, `scripts/test.sh features/items`, `scripts/test.sh features/links`, `scripts/test.sh features/portability`, `scripts/test.sh adapters/persistence-sqlite`, `scripts/test.sh adapters/rest`, `scripts/test.sh apps/api`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0
  - [ ] `scripts/test.sh acceptance --tags '@T02'` exits 0 and no `@T02` scenario is `@pending`
  - [ ] `git diff main -- format/v1/ tests/architecture/` is empty
  - [ ] Report written with `scripts/new-doc.sh report 016-objects T02`
- **Status:** done (web compile left to T04: the regenerated client needs the `ITEM` entry)

## T03 — "Tiene" and "Está en" backend: quantity, routes, relation rows, deletion, format

- **Branch / worktree:** `task/016-objects/03-holdings-backend` (create with `scripts/branch.sh task 016-objects 03-holdings-backend`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01 and T02 (merged); runs in parallel with T04
- **Read first:** spec 016 §2-§5 (FR-008-FR-019, FR-021-FR-023, NFR-001-NFR-004); plan 016 §1, §2.3-§2.5, §3, §4, §5, §9, §10; the T02 report; `features/links/src/main/kotlin/io/github/ertyio/suiterol/features/links/` (`domain/Link.kt`, `domain/TypedRelation.kt`, `application/LinkUseCases.kt`, `AttitudeUseCases.kt`, `MembershipUseCases.kt`, `RelationRowUseCases.kt`, `HighlightUseCases.kt`, `MentionUseCases.kt`, `LinksPortingKeys.kt`, `LinksPorting.kt`, `LinksChecks.kt`, `Ports.kt`); `features/portability/src/main/kotlin/io/github/ertyio/suiterol/features/portability/domain/YamlTree.kt` (`OutRaw`, `YamlScalar`); `features/{npcs,player-characters,locations,items}/src/main/kotlin/**/application/Deletion.kt`; `adapters/persistence-sqlite/src/main/kotlin/io/github/ertyio/suiterol/adapters/persistencesqlite/links/SqliteLinkRepository.kt`, `link.sq`; `adapters/rest/src/main/kotlin/io/github/ertyio/suiterol/rest/` (`RelationRoutes.kt`, `RelationBody.kt`, `RelationRowBody.kt`, `LinkRoutes.kt`, `DeletionRoutes.kt`); `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/` (`Composition.kt`, `types/NpcWiring.kt`, `types/PcWiring.kt`, `types/LocationWiring.kt`, `types/ItemWiring.kt`); the `@T03` scenarios
- **Scope:**
  - `features/links` (plan §2.3, T03 rows): `Quantity` and the unit rule with unit tests for every case of FR-009; `Link` attributes; `HoldingUseCases.kt`, `LocatedInUseCases.kt`; `itemRef` in `LinkUseCases.kt`; the two `TypedRelationKind` entries; relation rows and their search documents with quantity and unit; highlights rejected on both kinds
  - The repository reads and writes `quantity` and `unit` as text; integration tests with `"0.000001"`, `"123456789012.5"` and `"2.50"`
  - Deletion: counts in `NpcLinkTies`, the PC's and the location's ties and `ItemLinkTies`, in their DTOs; tests that the cascades of FR-008 and FR-019 leave the other end
  - REST routes and DTOs of plan §2.4 marked T03, `TypedRelationDto.quantity`/`unit`; `400` naming `quantity` or `unit`; wiring (plan §2.5); the performance tests get "Tiene" and "Está en" with quantities
  - Format (plan §3): `tiene`, `esta_en`, `cantidad` raw with every digit, `unidad`, readings in `Vínculos`, the import errors of FR-022; `formatUpdate`; the round trip of FR-023
  - Regenerate `openapi/openapi.json` and `web/src/api/schema.d.ts`; remove `@pending` from every `@T03` scenario once it passes
- **Out of scope:** web components (T04, T05; only `web/src/api/schema.d.ts` is regenerated); "Tiene" from an organization, "Tiene pistas sobre", highlights of the new kinds (spec §3); step definitions (report a wrong one with the exact fix).
- **Allowed files:**
  - `features/links/src/`, `features/portability/src/`, `features/search/src/`
  - `features/items/src/`, `features/npcs/src/`, `features/player-characters/src/`, `features/locations/src/`
  - `adapters/persistence-sqlite/src/`
  - `adapters/rest/src/`
  - `apps/api/src/`
  - `format/v2/`
  - `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/items/`, `tests/acceptance/features/portability/format-v2-objects.feature`, `tests/acceptance/features/information/about-objects.feature`
- **Done when:**
  - [ ] `scripts/test.sh features/links`, `scripts/test.sh features/items`, `scripts/test.sh features/portability`, `scripts/test.sh adapters/persistence-sqlite`, `scripts/test.sh adapters/rest`, `scripts/test.sh apps/api`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0
  - [ ] `scripts/test.sh acceptance --tags '@T03'` exits 0 and no `@T03` scenario is `@pending`
  - [ ] `git diff main -- format/v1/ tests/architecture/ core/` is empty against the session branch after T02
  - [ ] Report written with `scripts/new-doc.sh report 016-objects T03`
- **Status:** done (five scenario fixes by the orchestrator)

## T04 — Web: objects

- **Branch / worktree:** `task/016-objects/04-objects-web` (create with `scripts/branch.sh task 016-objects 04-objects-web`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01 and T02 (merged: the web client of the object routes); runs in parallel with T03
- **Read first:** spec 016 §2, FR-001-FR-008, FR-020, NFR-005; plan 016 §2.4 (T02 routes), §2.6 (T04 rows), §4, §8, §9.2; the T02 report; `web/CLAUDE.md`; `docs/discussion/modules.md` "Añadir un tipo de entidad" step 4; `web/src/entityTypes/` (all); `web/src/features/concepts/` (all: the template); `web/src/app/` (`CampaignShell.tsx`, `router.tsx`); `web/src/features/information/` (the sheet's "Vincular a…"); `web/src/features/search/SearchOverlay.tsx`; `web/src/features/campaigns/DeleteCampaignModal.tsx`; `web/src/components/` (`EntitySelect.tsx`, `CreateEntityContext.tsx`, `InformationBlock.tsx`, `FreeRelationsGroup.tsx`, `MentionedInBlock.tsx`, `SecretPart.tsx`, `DeleteEntityDialog.tsx`, `SheetGroup.tsx`); `web/src/i18n/es.json`; `web/e2e/` (`concepts.spec.ts`, `keyboard.ts`); the `@T04` scenarios of `tests/acceptance/features/`
- **Scope:**
  - The T04 rows of plan §2.6 with the texts of plan §8: registry entry, side-bar section after "Conceptos del mundo", creation dialog, sheet in the order of FR-004 (the groups "Lo tienen" and "Está en" are left for T05), "Tipos", search badge and filter "Objeto", mentions, counts, "Vincular a…" and the group "Información", the delete dialog with the counts T02 sends (FR-008; the "Tiene"/"Está en" counts come with T03 and are T05's)
  - Everything usable with the keyboard only (NFR-005)
  - Vitest tests, one per fixed text; `web/e2e/items.spec.ts` for every `@T04` scenario; remove their `@pending`
- **Out of scope:** backend changes (report any gap); `web/src/api/schema.d.ts` (T03 regenerates it); inventory, quantities, the location's "Objetos", the "Relaciones" section (T05).
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/items/objects.feature`, `tests/acceptance/features/information/about-objects.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e web/e2e/items.spec.ts` exit 0; no `@T04` scenario is `@pending`
  - [ ] `git diff -- web/src/api/schema.d.ts` against the session branch is empty
  - [ ] Report written with `scripts/new-doc.sh report 016-objects T04`
- **Status:** done

## T05 — Web: "Inventario", "Lo tienen", "Está en", "Objetos" and the "Relaciones" section

- **Branch / worktree:** `task/016-objects/05-holdings-web` (create with `scripts/branch.sh task 016-objects 05-holdings-web`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T03 and T04 (merged)
- **Read first:** spec 016 §2, FR-008-FR-019, NFR-005; `specs/016-objects/decisions.md` (DM walkthrough); plan 016 §2.4, §2.6 (T05 rows), §4, §8, §9; the T03 and T04 reports; `web/CLAUDE.md`; `web/src/features/items/` (all); `web/src/features/npcs/NpcSheet.tsx`; `web/src/features/player-characters/PcSheet.tsx`; `web/src/features/locations/` (`LocationSheet.tsx`, `LocationPeople.tsx`, `LocationPeople.test.tsx`); `web/src/features/relations/` (`typedKinds.ts`, `typedPair.ts`, `typedReading.ts`, `TypedChip.tsx`, `RelationDialog.tsx`, `AttitudeFields.tsx`, `RelationsTyped.test.tsx`); `web/src/components/` (`EntitySelect.tsx`, `CreateEntityContext.tsx`, `SheetGroup.tsx`, `RelationItem.tsx`, `DeleteEntityDialog.tsx`); `web/src/i18n/es.json`; `web/e2e/` (`relations-section.spec.ts`, `create-from-selectors.spec.ts`, `locations.spec.ts`, `portability.spec.ts`, `keyboard.ts`); the `@T05` scenarios of `tests/acceptance/features/`
- **Scope:**
  - The T05 rows of plan §2.6 with the texts of plan §8 and §9: `quantity.ts`, `LinkQuantityDialog`, `InventoryBlock` on both sheets (same component, FR-014), "Lo tienen" and "Está en" on the object's sheet, "Objetos" on the location's sheet, the two kinds in the "Relaciones" section (filter, chips with quantity, basic categories with the fields), the new counts in the delete dialogs of NPC, PC, location and object
  - Everything usable with the keyboard only (NFR-005)
  - Vitest tests, one per fixed text and one for each case of `quantity.ts`; `web/e2e/holdings.spec.ts` for every `@T05` scenario, the three walkthrough cases included; remove their `@pending`
- **Out of scope:** backend changes (report any gap); highlights of the new kinds; filters of the "Objetos" list (spec §3).
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/items/`, `tests/acceptance/features/journeys/objects.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e web/e2e/holdings.spec.ts` exit 0; no `@T05` scenario is `@pending`
  - [ ] `grep -rn "@pending" tests/acceptance/features` finds no `@spec-016` scenario
  - [ ] Report written with `scripts/new-doc.sh report 016-objects T05`
- **Status:** done (owner, 2026-12-12: keeps the T05 report deviations 2 — create option hidden while a name matches, as the scenario says — and 4 — badge before the quantity in holder rows)
