---
spec: "014"
status: in-progress      # draft | approved | in-progress | done
---

# Tasks — Spec 014 World concepts, class descriptions and specializations

> Each task is a self-contained brief: a sub-agent receives ONLY this block plus
> the files it links. It must be executable without the orchestrator's context.
>
> Common rules for every task: work only in your worktree; do not read, list or open anything outside it
> (secrets live in the main checkout); change only your Allowed files, by any means (no `sed -i`, redirections,
> `tee`, `cp` or `mv` into other files); add no dependency (stop and report if you need one); every new source file
> starts with `SPDX-License-Identifier: AGPL-3.0-or-later`; run `scripts/test.sh` levels in the foreground with the
> output redirected to a log and check `$?`, never poll with `pgrep -f`; never run `./gradlew --stop`; Node comes from
> nvm (`source ~/.bashrc >/dev/null 2>&1` before `npm`). Scenario tags and the `@pending` rule: plan §4. Routes
> changed → clean-build `adapters/rest` and `apps/api`, regenerate `openapi/openapi.json` (`./gradlew openApiUpdate`)
> and `web/src/api/schema.d.ts` (`npm run api:generate` in `web/`). Schema changes are new migrations only. A Vitest
> timeout ("Cargando la campaña…", 5 s) is a known intermittent failure: rerun once before reporting it. Write the
> report with `scripts/new-doc.sh report 014-world-concepts Tnn` (≤ 60 lines, with "Agent-introduced assumptions" and
> the file of each of your `@Tnn` scenarios).
>
> Tasks are few and large on purpose (plan §1). Small fixes found at merge time are the orchestrator's.

## T01 — Feature files and Cucumber step definitions

- **Branch / worktree:** `task/014-world-concepts/01-acceptance-scenarios` (create with `scripts/branch.sh task 014-world-concepts 01-acceptance-scenarios`)
- **Agent / model tier:** test-writer · Sonnet
- **Depends on:** — (runs in parallel with T02)
- **Read first:** spec 014 (all); `specs/014-world-concepts/decisions.md` (DM walkthrough); plan 014 §1, §2.6 (routes and shapes), §3 (format v2), §4, §8 (every row), §9; US-035, US-037 (`docs/discussion/stories/`); `format/v1/FORMATO.md`; `tests/acceptance/features/organizations/`, `tests/acceptance/features/character-classes/character-classes.feature`, `tests/acceptance/features/knowledge/common-knowledge.feature`, `tests/acceptance/features/portability/`, `tests/acceptance/features/journeys/common-knowledge.feature` (style); `tests/acceptance/src/test/kotlin/io/github/ertyio/suiterol/acceptance/` (`ServerWorld.kt`, `Kind.kt`, `Labels.kt` and the steps of organizations, classes, information, links, free relations, relation rows, knowledge, mentions, search, deletion, campaigns, portability); `tests/acceptance/build.gradle.kts`
- **Scope:**
  - New files `concepts/world-concepts.feature`, `knowledge/concept-knowledge.feature`, `information/about-concepts-and-classes.feature`, `character-classes/specializations.feature`, `portability/format-v2.feature` and `journeys/world-concepts.feature`, Spanish Gherkin (`# language: es`): one scenario per row of plan §8 (titles may be refined; give the final titles in the report), the walkthrough's three cases as written in `decisions.md`, and the scenarios and checks plan §9 adds; tags `@spec-014 @FR-nnn @Tnn @pending` plus `@api` or `@ui`
  - Task tags as plan §4 and the "Task" column of plan §8 (one `@Tnn` per scenario: where a row names two tasks, `@api` scenarios take the backend one and `@ui` the web one)
  - Fixed texts: the last column of plan §8 and the UI texts of spec §4 (exact); the format of plan §3
  - Step definitions in English Kotlin for every `@api` scenario, with the routes of plan §2.6 (the entity type in the contract is `WORLD_CONCEPT`); packages built in the test as the portability steps do; reuse `ServerWorld` and the earlier steps; extend `Kind.kt` and `Labels.kt` with the concept
- **Out of scope:** Playwright specs (T04, T05); production code.
- **Allowed files:**
  - `tests/acceptance/features/concepts/`, `tests/acceptance/features/knowledge/concept-knowledge.feature`, `tests/acceptance/features/information/about-concepts-and-classes.feature`, `tests/acceptance/features/character-classes/specializations.feature`, `tests/acceptance/features/portability/format-v2.feature`, `tests/acceptance/features/journeys/world-concepts.feature`
  - `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh acceptance` exits 0 (new scenarios are pending; the others still run)
  - [ ] Temporarily running without the `@pending` filter compiles every step and fails only on the missing routes or values (say so in the report)
