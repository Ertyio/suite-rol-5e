---
spec: "007"
status: in-progress      # draft | approved | in-progress | done
---

# Tasks — Spec 007 Mentions and deletion

> Each task is a self-contained brief: a sub-agent receives ONLY this block plus
> the files it links. It must be executable without the orchestrator's context.
>
> Common rules for every task: work only in your worktree; do not read, list or open anything outside it
> (secrets live in the main checkout); change only your Allowed files, by any means (no `sed -i`, redirections,
> `tee`, `cp` or `mv` into other files); do not add dependencies beyond those plan §1 assigns to your task (stop
> and report if another seems needed); every new source file starts with `SPDX-License-Identifier:
> AGPL-3.0-or-later`; run `scripts/test.sh` levels in the foreground with the output redirected to a log and
> check `$?`; Node comes from nvm (`source ~/.bashrc >/dev/null 2>&1` before `npm`). Scenario tags and the
> `@pending` rule: plan §4. Routes changed → regenerate `openapi/openapi.json` (`./gradlew openApiUpdate`) and
> `web/src/api/schema.d.ts` (`npm run api:generate` in `web/`). Write the report with
> `scripts/new-doc.sh report 007-mentions-and-deletion Tnn` (≤ 60 lines, with "Agent-introduced assumptions" and
> the file of each of your `@Tnn` scenarios).
>
> Tasks are few and large on purpose (plan §1). Small fixes found at merge time are the orchestrator's.

## T01 — Foundation: entity graph, migration 5, mention core in links, plain-text tokens

