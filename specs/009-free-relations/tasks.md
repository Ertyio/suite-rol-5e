---
spec: "009"
status: in-progress      # draft | approved | in-progress | done
---

# Tasks — Spec 009 Free relations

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
> failure: rerun once before reporting it. Write the report with `scripts/new-doc.sh report 009-free-relations
> Tnn` (≤ 60 lines, with "Agent-introduced assumptions" and the file of each of your `@Tnn` scenarios).
>
> Tasks are few and large on purpose (plan §1). Small fixes found at merge time are the orchestrator's.

## T01 — Backend foundation: entity graph, migration 7, free relations in links

- **Branch / worktree:** `task/009-free-relations/01-foundation` (create with `scripts/branch.sh task 009-free-relations 01-foundation`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** —
- **Read first:** spec 009 §2, §4 (all FRs), NFR-001-NFR-003, §8; plan 009 §1, §2.1, §2.2, §3, §4, §5; ADR-0009 §2; `core/entity-graph/`; `features/links/` (domain, `Ports.kt`, `MentionUseCases.kt`: `LinkCounts`, `RemoveEntityLinks`; `MembershipUseCases.kt` as the pattern for a reindex port); `adapters/persistence-sqlite/src/main/sqldelight/` (migrations, `link.sq`); `adapters/persistence-sqlite/src/main/kotlin/` (`SqliteLinkRepository`); the migration test of spec 008 in `adapters/persistence-sqlite/src/test/`
- **Scope:**
  - `core/entity-graph`: `LinkKind.FREE_RELATION` (plan §2.1), with KDoc and a unit test; update `MODULE.md` and the `.api` dump; only the compile fixes the new value forces elsewhere (exhaustive `when`); list them in the report
  - Migration `7.sqm` with plan §3; `1.sqm`-`6.sqm` untouched; the NFR-003 migration test (a version-6 database with every entity type and link kind migrates to 7 with every row kept)
  - `features/links`: the domain, use cases and ports of plan §2.2, including the "Changed" row (`LinkImpact.freeRelations`, `RemoveEntityLinks` reindexing the other ends through `RelationEndsChanged`, `insertIfAbsent` rejecting `FREE_RELATION`), with unit tests over fakes (plan §4)
  - `SqliteFreeRelationRepository` with its SQL in a new `freeRelation.sq`, and the category deletion in the existing deletion of every link of an entity; integration tests
  - Nothing is wired in `apps/api` beyond what compiles: the new constructor parameters of `LinkCounts` and `RemoveEntityLinks` get a no-op or the existing reindexer in `Composition.kt`, and the report says which
- **Out of scope:** routes, the search decorator, the performance test (T03); web.
- **Allowed files:**   <!-- enforced by .claude/hooks/guard.mjs: every backtick span in this item is a pattern relative to the
       repository root; * = within one path segment, ** = any depth, {a,b} = alternatives, trailing / = whole folder;
       the task report docs/reports/<scope>/*-T<nn>-report.md is always allowed; use no other backticks in this item -->
  - `core/entity-graph/`, `features/links/src/`
  - `adapters/persistence-sqlite/src/main/sqldelight/migrations/7.sqm`, `adapters/persistence-sqlite/src/main/sqldelight/**/{freeRelation,link}.sq`
  - `adapters/persistence-sqlite/src/main/kotlin/`, `adapters/persistence-sqlite/src/test/`
  - `tests/architecture/`, `adapters/rest/src/main/kotlin/**/*.kt`, `apps/api/src/main/kotlin/**/*.kt`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
- **Done when:**
  - [ ] `scripts/test.sh core`, `scripts/test.sh features/links`, `scripts/test.sh adapters/persistence-sqlite`, `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0 (earlier scenarios unchanged and passing)
  - [ ] The report lists every file outside `features/links` and the persistence adapter that changed only for a compile fix or a placeholder wiring
- **Status:** done   <!-- todo | in-progress | review | done | blocked -->

## T02 — Feature files and Cucumber step definitions

- **Branch / worktree:** `task/009-free-relations/02-acceptance-scenarios` (create with `scripts/branch.sh task 009-free-relations 02-acceptance-scenarios`)
- **Agent / model tier:** test-writer · Sonnet
- **Depends on:** — (runs in parallel with T01)
- **Read first:** spec 009 (all); plan 009 §1, §2.4 (HTTP contracts), §4, §9; US-018; `tests/acceptance/features/`; `tests/acceptance/src/test/kotlin/io/github/ertyio/suiterol/acceptance/`
- **Scope:**
  - The `.feature` files of spec §6, Spanish Gherkin (`# language: es`): `relations/free-relations.feature`, `journeys/free-relations.feature`, and new scenarios in `deletion/deletion.feature` and `search/search.feature`; one scenario per title of the §6 table (titles may be refined); tags `@spec-009 @FR-nnn @Tnn @pending` plus `@api` or `@ui`
  - `@Tnn` is the task that implements the scenario: `@T03` for every `@api` scenario; `@T04` for every `@ui` scenario and the journey
  - Fixed texts and values to use: the twelve categories of FR-016 in order; the validities "Vigente", "Pasada", "Futura", "Sin indicar" (API `CURRENT`, `PAST`, `FUTURE`, `UNSPECIFIED`); the empty texts of FR-010; the read-from-an-end texts of spec §4 ("hermana de: Varo", "hermano de: Elira", "Elira → hermana de"); the problem types `same-entity` and `duplicate-relation`
  - FR-018 scenarios check that searching the label finds both ends as read from each (the inverse label for the target), and that searching the other end's name does not find an entity through its relation
  - FR-002 includes a duplicate that differs only in case and accents
  - Step definitions in English Kotlin for every `@api` scenario, using the contracts of plan §2.4, in a new steps file; reuse `ServerWorld` and the earlier steps
- **Out of scope:** Playwright specs (written by T04); production code; changing earlier scenarios.
- **Allowed files:**
  - `tests/acceptance/`
- **Done when:**
  - [ ] `scripts/test.sh acceptance` exits 0 (new scenarios are pending; earlier scenarios still run)
  - [ ] Temporarily running without the `@pending` filter compiles every step and fails only on missing endpoints or fields (say so in the report)
- **Status:** done

## T03 — Backend wiring: routes, search, deletion impact, performance

- **Branch / worktree:** `task/009-free-relations/03-backend` (create with `scripts/branch.sh task 009-free-relations 03-backend`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01, T02
- **Read first:** spec 009 §4, NFR-004, NFR-005, §8; plan 009 §1, §2.2-§2.4, §4, §5, §9; `features/links/` (T01); `features/search/src/main/`; `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Composition.kt` (`indexEntity`, `SearchReindexer`, `CampaignWiring`); `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/SearchPerformanceTest.kt`; `adapters/rest/src/main/kotlin/io/github/ertyio/suiterol/rest/` (`RelationRoutes.kt` and `DeletionRoutes.kt` as patterns; `ProblemDetail.kt`); the T02 feature files
- **Scope:**
  - `apps/api`: the wiring of plan §2.3 (use cases, `EntitySummaries` over the describers, `RelationEndsChanged` → `SearchReindexer`, the search decorator on `indexEntity` read lazily, `TransactionRunner`); a `CompositionTest` case: a document of each type carries `relations` after a relation is created
  - `features/search`: the field `relations` as `matchedField` with its fragment, not weak (plan §2.3)
  - REST (plan §2.4) in new `FreeRelationRoutes.kt` and `FreeRelationBody.kt`; the impact's `links.freeRelations`; the problem types `same-entity` and `duplicate-relation`; regenerate the contract files
  - `SearchPerformanceTest` (plan §4): seed 1,000 free relations with 300 distinct labels; measure the list (unfiltered and filtered by one entity) and the label suggestions; print the medians; limits as NFR-004, 3× on CI
  - Remove `@pending` from the `@T03` scenarios once they pass
- **Out of scope:** web; schema changes (report a gap instead); changes to typed links.
- **Allowed files:**
  - `features/links/src/`, `features/search/src/`
  - `adapters/persistence-sqlite/src/main/sqldelight/**/freeRelation.sq`, `adapters/persistence-sqlite/src/main/kotlin/`, `adapters/persistence-sqlite/src/test/`
  - `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/relations/free-relations.feature`, `tests/acceptance/features/deletion/deletion.feature`, `tests/acceptance/features/search/search.feature`, `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh features/links`, `scripts/test.sh features/search`, `scripts/test.sh apps/api`, `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0; no `@T03` scenario is `@pending`
  - [ ] The report lists the local medians of the performance test
- **Status:** done

## T04 — Web: the "Relaciones" section, the dialog, the hint and the journey

- **Branch / worktree:** `task/009-free-relations/04-web` (create with `scripts/branch.sh task 009-free-relations 04-web`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T03 (the typed web client needs the routes T03 regenerates)
- **Read first:** spec 009 §4 (all FRs), NFR-006, §8; plan 009 §2.4, §2.5, §5, §9; `web/src/app/CampaignShell.tsx`, `web/src/app/router.tsx`; `web/src/features/information/` (the pattern for a section with filters); `web/src/components/` (`EntitySelect`, `RichTextEditor`, with no `campaignId` so it offers no `@`, `DeleteEntityDialog`, `RolesInput` as the pattern for chips with suggestions); `web/src/features/search/SearchOverlay.tsx`; the typed-link routes in `web/src/api/schema.d.ts` (memberships, NPC and PC frequents, "opera en"); `tests/acceptance/features/relations/free-relations.feature`, `tests/acceptance/features/journeys/free-relations.feature`
- **Scope:**
  - `web/src/features/relations/` (plan §2.5): `RelationsPage` with the filters in the URL and the empty texts; `RelationRow` with its header, body, star, "Editar" and "×" with its confirmation, read from the filtered entity; `RelationDialog` with "Enriquecer", "Invertir sentido", the label suggestions (each with its inverse as a hint, filling only its field), the categories input and `TypedRelationHint` (the four names in the direction of the typed link, plan §1)
  - The navigation entry "Relaciones" after "Información" and its route
  - `EntitySelect`: the `entity` kind with six types and their badges, without breaking its current uses
  - `DeleteEntityDialog`: the line "N relaciones libres"; the search field label "relaciones"
  - Everything usable with the keyboard only (NFR-006)
  - Vitest tests for each; Playwright specs for the `@T04` scenarios and the journey; remove their `@pending`
- **Out of scope:** showing relations on sheets and every part of spec 010; backend changes (report any gap).
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/relations/free-relations.feature`, `tests/acceptance/features/journeys/free-relations.feature`, `tests/acceptance/features/deletion/deletion.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0; no `@T04` scenario is `@pending`
  - [ ] `grep -rn "@pending" tests/acceptance/features` finds no `@spec-009` scenario
- **Status:** done

## T05 — Changes after the manual test: reading from the other end, similar labels, search separator

- **Branch / worktree:** `task/009-free-relations/05-manual-test-changes` (create with `scripts/branch.sh task 009-free-relations 05-manual-test-changes`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T04
- **Read first:** spec 009 FR-002, FR-012, FR-018, FR-020, §8, §10 (last entry); plan 009 §2.2, §8 (rows FR-012, FR-018, FR-020), §9; `features/links/` (`UpdateFreeRelation`, its tests); `adapters/rest/src/main/kotlin/io/github/ertyio/suiterol/rest/FreeRelationRoutes.kt`, `ProblemDetail.kt`; `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Composition.kt` (the search decorator); `web/src/features/relations/`; `web/e2e/relations.spec.ts`; `tests/acceptance/src/test/kotlin/` (the free-relation steps); the `@T05` scenarios of `tests/acceptance/features/relations/free-relations.feature` and `tests/acceptance/features/search/search.feature`
- **Scope:**
  - `invert` (FR-012): swaps the ends and the label with the inverse label; without an inverse label 400 `no-inverse-label`; duplicate rule on the result; both ends reindexed; unit tests updated (no test deleted or weakened: tests of the old behaviour are rewritten for the new one)
  - The `relations` search field joins the labels with " | " (FR-018)
  - Web: the dialog action "Leer desde el otro extremo", offered only with an inverse label (FR-012); the FR-020 warning in create and edit, read from "Desde", not blocking, not comparing a relation with itself
  - Steps: the step "leo desde el otro extremo la relación …" and the `@ui` steps; Vitest tests (the action, the warning: contains, contained, equal ignoring case is not warned here, other pair, itself); Playwright specs for the `@ui` `@T05` scenarios; remove `@pending` from every `@T05` scenario of spec 009
- **Out of scope:** typed links in the section (interface only; product discussion before spec 010); other changes.
- **Allowed files:**
  - `features/links/src/`, `features/search/src/`, `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/src/test/kotlin/`, `tests/acceptance/features/relations/free-relations.feature`, `tests/acceptance/features/search/search.feature`
- **Done when:**
  - [ ] `scripts/test.sh features/links`, `scripts/test.sh apps/api`, `scripts/test.sh web`, `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0; no `@T05` scenario of spec 009 is `@pending`
- **Status:** done