- **Status:** done   <!-- todo | in-progress | review | done | blocked -->

## T02 — World concepts backend, knowledge source, block limit, format v2

- **Branch / worktree:** `task/014-world-concepts/02-concepts-backend` (create with `scripts/branch.sh task 014-world-concepts 02-concepts-backend`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** — (runs in parallel with T01; enables its `@T02` scenarios once merged)
- **Read first:** spec 014 §2-§5 (FR-001-FR-014, FR-021, FR-022, FR-024, FR-025, NFR-001-NFR-004); plan 014 §1, §2.1-§2.3, §2.6, §2.7, §3, §4, §5, §7; ADR-0017; `core/entity-graph/src/main/kotlin/io/github/ertyio/suiterol/core/entitygraph/` (all); `features/organizations/` (all: the template); `features/knowledge/src/main/kotlin/` (domain, `Ports.kt`, `KnowledgeUseCases.kt`, `KnowledgePorting.kt`); `features/links/src/main/kotlin/` (`Ports.kt`, `AboutUseCases.kt`, `MentionUseCases.kt`, `LinksPortingKeys.kt`); `features/portability/src/main/kotlin/` (`domain/PackageLayout.kt`, `domain/FormatSample.kt`, `domain/FormatDocuments.kt`, `application/PackageReader.kt`); `adapters/persistence-sqlite/src/main/sqldelight/` (migrations, `organization.sq`) and the organization repository and its tests; `adapters/rest/src/main/kotlin/io/github/ertyio/suiterol/rest/` (`OrganizationRoutes.kt`, `OrganizationBody.kt`, `DeletionRoutes.kt`, `CampaignRoutes.kt`, `SearchRoutes.kt`, `KnowledgeBody.kt`, `FreeRelationBody.kt`, `ProblemDetail.kt`); `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/` (all); `apps/api/build.gradle.kts` (format tasks); `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/` (`FormatDocumentsTest.kt`, `FormatTool.kt`, `PortabilityRoundTripTest.kt`, the performance tests); `tests/architecture/src/test/kotlin/`; the `@T02` scenarios once T01 is merged into the session branch (ask the orchestrator if they are not there)
- **Scope:**
  - `core/entity-graph`: plan §2.1 with tests; every `when` the new entries break gets its branch (plan §2.1)
  - New module `features/concepts` (plan §2.2) in `settings.gradle.kts` and the build files of `apps/api`, `adapters/rest`, `adapters/persistence-sqlite`, with its unit tests
  - Migration `10.sqm` (plan §3, the whole schema of the spec) with a migration test; the concept repository with integration tests
  - `features/knowledge` (plan §2.3): concept as a source, `BLOCK_TEXT_MAX = 20_000`, the porting check of a long block
  - REST routes and DTOs of plan §2.6 marked T02 with `testApplication` tests; the existing routes that list types accept `WORLD_CONCEPT`; counts with `worldConcepts`
  - Wiring of plan §2.7; the existing performance tests get concepts in their data
  - Format v2 (plan §3, concept rows): `conceptos/` folder after `clases/` with label "Conceptos del mundo", `FORMAT_VERSION = 2`, the reader accepts 1 and 2, the format sample with a concept, `formatUpdate` and the drift test on `format/v2/` (generate it), `format/v1/` unchanged, a test that a v1 package imports, the round trip with concepts
  - Grep `CHARACTER_CLASS` and `ORGANIZATION` in `adapters/rest/src/main` and `apps/api/src/main`; the report lists each place changed or left as it is, with why
  - Regenerate `openapi/openapi.json` and `web/src/api/schema.d.ts`
  - Remove `@pending` from every `@T02` scenario once it passes
- **Out of scope:** class description, `SPECIALIZES` beyond its enum entry, relation rows, class porting (T03); web components (T04; only `web/src/api/schema.d.ts` is regenerated); `core/campaign`; step definitions (the orchestrator's; report a wrong one with the exact fix).
- **Allowed files:**
  - `settings.gradle.kts`
  - `core/entity-graph/src/`, `core/entity-graph/api/`, `core/entity-graph/MODULE.md`
  - `features/concepts/`
  - `features/knowledge/src/`, `features/links/src/`, `features/search/src/`, `features/portability/src/`
  - `features/organizations/src/test/`, `features/character-classes/src/`, `features/information/src/`, `features/npcs/src/`, `features/player-characters/src/`, `features/locations/src/` (only the branches plan §2.1 requires)
  - `adapters/persistence-sqlite/src/`, `adapters/persistence-sqlite/build.gradle.kts`
  - `adapters/rest/src/`, `adapters/rest/build.gradle.kts`
  - `apps/api/src/`, `apps/api/build.gradle.kts`
  - `format/v2/`
  - `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/concepts/`, `tests/acceptance/features/knowledge/concept-knowledge.feature`, `tests/acceptance/features/information/about-concepts-and-classes.feature`, `tests/acceptance/features/portability/format-v2.feature`
- **Done when:**
  - [ ] `scripts/test.sh core`, `scripts/test.sh features/concepts`, `scripts/test.sh features/knowledge`, `scripts/test.sh adapters/persistence-sqlite`, `scripts/test.sh adapters/rest`, `scripts/test.sh apps/api`, `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0; no `@T02` scenario is `@pending`
  - [ ] `git diff main -- format/v1/` is empty
- **Status:** done

## T03 — Classes backend: description, specializations, format v2 for classes

- **Branch / worktree:** `task/014-world-concepts/03-classes-backend` (create with `scripts/branch.sh task 014-world-concepts 03-classes-backend`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01 and T02 (merged into the session branch)
- **Read first:** spec 014 §2-§5 (FR-013-FR-025, NFR-001-NFR-004); plan 014 §1, §2.4-§2.7, §3, §4, §5, §7; the T02 report; `features/character-classes/` (all); `features/links/src/main/kotlin/` (domain, `Ports.kt`, `CharacterUseCases.kt`, `RelationRowUseCases.kt`, `LinksPorting.kt`, `LinksPortingKeys.kt`, `LinksChecks.kt`, `Errors.kt`); `features/locations/src/main/kotlin/io/github/ertyio/suiterol/features/locations/application/LocationPorting.kt` (its cycle messages); `adapters/persistence-sqlite/src/main/sqldelight/` (`link.sq`, `characterClass.sq`, `relationIndex.sq`, `10.sqm`) and the link and class repositories; `adapters/rest/src/main/kotlin/io/github/ertyio/suiterol/rest/` (`CharacterClassRoutes.kt`, `CharacterClassBody.kt`, `CharacterRoutes.kt`, `RelationRoutes.kt`, `RelationRowBody.kt`, `DeletionRoutes.kt`, `LocationRoutes.kt` (the `location-cycle` problem), `ProblemDetail.kt`); `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Composition.kt`; `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/` (a performance test, `PortabilityRoundTripTest.kt`); the `@T03` scenarios in `tests/acceptance/features/`
- **Scope:**
  - `features/character-classes` (plan §2.4) with tests
  - `features/links` (plan §2.5): `SpecializationGraph`, use cases, the eighth typed kind in rows and search documents, porting of `especializacion_de` and `sobre` with their checks; tests
  - Repository queries for the class description and `specializationEdges` (no new migration: `10.sqm` already has the schema); integration tests
  - REST routes and DTOs of plan §2.6 marked T03, the problem `specialization-cycle` (409, extension `cycle`), with `testApplication` tests; wiring
  - Format v2 for classes (plan §3): regenerate `format/v2/` (`formatUpdate`), the round trip with descriptions, specializations and "Sobre" links to concepts and classes
  - `SpecializationPerformanceTest` (NFR-004): local time in the report; 3× on CI
  - Regenerate `openapi/openapi.json` and `web/src/api/schema.d.ts`
  - Remove `@pending` from every `@T03` scenario once it passes
- **Out of scope:** web (T04, T05); `core/**`; new migrations (report if `10.sqm` lacks something); step definitions (the orchestrator's; report a wrong one with the exact fix).
- **Allowed files:**
  - `features/character-classes/src/`, `features/links/src/`, `features/portability/src/`, `features/knowledge/src/test/`
  - `adapters/persistence-sqlite/src/main/kotlin/`, `adapters/persistence-sqlite/src/main/sqldelight/io/`, `adapters/persistence-sqlite/src/test/`
  - `adapters/rest/src/`
  - `apps/api/src/`
  - `format/v2/`
  - `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/character-classes/specializations.feature`, `tests/acceptance/features/information/about-concepts-and-classes.feature`, `tests/acceptance/features/portability/format-v2.feature`
- **Done when:**
  - [ ] `scripts/test.sh features/character-classes`, `scripts/test.sh features/links`, `scripts/test.sh adapters/persistence-sqlite`, `scripts/test.sh adapters/rest`, `scripts/test.sh apps/api`, `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0; no `@T03` scenario is `@pending`
  - [ ] The report gives the local time of NFR-004
- **Status:** done

## T04 — Web: world concepts

- **Branch / worktree:** `task/014-world-concepts/04-concepts-web` (create with `scripts/branch.sh task 014-world-concepts 04-concepts-web`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T02 (merged: the web client of the concept routes); runs in parallel with T03
- **Read first:** spec 014 §2, FR-001-FR-014, NFR-005, §8; plan 014 §2.6 (routes), §2.8, §4, §8, §9; the T02 report; `web/src/app/` (`CampaignShell.tsx`, `router.tsx`); `web/src/features/organizations/` (all: the template); `web/src/features/character-classes/CharacterClassSheet.tsx`; `web/src/features/information/` (the sheet's "Vincular a…"); `web/src/features/player-characters/PcCommonKnowledge.tsx`; `web/src/features/search/SearchOverlay.tsx`; `web/src/features/campaigns/DeleteCampaignModal.tsx`; `web/src/components/` (`KindIcon.tsx`, `EntitySelect.tsx`, `MentionList.tsx`, `MentionedInBlock.tsx`, `useOpenEntity.ts`, `CommonKnowledgeBlock.tsx`, `InformationBlock.tsx`, `FreeRelationsGroup.tsx`, `SecretPart.tsx`, `DeleteEntityDialog.tsx`); `web/src/features/relations/` (`useEntityIndex.ts`, `EntityLink.tsx`); `web/src/i18n/es.json`; `web/e2e/` (`world-entities.spec.ts`, `common-knowledge.spec.ts`, `information.spec.ts`, `keyboard.ts`); the `@T04` scenarios of `tests/acceptance/features/`
- **Scope:**
  - The concept parts of plan §2.8 (`web/src/features/concepts/`, shell and router, shared components) with the texts of plan §8
  - Grep `CHARACTER_CLASS` and `ORGANIZATION` in `web/src/`; every place that lists entity types gains the concept (badge "Concepto"); the report lists each place changed or left, with why
  - Everything usable with the keyboard only (NFR-005)
  - Vitest tests, one per fixed text; Playwright specs for every `@T04` scenario, walkthrough cases 1-2 included; remove their `@pending`
- **Out of scope:** backend changes (report any gap); the class description, specialization groups and the relations section (T05).
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/concepts/`, `tests/acceptance/features/knowledge/concept-knowledge.feature`, `tests/acceptance/features/information/about-concepts-and-classes.feature`, `tests/acceptance/features/journeys/world-concepts.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0; no `@T04` scenario is `@pending`
- **Status:** done

## T05 — Web: class description, specializations, relations section

- **Branch / worktree:** `task/014-world-concepts/05-classes-web` (create with `scripts/branch.sh task 014-world-concepts 05-classes-web`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T03 and T04 (merged)
- **Read first:** spec 014 §2, FR-013-FR-020, NFR-005, §8; plan 014 §2.6 (routes), §2.8, §4, §8, §9; the T03 and T04 reports; `web/src/features/character-classes/` (all); `web/src/features/relations/` (all); `web/src/components/` (`EntitySelect.tsx`, `CreateEntityContext.tsx`, `RichTextEditor.tsx`, `useAutosaveField.ts`, `SheetGroup.tsx`, `RelationItem.tsx`, `DeleteEntityDialog.tsx`); `web/src/features/organizations/OrgSheet.tsx` (description autosave); `web/src/i18n/es.json`; `web/e2e/` (`character-classes.spec.ts`, `relations-section.spec.ts`, `create-from-selectors.spec.ts`, `keyboard.ts`); the `@T05` scenarios of `tests/acceptance/features/`
- **Scope:**
  - The class and relations parts of plan §2.8 with the texts of plan §8, the cycle-disabled options (FR-017) read from `GET …/specializations` and announced with their reason
  - Everything usable with the keyboard only (NFR-005)
  - Vitest tests, one per fixed text; Playwright specs for every `@T05` scenario, walkthrough case 3 included; remove their `@pending`
- **Out of scope:** backend changes (report any gap); concept components (T04, except a fix the scenarios need, listed in the report).
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/character-classes/specializations.feature`, `tests/acceptance/features/journeys/world-concepts.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0; no `@T05` scenario is `@pending`
  - [ ] `grep -rn "@pending" tests/acceptance/features` finds no `@spec-014` scenario
- **Status:** done

## T06 — Fixes from the CodeRabbit review of PR #23

- **Branch / worktree:** `task/014-world-concepts/06-coderabbit-fixes` (create with `scripts/branch.sh task 014-world-concepts 06-coderabbit-fixes`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01-T05 (merged); added after the review, owner's choice (2026-12-11: "Sigo la recomendación")
- **Read first:** spec 014 FR-003, FR-016-FR-018, FR-021-FR-024, NFR-004; plan 014 §2.6, §3; the files named in each item below and their tests
- **Scope** (each item: fix + a test that fails without the fix, unless it is a test-only item):
  1. `features/portability/.../application/PackageReader.kt` `namedIds`: replace the ids of a message in one pass over the ids found in the original message (a regex over UUIDs and a map lookup); never scan an inserted name again, and do not walk the whole name map for a message with no id. Test: names that contain other entities' ids give a bounded message
  2. OpenAPI metadata: `PUT /character-classes/{classId}/parents/{parentId}` declares only its real responses (no `200`; the "classes in order." text belongs to the `409`), and the `PATCH /character-classes/{classId}` `200` gets its own description (not "description is too long."); see the route KDoc in `adapters/rest/.../CharacterClassRoutes.kt` and `SpecializationBody.kt`. Regenerate `openapi/openapi.json` and `web/src/api/schema.d.ts`
  3. `features/portability/.../domain/CampaignFile.kt`: the help of `formato` says the application writes 2 and reads 1 and 2; regenerate `format/v2/` (`formatUpdate`); `format/v1/` unchanged
  4. `features/links/.../application/LinksChecks.kt` (around line 49-83): skip an `especializacion_de` edge already seen before running the cycle search; keep the duplicate-target errors
  5. `features/concepts/.../application/WorldConceptPorting.kt`: on import, trim and drop repeated types by `NameKey` keeping the first spelling (as the app does); `check()` reports a name that is blank after trimming as an error (message like the existing "nombre" required error)
  6. `apps/api/src/test/.../SpecializationPerformanceTest.kt`: the campaign holds exactly 2 000 specialization links before timing (assert the count); `SearchPerformanceTest.kt`: the new concept queries assert that `results` is non-empty before timing
  7. `adapters/persistence-sqlite/.../concepts/SqliteWorldConceptRepository.kt` `find`: read only the requested concept's types (a filtered query in `worldConcept.sq`; no migration); `all()` keeps its single batched read
  8. `web/src/features/concepts/ConceptSheet.tsx`: after a successful types save, show the types the server returned (e.g. "IDIOMA" becomes "idioma"; "tradicion" beside "tradición" leaves one pill), unless a newer types edit is pending
  9. `web/src/features/character-classes/ClassSpecializations.tsx`: a rejected request (network error) shows an error, and the removal's loading state is cleared in a `finally`
  10. `web/src/features/relations/typedPair.ts` / `RelationDialog.tsx`: "Guardar" is blocked while a marked specialization cannot be resolved (lineage still loading); the save never closes the dialog silently without sending a marked category
  11. `web/src/components/EntitySelect.tsx` (and `ClassCreateModal.tsx`): an existing entity chosen from the duplicate-name dialog obeys `excludeIds` and `disabledReasons` as the option list does
  12. Tests: in `web/e2e/concepts.spec.ts` (pending-save test, ~l.320-345) and `web/e2e/specializations.spec.ts` (~l.125-145), reopen the sheet only after the intercepted write has reached the server (`await route.fetch()` resolved), keeping the browser response gated; in `web/src/components/CommonKnowledge.test.tsx` (~l.450) wait for the knowledge data before asserting the concept case is disabled; in `web/src/features/relations/RelationsTyped.test.tsx` (~l.989-1000) and `web/e2e/specializations.spec.ts` (~l.277-280) find the category buttons by role and accessible name (and `aria-pressed`) instead of `data-testid`
- **Out of scope:** the length of texts after mention rewriting (noted for the end-of-M1a review); organizations, locations and other features' porting; any behaviour change not listed; step definitions.
- **Allowed files:**
  - `features/portability/src/`, `features/links/src/`, `features/concepts/src/`, `features/character-classes/src/`
  - `adapters/rest/src/`, `adapters/persistence-sqlite/src/main/kotlin/`, `adapters/persistence-sqlite/src/main/sqldelight/io/`, `adapters/persistence-sqlite/src/test/`
  - `apps/api/src/`
  - `format/v2/`, `openapi/openapi.json`
  - `web/src/`, `web/e2e/`
- **Done when:**
  - [ ] `scripts/test.sh features/portability`, `features/links`, `features/concepts`, `adapters/persistence-sqlite`, `adapters/rest`, `apps/api`, `web`, then `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0
  - [ ] `git diff cp/014-world-concepts/plan-approved -- format/v1/` is empty
- **Status:** todo