- **Branch / worktree:** `task/007-mentions-and-deletion/01-foundation` (create with `scripts/branch.sh task 007-mentions-and-deletion 01-foundation`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** —
- **Read first:** spec 007 §2, FR-003, FR-004, FR-009, FR-012, NFR-001-NFR-003, NFR-007; plan 007 §1, §2.2-§2.4, §3, §4, §5; ADR-0009; `core/entity-graph/`; `features/links/`; `adapters/markdown/`; `adapters/persistence-sqlite/src/main/sqldelight/`; `tests/architecture/`
- **Scope:**
  - `core/entity-graph`: plan §2.2 (`LinkKind.MENTION`, `EntitySummary.updatedAt = null`, `MentionField`), with KDoc and unit tests; update `MODULE.md` and the `.api` dump; only the compile fixes the new values force elsewhere (exhaustive `when`)
  - Migration `5.sqm` with plan §3; `1.sqm`-`4.sqm` untouched; the NFR-003 migration test (a version-4 database with every entity type and link kind migrates to 5 with every row kept)
  - `features/links` (including the self-token rule and the visited set of plan §2.3): `MentionTokens`, `SyncMentions`, `MentionsRenamed`, `RemoveEntityLinks`, `MentionedIn`, `LinkCounts` and the port `MentionedTexts` (plan §2.3), with unit tests over fake ports; the repository operations of plan §3 and their SQL in `link.sq`, with integration tests. Nothing outside `links` calls them yet
  - `adapters/markdown`: tokens in plain text (plan §2.4), with its unit tests
  - Architecture tests keep passing; check that no feature imports `links`
- **Out of scope:** wiring in `apps/api`, routes, the owners of texts (T03, T04); web.
- **Allowed files:**   <!-- enforced by .claude/hooks/guard.mjs: every backtick span in this item is a pattern relative to the
       repository root; * = within one path segment, ** = any depth, {a,b} = alternatives, trailing / = whole folder;
       the task report docs/reports/<scope>/*-T<nn>-report.md is always allowed; use no other backticks in this item -->
  - `core/entity-graph/`, `features/links/src/`, `adapters/markdown/src/`
  - `adapters/persistence-sqlite/src/main/sqldelight/migrations/5.sqm`, `adapters/persistence-sqlite/src/main/sqldelight/**/link.sq`
  - `adapters/persistence-sqlite/src/main/kotlin/**/links/`, `adapters/persistence-sqlite/src/test/`
  - `tests/architecture/`, `adapters/rest/src/main/kotlin/**/*Routes.kt`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
- **Done when:**
  - [ ] `scripts/test.sh core`, `scripts/test.sh features/links`, `scripts/test.sh adapters/persistence-sqlite`, `scripts/test.sh adapters/markdown`, `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0 (earlier scenarios unchanged and passing)
- **Status:** done   <!-- todo | in-progress | review | done | blocked -->

## T02 — Feature files and Cucumber step definitions

- **Branch / worktree:** `task/007-mentions-and-deletion/02-acceptance-scenarios` (create with `scripts/branch.sh task 007-mentions-and-deletion 02-acceptance-scenarios`)
- **Agent / model tier:** test-writer · Sonnet
- **Depends on:** — (runs in parallel with T01)
- **Read first:** spec 007 (all); plan 007 §1, §2.6 (HTTP contracts), §4; US-017, US-021, US-013, US-026; `tests/acceptance/features/`; `tests/acceptance/src/test/kotlin/io/github/ertyio/suiterol/acceptance/`
- **Scope:**
  - The `.feature` files of spec §6, Spanish Gherkin (`# language: es`): the three new files, and new scenarios in `information/information-view.feature`, `information/information.feature`, `search/search.feature` and `journeys/connected-world.feature`; one scenario per title of the §6 table (titles may be refined); tags `@spec-007 @FR-nnn @Tnn @pending` plus `@api` or `@ui`
  - `@Tnn` is the task that implements the scenario:
    - `@T03` (`@api`): FR-001 (except the `@ui` one), "@Nadie no crea nada" (FR-002), FR-003 (except the click), FR-004-FR-010
    - `@T04` (`@api`): FR-011 (counts), FR-012-FR-015
    - `@T05` (`@ui`): the `@ui` scenarios of FR-001-FR-003, and the journey
    - `@T06` (`@ui`): the `@ui` scenarios of FR-011 and FR-014
  - A text with a mention is written in steps as the stored token, e.g. `@[Elira](entity:<id of Elira>)`, built from the ids the steps already keep
  - Step definitions in English Kotlin for every `@api` scenario, using the contracts of plan §2.6, in new steps files per area; reuse `ServerWorld` and the earlier steps
- **Out of scope:** Playwright specs (written by T05 and T06); production code; changing earlier scenarios.
- **Allowed files:**
  - `tests/acceptance/`
- **Done when:**
  - [ ] `scripts/test.sh acceptance` exits 0 (new scenarios are pending; earlier scenarios still run)
  - [ ] Temporarily running without the `@pending` filter compiles every step and fails only on missing endpoints or fields (say so in the report)
- **Status:** done

## T03 — Mentions backend: sync on save, renames, "Mencionada en", suggestions

- **Branch / worktree:** `task/007-mentions-and-deletion/03-mentions-backend` (create with `scripts/branch.sh task 007-mentions-and-deletion 03-mentions-backend`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01, T02
- **Read first:** spec 007 §4 (FR-001-FR-010), NFR-004, §8; plan 007 §1, §2.3, §2.5, §2.6, §4, §5; `features/links/` (T01's use cases); the application layers of `features/{npcs,locations,organizations,player-characters,information}`; `features/search/`; `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Composition.kt`; `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/SearchPerformanceTest.kt`; `adapters/persistence-sqlite/src/main/kotlin/io/github/ertyio/suiterol/adapters/persistencesqlite/search/SqliteSearchIndexStore.kt` (its KDoc on `UNINDEXED` columns); `tests/acceptance/features/mentions/`
- **Scope:**
  - The five owners of long texts (plan §2.3 T03 row): their own `TextMentions` and `EntityRenamed` ports, called inside the write transaction; `RewriteText` without touching `updatedAt` (in `information`, with the display-name cascade of plan §2.3); describers fill `updatedAt`; unit tests with fake ports
  - `features/search`: the name-only mode with `exclude` and `limit` (plan §2.3), unit tests
  - `features/information`: the `entityId` filter also takes the items that mention the entity (FR-008)
  - `apps/api`: wiring of plan §2.5, including `MentionedTexts` over the five `RewriteText` use cases
  - REST (plan §2.6): canonical texts in responses, the search parameters, `GET /entities/{entityId}/mentioned-in`; regenerate the contract files
  - `SearchPerformanceTest` (plan §4): mentions in the seeded texts, a name-only query, the view filtered by an entity, and the rename of an entity mentioned in 200 texts; print the medians
  - Remove `@pending` from the `@T03` scenarios once they pass
- **Out of scope:** deletion of anything (T04); web.
- **Allowed files:**
  - `features/npcs/src/`, `features/locations/src/`, `features/organizations/src/`, `features/player-characters/src/`, `features/information/src/`, `features/search/src/`, `features/links/src/`
  - `adapters/persistence-sqlite/src/main/sqldelight/**/*.sq`, `adapters/persistence-sqlite/src/main/kotlin/`, `adapters/persistence-sqlite/src/test/`
  - `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/mentions/mentions.feature`, `tests/acceptance/features/mentions/references.feature`, `tests/acceptance/features/information/information-view.feature`, `tests/acceptance/features/search/search.feature`, `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh features/links`, `scripts/test.sh features/search`, `scripts/test.sh apps/api`, `scripts/test.sh` and `scripts/test.sh acceptance` exit 0; no `@T03` scenario is `@pending`
  - [ ] The report lists the local medians of every query of the performance test
- **Status:** done

## T04 — Deletion backend: four entity types, impact, information through the same path

- **Branch / worktree:** `task/007-mentions-and-deletion/04-deletion-backend` (create with `scripts/branch.sh task 007-mentions-and-deletion 04-deletion-backend`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T03
- **Read first:** spec 007 §4 (FR-011-FR-015), NFR-004, §8; plan 007 §2.3 (T04 row), §2.6 (impact, delete), §4, §5; `features/links/` (`RemoveEntityLinks`, `LinkCounts`); the application layers of the five owners; `features/locations/` (hierarchy and `LocationRenamedOrMoved`); `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Composition.kt`; `tests/acceptance/features/deletion/deletion.feature`, `tests/acceptance/features/information/information.feature`
- **Scope:**
  - `Delete<Entity>` and `<Entity>DeletionImpact` in `npcs`, `player-characters`, `organizations` and `locations` (both `contained` modes), and `information` through `RemoveEntityLinks`; everything in one transaction; dependent search documents reindexed (an NPC that frequented a deleted location, members of a deleted organization, NPCs of moved-up locations); unit tests with fake ports, including a three-level location tree
  - Repository deletes and their SQL, with integration tests
  - REST and wiring (plan §2.6); regenerate the contract files
  - `SearchPerformanceTest`: delete an entity with 200 mentions and 50 links under 1 s; print the median
  - Remove `@pending` from the `@T04` scenarios once they pass
- **Out of scope:** web; undo; campaign deletion.
- **Allowed files:**
  - `features/npcs/src/`, `features/locations/src/`, `features/organizations/src/`, `features/player-characters/src/`, `features/information/src/`, `features/links/src/`
  - `adapters/persistence-sqlite/src/main/sqldelight/**/*.sq`, `adapters/persistence-sqlite/src/main/kotlin/`, `adapters/persistence-sqlite/src/test/`
  - `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/deletion/deletion.feature`, `tests/acceptance/features/information/information.feature`, `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh apps/api`, `scripts/test.sh features/locations`, `scripts/test.sh features/links`, `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0; no `@T04` scenario is `@pending`
  - [ ] The report lists the deletion median
- **Status:** done

## T05 — Web mentions: the `@` extension and "Mencionada en"

- **Branch / worktree:** `task/007-mentions-and-deletion/05-mentions-web` (create with `scripts/branch.sh task 007-mentions-and-deletion 05-mentions-web`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T03 (runs in parallel with T04)
- **Read first:** spec 007 FR-001-FR-007, NFR-006-NFR-008; plan 007 §1 (dependencies), §2.6, §2.7, §4, §5; `web/src/components/RichTextEditor.tsx`, `web/src/components/richTextExtensions.ts`, `web/src/components/richTextRoundTrip.test.ts`, `web/src/components/InformationBlock.tsx`, `web/src/components/EntitySelect.tsx`, `web/src/components/useAutosaveField.ts`; the four sheets and the information sheet; `tests/acceptance/features/mentions/`, `tests/acceptance/features/journeys/connected-world.feature`
- **Scope:**
  - Add exactly the web dependencies of plan §1 (`@tiptap/extension-mention`, `@tiptap/suggestion` 3.35.1); the npm licence check must pass
  - Vitest tests first: token round trip (plan §4) and existing round trips unchanged; then the `Mention` node, its Markdown tokenizer and serializer, the suggestion list (type badge, name, disambiguator, marks, "Sin resultados", keyboard), clicking a mention, the `entityId` prop, the canonical-text replacement rule (plan §2.7)
  - `web/src/components/MentionedInBlock.tsx` on the NPC, location and organization sheets and the PC tab "Mencionada en (n)", with "Vincular" for information rows
  - Playwright specs for the `@T05` scenarios and the journey; remove their `@pending`
  - Note the production bundle size before and after in the report
- **Out of scope:** deletion (T06); backend changes (report any gap).
- **Allowed files:**
  - `web/package.json`, `web/package-lock.json`, `web/src/components/`, `web/src/i18n/es.json`
  - `web/src/features/npcs/`, `web/src/features/locations/`, `web/src/features/organizations/`, `web/src/features/player-characters/`, `web/src/features/information/`
  - `web/e2e/`, `tests/acceptance/features/mentions/mentions.feature`, `tests/acceptance/features/mentions/references.feature`, `tests/acceptance/features/journeys/connected-world.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0; no `@T05` scenario is `@pending`
  - [ ] The report names every added package and its licence
- **Status:** done

## T06 — Web deletion: the "Eliminar" menu item and the impact dialog

- **Branch / worktree:** `task/007-mentions-and-deletion/06-deletion-web` (create with `scripts/branch.sh task 007-mentions-and-deletion 06-deletion-web`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T04, T05
- **Read first:** spec 007 FR-011-FR-015, NFR-006; plan 007 §2.6 (impact, delete), §2.7; US-021; the four sheets and `web/src/features/information/` (its current delete confirmation); `web/src/components/useInvalidateWorld.ts`; `tests/acceptance/features/deletion/deletion.feature`
- **Scope:**
  - `web/src/components/DeleteEntityDialog.tsx` (plan §2.7), the "Eliminar" item in the menus of the four sheets, and the information sheet switched to the dialog
  - Vitest tests (counts, the location modes and the reloaded impact, cancel, closing the sheet, the form convention); Playwright specs for the `@T06` scenarios; remove their `@pending`
- **Out of scope:** backend changes (report any gap); deleting from list rows; undo.
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/deletion/deletion.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0; no `@T06` scenario is `@pending`
  - [ ] `grep -rn "@pending" tests/acceptance/features` finds no `@spec-007` scenario
- **Status:** done

## T07 — Amendment: entity filter only linked, information last in search

- **Branch / worktree:** `task/007-mentions-and-deletion/07-amendment` (create with `scripts/branch.sh task 007-mentions-and-deletion 07-amendment`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01-T06
- **Read first:** spec 007 FR-008, FR-016, §8 (owner decisions of 2026-12-06), changelog; plan 007 §2.8; spec 006 FR-013, FR-016, FR-018; `features/search/`; `features/information/` (domain, application, the `entityId` filter); `adapters/markdown/`; `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Composition.kt`; `web/src/features/information/InformationPage.tsx`; `tests/acceptance/features/information/information-view.feature`, `tests/acceptance/features/search/search.feature`
- **Scope:**
  - FR-008: the `entityId` filter returns only `ABOUT`-linked items; remove the mention lookup it used if nothing else uses it; unit tests
  - FR-016: the `emphasis` field and the stable partition of plan §2.8, with unit tests (search ranking, bold extraction including a token inside bold, the displayed field and fragment)
  - Web: the "Vínculos" behaviour of plan §2.8 with Vitest tests, and the Playwright spec of the `@T07` `@ui` scenario
  - Step definitions for any new step of the `@T07` scenarios; remove `@pending` from the `@T07` scenarios once they pass
  - `SearchPerformanceTest` must keep passing; regenerate the contract files if routes change
- **Out of scope:** mentions, deletion; any other ranking change.
- **Allowed files:**
  - `features/search/src/`, `features/information/src/`, `features/links/src/`, `adapters/markdown/src/`
  - `adapters/persistence-sqlite/src/`, `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `web/src/features/information/`, `web/src/components/`, `web/src/i18n/es.json`, `web/e2e/`
  - `tests/acceptance/features/information/information-view.feature`, `tests/acceptance/features/search/search.feature`, `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh features/search`, `scripts/test.sh features/information`, `scripts/test.sh adapters/markdown`, `scripts/test.sh apps/api`, `scripts/test.sh web`, `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0; no `@T07` scenario is `@pending`
- **Status:** todo
