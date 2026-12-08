---
spec: "010"
status: in-progress     # draft | approved | in-progress | done
---

# Tasks — Spec 010 Relations section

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
> failure: rerun once before reporting it. Write the report with `scripts/new-doc.sh report 010-relations-section
> Tnn` (≤ 60 lines, with "Agent-introduced assumptions" and the file of each of your `@Tnn` scenarios).
>
> Spec 010 FR-011 changes on purpose what the spec 009 FR-018 scenarios and tests check (entities found by the labels
> of their relations). Rewriting those tests for the new behaviour is not weakening them; list every one you rewrite
> in your report.
>
> Tasks are few and large on purpose (plan §1). Small fixes found at merge time are the orchestrator's.

## T01 — Backend foundation: rows, typed kinds, relation documents, relation index, migration 8

- **Branch / worktree:** `task/010-relations-section/01-foundation` (create with `scripts/branch.sh task 010-relations-section 01-foundation`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** —
- **Read first:** spec 010 §2, §4 (all FRs and the readings table), NFR-001-NFR-003, §8; plan 010 §1, §2.1-§2.4, §3, §4, §5, §9; spec 009 FR-010 (order); `features/links/` (domain, `Ports.kt`, `FreeRelationUseCases.kt`, and every typed-link writer: `LinkUseCases.kt`, `CharacterUseCases.kt`, `AttitudeUseCases.kt`, `MembershipUseCases.kt`, `MentionUseCases.kt`); `features/locations/src/main/` (`LocationUseCases.kt`, `Ports.kt`); `features/search/src/main/`; `adapters/persistence-sqlite/src/main/` (migrations, `link.sq`, `SqliteSearchIndexStore.kt`, `CampaignDatabases.kt`, `SqliteDatabases.kt`); `adapters/persistence-sqlite/src/test/` (`Migration7Test.kt` as the pattern); `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Composition.kt` (only to keep it compiling)
- **Scope:**
  - `features/links` (plan §2.1): `TypedRelationKind` with the exact readings of spec §4; `TypedRelation`, `RelationRow`, `RelationRowFilter`, `RelationSearchText`; `ListRelationRows` with the merge, filters and order; `RelationSearchDocuments` (`between`, `involving`, `all`); `RelationsChanged` called by every writer of plan §2.1 (grep `insertIfAbsent`, `delete(` and `updateAttitude` in the application layer and list every call site in the report, with the port called or why not); the `LocationTree` additions; `LinkRepository.ofKinds`; unit tests over fakes (plan §4)
  - Keep `FreeRelationLabels`, `RelationEndsChanged` and the `relations` decorator for now: T03 removes them. Free-relation writers call both the old port and `RelationsChanged`
  - `features/locations`: only a read-only use case for every location with `parentId` and `updatedAt`, if none exists (plan §2.2), with its unit test
  - `features/search` (plan §2.3): `RelationDocument`, `RelationHit`, `RelationIndexStore`, `IndexRelations`, the sealed `SearchResult` (`EntityResult`, `RelationResult`) and the relation hits of `SearchEntities` with the merge order of plan §1; unit tests. Keep `RELATIONS_FIELD` (T03 removes it)
  - Persistence (plan §2.4, §3): `8.sqm`; `1.sqm`-`7.sqm` untouched; `SqliteRelationIndexStore` with its integration tests; the `ofKinds` query in `link.sq`; `CampaignConnection.migratedFrom` with a test; the migration test 7 → 8 (a version-7 database with free relations and typed links keeps every row; the new tables exist and are empty)
  - Wiring only as far as the build needs it: new constructor parameters get a no-op in `Composition.kt`, the REST search route maps `EntityResult` as today and drops relation results; the report lists every such placeholder
- **Out of scope:** routes and DTO changes, the real wiring, the rebuild, the performance test (T03); web; removing the spec 009 search field (T03).
- **Allowed files:**   <!-- enforced by .claude/hooks/guard.mjs: every backtick span in this item is a pattern relative to the
       repository root; * = within one path segment, ** = any depth, {a,b} = alternatives, trailing / = whole folder;
       the task report docs/reports/<scope>/*-T<nn>-report.md is always allowed; use no other backticks in this item -->
  - `features/links/src/`, `features/locations/src/`, `features/search/src/`
  - `adapters/persistence-sqlite/src/main/sqldelight/migrations/8.sqm`, `adapters/persistence-sqlite/src/main/sqldelight/**/{link,relationIndex}.sq`
  - `adapters/persistence-sqlite/src/main/kotlin/`, `adapters/persistence-sqlite/src/test/`
  - `tests/architecture/`, `adapters/rest/src/main/kotlin/**/*.kt`, `apps/api/src/main/kotlin/**/*.kt`, `apps/api/src/test/kotlin/**/*.kt`
- **Done when:**
  - [x] `scripts/test.sh features/links`, `scripts/test.sh features/locations`, `scripts/test.sh features/search`, `scripts/test.sh adapters/persistence-sqlite`, `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0 (earlier scenarios unchanged and passing)
  - [x] The report lists every typed-link writer and the port it calls, and every placeholder wiring outside the features and the persistence adapter
- **Status:** done   <!-- todo | in-progress | review | done | blocked -->

## T02 — Feature files and Cucumber step definitions

- **Branch / worktree:** `task/010-relations-section/02-acceptance-scenarios` (create with `scripts/branch.sh task 010-relations-section 02-acceptance-scenarios`)
- **Agent / model tier:** test-writer · Sonnet
- **Depends on:** — (runs in parallel with T01)
- **Read first:** spec 010 (all); plan 010 §1, §2.6 (HTTP contracts), §4, §8 (every row), §9; US-034; spec 009 FR-018 and its scenarios in `tests/acceptance/features/search/search.feature`; `tests/acceptance/features/relations/free-relations.feature`; `tests/acceptance/features/links/` (how typed links are created in steps); `tests/acceptance/src/test/kotlin/io/github/ertyio/suiterol/acceptance/` (`FreeRelationSteps.kt`, `SearchSteps.kt`, `ServerWorld.kt`)
- **Scope:**
  - New files `relations/relations-section.feature` and `journeys/relations-section.feature`, and new scenarios in `search/search.feature`, Spanish Gherkin (`# language: es`): one scenario per row of plan §8 (titles may be refined; tell the orchestrator the final titles in the report); tags `@spec-010 @FR-nnn @Tnn @pending` plus `@api` or `@ui`
  - `@Tnn` is the task that implements the scenario, as plan §8 says: `@T03` for every `@api` scenario; `@T04` for every `@ui` scenario and the journey
  - Fixed texts and values: the readings of spec §4 (both columns, exact); the API kinds `MEMBER_OF`, `FREQUENTS`, `KNOWS`, `OPERATES_IN`, `INSIDE`, `ATTITUDE_TOWARDS`, `ROLE`; `kind` `ALL`, `FREE`, `TYPED`; `type=RELATION`; the UI texts of plan §8 last column and plan §9
  - FR-003 includes a free relation stored the other way round (its own row; the typed link keeps its own row too); FR-010 includes "hermano de Elira", "hermano de" and "Elira" alone (no relation); FR-011 includes a result read from the target (inverse label) and from a typed reading from the target ("tiene como miembro")
  - Rewrite the spec 009 FR-018 scenarios of `search.feature` for FR-011: an entity is no longer found by its relations' labels; the relation is found instead. Retag them `@spec-010 @FR-011 @T03 @pending` (the `@ui` one `@T04`), keep the spec 009 tag for history, and list each in the report with its old and new title
  - Step definitions in English Kotlin for every `@api` scenario, using the contracts of plan §2.6, in a new `RelationSectionSteps.kt`; reuse `ServerWorld` and the earlier steps (typed links are created through their existing routes)
- **Out of scope:** Playwright specs (written by T04); production code; the spec 009 steps that read `GET /relations` (T03 adapts them); the empty texts of spec 009 scenarios (T04).
- **Allowed files:**
  - `tests/acceptance/features/relations/relations-section.feature`, `tests/acceptance/features/journeys/relations-section.feature`, `tests/acceptance/features/search/search.feature`
  - `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [x] `scripts/test.sh acceptance` exits 0 (new and rewritten scenarios are pending; the others still run)
  - [x] Temporarily running without the `@pending` filter compiles every step and fails only on missing endpoints or fields (say so in the report)
- **Status:** done

## T03 — Backend wiring: relation index, rows and search routes, performance

- **Branch / worktree:** `task/010-relations-section/03-backend` (create with `scripts/branch.sh task 010-relations-section 03-backend`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01, T02
- **Read first:** spec 010 §4, NFR-002-NFR-004, §8; plan 010 §1, §2 (all), §4, §5, §9; the T01 report; `features/links/`, `features/search/` (T01); `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Composition.kt` (`indexEntity`, `withRelations`, `SearchReindexer`, `renamed`, `LocationRenamedOrMoved`, `RemoveEntityLinks`, `inCampaign`); `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/` (`CompositionTest.kt`, `SearchPerformanceTest.kt`); `adapters/rest/src/main/kotlin/io/github/ertyio/suiterol/rest/` (`FreeRelationRoutes.kt`, `FreeRelationQuery.kt`, `SearchRoutes.kt`, `ProblemDetail.kt`); `web/src/features/relations/`, `web/src/features/search/SearchOverlay.tsx` (only for the compile fix); the T02 feature files
- **Scope:**
  - `apps/api` (plan §2.5): `ListRelationRows`, `RelationSearchDocuments`, `IndexRelations` and their triggers (`RelationsChanged`, rename, move, deletion); the rebuild on the first use after migrating from 7, once; `SearchEntities` with the relation store; remove `withRelations`, `FreeRelationLabels`, `RelationEndsChanged` and `RELATIONS_FIELD` (plan §2.1, §2.3), rewriting their tests for the new behaviour
  - `CompositionTest`: a rename, a disambiguator change, a move, a typed-link write of each family, an inversion and a deletion update the relation index; a campaign migrated from 7 (set `user_version` to 7 and drop the two new tables) finds its relations after reopening, and the rebuild runs once (NFR-002)
  - REST (plan §2.6): `GET /relations` returns rows with the new parameters; `GET /search` accepts `type=RELATION` and returns relation results; regenerate the contract files
  - Web compile fix only: the section keeps working on rows (it renders the rows that have a free relation, as before); the search overlay skips relation results. No new UI (T04)
  - Adapt the spec 009 steps that read `GET /relations` to the row shape, without changing what they check
  - `SearchPerformanceTest` (NFR-003): add 1,000 typed links; measure the list (unfiltered and filtered by one entity), relation search queries and a rename of an entity with 200 relations; print the medians; limits as NFR-003, 3× on CI
  - Remove `@pending` from the `@T03` scenarios once they pass
- **Out of scope:** the web UI of spec 010 (T04); schema changes (report a gap instead); changes of typed-link routes.
- **Allowed files:**
  - `features/links/src/`, `features/locations/src/`, `features/search/src/`
  - `adapters/persistence-sqlite/src/main/kotlin/`, `adapters/persistence-sqlite/src/test/`, `adapters/persistence-sqlite/src/main/sqldelight/**/relationIndex.sq`
  - `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `web/src/features/relations/`, `web/src/features/search/`
  - `tests/acceptance/features/relations/relations-section.feature`, `tests/acceptance/features/search/search.feature`, `tests/acceptance/features/relations/free-relations.feature`, `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [x] `scripts/test.sh features/links`, `scripts/test.sh features/search`, `scripts/test.sh apps/api`, `scripts/test.sh`, `scripts/test.sh web`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0; no `@T03` scenario is `@pending`
  - [x] The report lists the local medians of the performance test and every rewritten spec 009 test
- **Status:** done

## T04 — Web: typed chips, filters, typed links in the dialog, relations in search, journey

- **Branch / worktree:** `task/010-relations-section/04-web` (create with `scripts/branch.sh task 010-relations-section 04-web`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T03 (the typed web client needs the routes T03 regenerates)
- **Read first:** spec 010 §4 (all FRs and the readings table), NFR-005, §8; plan 010 §2.6, §2.7, §5, §8, §9; `web/src/features/relations/` (all); `web/src/features/search/SearchOverlay.tsx`; the attitude editor of the NPC sheet and the PC sheet's highlight (to reuse texts, not to change them); `web/src/app/router.tsx`; `web/src/i18n/es.json`; the typed-link and location routes in `web/src/api/schema.d.ts`; `web/e2e/relations.spec.ts`, `web/e2e/search.spec.ts`; the `@T04` scenarios of `tests/acceptance/features/relations/relations-section.feature`, `tests/acceptance/features/journeys/relations-section.feature` and `tests/acceptance/features/search/search.feature`
- **Scope:**
  - `RelationsPage` and `RelationRow` (plan §2.7): typed chips (FR-002), typed-only rows, reading from the filtered entity with the readings of spec §4, the "De ficha" group in the category filter and the "Clase" filter in the URL (FR-004), "Aún no hay relaciones" (FR-006, also in the spec 009 scenarios and tests that show the old text)
  - Row body actions: "Editar actitud" with an `AttitudeDialog`, and "Quitar" with its confirmation showing the typed link as a row header (FR-008); "dentro de" is removed with the location `PATCH` and `parentId: null`
  - `RelationDialog` (create): the line "Relación de ficha:" with the rules of FR-007 and plan §2.7, the attitude value first for "actitud hacia", and the FR-009 notice with the sentences of plan §9
  - `SearchOverlay`: the filter "Relaciones", relation results with the badge "Relación", typed chips and "Borrador", opening the section filtered by both ends (FR-011); remove the field label "relaciones"
  - Everything usable with the keyboard only (NFR-005)
  - Vitest tests (plan §4), including one that compares the readings in `es.json` with the spec §4 table; Playwright specs for the `@T04` scenarios and the journey; remove their `@pending`
- **Out of scope:** typed links on the sheets and every part of spec 011 `contextual-navigation`; the typed-relation hint when editing (spec §3); backend changes (report any gap).
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/relations/relations-section.feature`, `tests/acceptance/features/journeys/relations-section.feature`, `tests/acceptance/features/search/search.feature`, `tests/acceptance/features/relations/free-relations.feature`, `tests/acceptance/features/deletion/deletion.feature`
- **Done when:**
  - [x] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0; no `@T04` scenario is `@pending`
  - [x] `grep -rn "@pending" tests/acceptance/features` finds no `@spec-010` scenario
- **Status:** done

## T05 — Changes after the manual test: the whole line, basic categories, typed links by pair

- **Branch / worktree:** `task/010-relations-section/05-manual-test-changes` (create with `scripts/branch.sh task 010-relations-section 05-manual-test-changes`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T04
- **Read first:** spec 010 §4 ("Line of a row", FR-002-FR-011), §8 (the items after the manual test), §10 (last entry); plan 010 §2.1, §2.6, §2.7, §8 (rows dated 2026-12-08), §9 (to the end); `features/links/src/main/kotlin/io/github/ertyio/suiterol/features/links/application/RelationRowUseCases.kt` and its tests; the relation result mapping in `adapters/rest/src/main/kotlin/io/github/ertyio/suiterol/rest/SearchRoutes.kt`; `web/src/features/relations/` (all); `web/src/features/search/SearchOverlay.tsx`; `web/e2e/relations-section.spec.ts`, `web/e2e/relations.spec.ts`, `web/e2e/search.spec.ts`; `tests/acceptance/features/relations/relations-section.feature`, `tests/acceptance/features/search/search.feature`, `tests/acceptance/features/relations/free-relations.feature`, `tests/acceptance/features/journeys/relations-section.feature`; `tests/acceptance/src/test/kotlin/` (`RelationSectionSteps.kt`, `RelationSearchSteps.kt`)
- **Scope:**
  - Backend (FR-003, FR-011): a typed link joins, as a chip, every free row of its pair in either stored direction, and has its own row only when the pair has no free relation; a free relation's search result carries the typed link of its pair whatever the direction. Unit tests; adapt the `@api` scenarios and steps that check the old "stored direction" rule (spec §8, the struck item) and list them; regenerate the contract only if it changes
  - Rows: the whole line in every row, both ends as links, starting with the filtered entity and using its reading ("Line of a row"); typed chips read from the row's first entity. This replaces the spec 009 forms "hermana de: Varo" and "Elira → hermana de" in the section; rewrite the tests that check them (list each in the report)
  - Filters (FR-004): with "Clase" = "De ficha" the category filter offers only the typed kinds; with "Libres", only the free categories; remove the group heading "De ficha" from the category dropdown (the typed kinds stay first, with their icon)
  - Dialog (FR-007, FR-009): the "Categorías" field offers first the typed kind the pair admits (either direction) as a basic category named with its reading from "Desde", then the free ones; an existing typed link of the pair shows marked; saving creates the free relation (with a label) and the newly marked typed link through its existing route (in the right direction), and deletes an unmarked existing one after a confirmation that names it; the label is optional when a basic category is marked; "actitud hacia" shows "Valor" (required) and "Nota" in the dialog; the "Dentro de" rule of FR-007; the FR-009 notice stays, read from "Desde"; after "Leer desde el otro extremo" the typed chip stays, read from the new first entity
  - Remove the "Relación de ficha:" buttons, the separate `AttitudeDialog` flow and the row actions "Editar actitud" and "Quitar" (FR-008); every row has "Editar" and "×": a typed-only row's "Editar" opens the dialog with an empty label, and "×" on it confirms showing the row's line and deletes its typed link
  - The spec 009 FR-017 hint marks the basic category instead of creating the typed link at once (spec §8)
  - Update the `@ui` scenarios of spec 010 to the new behaviour (titles of spec §6), tagged `@T05`, with their Playwright specs; Vitest tests for each rule above and each fixed text; keyboard only (NFR-005); remove `@pending` from every `@T05` scenario
- **Out of scope:** typed links on the sheets (spec 011); changes to the link model or the typed-link routes; search ranking.
- **Allowed files:**
  - `features/links/src/`, `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/src/test/kotlin/`
  - `tests/acceptance/features/relations/relations-section.feature`, `tests/acceptance/features/search/search.feature`, `tests/acceptance/features/relations/free-relations.feature`, `tests/acceptance/features/journeys/relations-section.feature`, `tests/acceptance/features/journeys/free-relations.feature`, `tests/acceptance/features/deletion/deletion.feature`
- **Done when:**
  - [x] `scripts/test.sh features/links`, `scripts/test.sh web`, `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0; no `@T05` scenario is `@pending`
  - [x] The report lists every spec 009 or spec 010 test rewritten for the new rules (old → new)
- **Status:** done

## T06 — Review fixes: a durable relation index rebuild, and no old "relations" field

- **Branch / worktree:** `task/010-relations-section/06-review-fixes` (create with `scripts/branch.sh task 010-relations-section 06-review-fixes`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T05
- **Read first:** `docs/reports/010-relations-section/2026-12-08-all-review.md` (F1, F2); spec 010 FR-011, NFR-002; plan 010 §2.4, §2.5, §9; `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Composition.kt` (`wiringOf`, `rebuiltFor`, `relationIndexing`); `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/CompositionTest.kt` (the migrated-campaign test); `features/search/src/main/` (`SearchIndexStore`, `RelationIndexStore`, `IndexRelations`); `adapters/persistence-sqlite/src/main/kotlin/` (`SqliteSearchIndexStore`, `SqliteRelationIndexStore`, `CampaignDatabases`); `features/search/src/test/kotlin/io/github/ertyio/suiterol/features/search/SearchEntitiesTest.kt` (around line 360)
- **Scope:**
  - F2: the rebuild no longer depends on the in-memory connection. On the first use of each connection by `apps/api`, whatever path opened or migrated the database, check the data: when the relation index is empty and the campaign has relations (free relations, typed links or a location with a parent), rebuild it in one transaction. Remember the check per connection only after it succeeded, so an interrupted or failed rebuild runs again on the next use. The check must stay cheap for an empty campaign and for one whose index is built (one indexed query; no full read of the relations unless the index is empty)
  - F1: the same rebuild removes every `relations` field row left in `search_entry` by spec 009 (a new `SearchIndexStore` method, raw SQL in the adapter), so FR-011 holds for old campaigns. Rewrite the test that asserts the old field is still searchable (`SearchEntitiesTest.kt` around line 360) for the new behaviour, and list it
  - Tests: a campaign migrated through `OpenCampaign` or the campaign details (`GetCampaign`), then another campaign used, then back: its relations are found; a rebuild that throws is retried on the next use; after the rebuild of a spec 009 campaign, searching a relation label finds the relation and no entity through the old field; an empty campaign and a built index do not rebuild
  - Remove `migratedFrom` and `rebuiltFor` if nothing needs them any more, with their tests rewritten
- **Out of scope:** schema changes (no `9.sqm`); web; anything outside F1 and F2.
- **Allowed files:**
  - `apps/api/src/`, `features/search/src/`, `features/links/src/`
  - `adapters/persistence-sqlite/src/main/kotlin/`, `adapters/persistence-sqlite/src/test/`, `adapters/persistence-sqlite/src/main/sqldelight/**/{search,relationIndex}.sq`
- **Done when:**
  - [ ] `scripts/test.sh features/search`, `scripts/test.sh adapters/persistence-sqlite`, `scripts/test.sh apps/api`, `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0
  - [ ] The report lists every rewritten test (old → new) and the local medians of the performance test
- **Status:** in-progress
