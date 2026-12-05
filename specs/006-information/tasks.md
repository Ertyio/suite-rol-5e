---
spec: "006"
status: done             # draft | approved | in-progress | done
---

# Tasks — Spec 006 Information

> Each task is a self-contained brief: a sub-agent receives ONLY this block plus
> the files it links. It must be executable without the orchestrator's context.
>
> Common rules for every task: work only in your worktree; do not read, list or open anything outside it
> (secrets live in the main checkout); do not add dependencies beyond those plan §1 assigns to your task (stop
> and report if another seems needed); every new source file starts with `SPDX-License-Identifier:
> AGPL-3.0-or-later`; run `scripts/test.sh` levels in the foreground with the output redirected to a log and
> check `$?`; Node comes from nvm (`source ~/.bashrc >/dev/null 2>&1` before `npm`). Scenario tags and the
> `@pending` rule: plan §4. Routes changed → regenerate `openapi/openapi.json` (`./gradlew openApiUpdate`) and
> `web/src/api/schema.d.ts` (`npm run api:generate` in `web/`). Write the report with
> `scripts/new-doc.sh report 006-information Tnn` (≤ 60 lines, with "Agent-introduced assumptions" and the file
> of each of your `@Tnn` scenarios).
>
> Tasks are few and large on purpose (plan §1). Small fixes found at merge time are the orchestrator's.

## T01 — Foundation: entity graph, information and markdown modules, migration 4

- **Branch / worktree:** `task/006-information/01-foundation` (create with `scripts/branch.sh task 006-information 01-foundation`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** —
- **Read first:** spec 006 §2, NFR-001-NFR-003, FR-018; plan 006 §1 (dependencies), §2.1-§2.4, §3, §5; `core/entity-graph/`; `features/links/`; `features/search/`; `adapters/persistence-sqlite/src/main/sqldelight/`; `tests/architecture/`
- **Scope:**
  - `core/entity-graph`: the changes of plan §2.2 (`EntityType.INFORMATION`; `LinkKind.targetTypes` and `ABOUT`; `SearchField.markdown = false`; `EntitySummary.draft`, `rumor` = false), with KDoc and unit tests; update `MODULE.md` and the `.api` dump; update every use of `targetType`
  - Register `features/information` (build file, no sources yet) and `adapters/markdown` (build file with commonmark 0.24.0 through the version catalogue) in `settings.gradle.kts`; add `features/information` to the build files of `adapters/persistence-sqlite`, `adapters/rest` and `apps/api`, and `adapters/markdown` to `apps/api`
  - `features/search`: declare the port `PlainText` (`fun convert(markdown: String): String`) in its application layer; nothing uses it yet
  - `adapters/markdown`: `MarkdownPlainText` (plan §2.4) implementing search's `PlainText`, with the unit tests of plan §2.4; T03 adds the `information` port implementation
  - Migration `4.sqm` with plan §3 (`info_item`, `link_about_unique`); `1.sqm`-`3.sqm` untouched; the NFR-003 migration test (version-3 database with every entity type and link kind migrates to 4 with every row kept)
  - Architecture tests (`tests/architecture/`) cover `features/information` and `adapters/markdown`: check that the existing rules already scan them, and extend them only if not
  - Only the compile fixes that the new enum values force elsewhere (exhaustive `when`, e.g. `SearchRoutes.kt`); regenerate the contract files if they change
- **Out of scope:** information use cases, routes or persistence queries (T03); search behaviour (T04); web.
- **Allowed files:**   <!-- enforced by .claude/hooks/guard.mjs: every backtick span in this item is a pattern relative to the
       repository root; * = within one path segment, ** = any depth, {a,b} = alternatives, trailing / = whole folder;
       the task report docs/reports/<scope>/*-T<nn>-report.md is always allowed; use no other backticks in this item -->
  - `settings.gradle.kts`, `gradle/libs.versions.toml`, `config/licences/names.json`, `core/entity-graph/`, `features/information/build.gradle.kts`, `adapters/markdown/`
  - `adapters/persistence-sqlite/build.gradle.kts`, `adapters/rest/build.gradle.kts`, `apps/api/build.gradle.kts`
  - `adapters/persistence-sqlite/src/main/sqldelight/migrations/4.sqm`, `adapters/persistence-sqlite/src/test/`
  - `features/links/`, `features/search/src/main/kotlin/**/application/PlainText.kt`, `tests/architecture/`
  - `adapters/rest/src/main/kotlin/**/SearchRoutes.kt`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
- **Done when:**
  - [ ] `scripts/test.sh core`, `scripts/test.sh adapters/persistence-sqlite`, `scripts/test.sh adapters/markdown`, `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0 (spec 004 and 005 scenarios unchanged and passing)
  - [ ] The Gradle licence check passes with commonmark, and the report names it with its licence
- **Status:** done   <!-- todo | in-progress | review | done | blocked -->

## T02 — Feature files and Cucumber step definitions

- **Branch / worktree:** `task/006-information/02-acceptance-scenarios` (create with `scripts/branch.sh task 006-information 02-acceptance-scenarios`)
- **Agent / model tier:** test-writer · Sonnet
- **Depends on:** — (runs in parallel with T01)
- **Read first:** spec 006 (all); plan 006 §2.6 (HTTP contracts), §4; US-013, US-025, US-026; `tests/acceptance/features/`; `tests/acceptance/src/test/kotlin/io/github/ertyio/suiterol/acceptance/`
- **Scope:**
  - The `.feature` files of spec §6, Spanish Gherkin (`# language: es`): the four new files, and new scenarios in `search/search.feature`, `campaigns/campaigns.feature` and `journeys/connected-world.feature`; one scenario per title of the §6 table (titles may be refined); tags `@spec-006 @FR-nnn @Tnn @pending` plus `@api` or `@ui`
  - `@Tnn` is the task that implements the scenario:
    - `@T03` (`@api`): FR-001, FR-002, FR-005-FR-010, FR-012, FR-013, FR-020, FR-021, and the view and sheet parts of FR-011
    - `@T04` (`@api`): FR-016-FR-019, and the search part of FR-011
    - `@T05` (`@ui`): FR-014, FR-015, NFR-007
    - `@T06` (`@ui`): FR-003, FR-004, the `@ui` scenarios of FR-011-FR-013 and FR-021, the journey
  - Step definitions in English Kotlin for every `@api` scenario, using the contracts of plan §2.6, in new steps files per area; reuse `ServerWorld` and the spec 004/005 steps
- **Out of scope:** Playwright specs (written by T05 and T06); production code; changing spec 004/005 scenarios.
- **Allowed files:**
  - `tests/acceptance/`
- **Done when:**
  - [ ] `scripts/test.sh acceptance` exits 0 (new scenarios are pending; earlier scenarios still run)
  - [ ] Temporarily running without the `@pending` filter compiles every step and fails only on missing endpoints or fields (say so in the report)
- **Status:** done

## T03 — Information backend

- **Branch / worktree:** `task/006-information/03-information-backend` (create with `scripts/branch.sh task 006-information 03-information-backend`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01, T02
- **Read first:** spec 006 §4 (preamble, FR-001-FR-013, FR-020, FR-021), §8; plan 006 §2.3, §2.5, §2.6, §3; US-013, US-025, US-026; `features/organizations/` (the pattern to follow); `features/links/`; `adapters/rest/src/main/kotlin/io/github/ertyio/suiterol/rest/OrganizationRoutes.kt`; `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Composition.kt`; `tests/acceptance/features/information/`
- **Scope:**
  - `features/information`: `InfoItem` with `displayName` (FR-002), ports and use cases of plan §2.3, `InfoItemDescriber` (summary with `draft`, `rumor`; fields `name` only with a title, `text` with `markdown = true`), indexing through `InfoSearchIndexer` inside the write transaction; its own `PlainText` port; unit tests with fake ports
  - `features/links`: the `ABOUT` operations of plan §2.3 (add idempotent, remove, targets by sources, sources about a target, remove all of a source), with unit tests
  - `adapters/markdown`: implement `information`'s `PlainText` with the existing converter
  - Persistence: `infoItem.sq` (the table exists in `4.sqm`), repository with the canon and rumor filters and newest-first order, `count()`, integration tests; the `ABOUT` queries in the links persistence
  - Routes of plan §2.6 for information (create, get, update, list with filters, link, unlink, delete); `CampaignServices` accessor; wiring in `apps/api` (describer registry, indexer, `PlainText`, `AboutLinks`, `TransactionRunner`); `contents.information` in the campaign counts (FR-020); regenerate the contract files
  - Remove `@pending` from the `@T03` scenarios once they pass
- **Out of scope:** search results, the type filter and Markdown-free indexing of other features (T04); web.
- **Allowed files:**
  - `features/information/src/`, `features/links/src/`, `adapters/markdown/src/`
  - `adapters/persistence-sqlite/src/main/sqldelight/**/infoItem.sq`, `adapters/persistence-sqlite/src/main/sqldelight/**/link.sq`
  - `adapters/persistence-sqlite/src/main/kotlin/**/information/`, `adapters/persistence-sqlite/src/main/kotlin/**/links/`, `adapters/persistence-sqlite/src/test/kotlin/**/information/`, `adapters/persistence-sqlite/src/test/kotlin/**/links/`
  - `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/information/`, `tests/acceptance/features/campaigns/campaigns.feature`, `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh features/information`, `scripts/test.sh features/links`, `scripts/test.sh`, and `scripts/test.sh acceptance` exit 0; no `@T03` scenario is `@pending`
- **Status:** done

## T04 — Search: plain-text indexing, information results and performance

- **Branch / worktree:** `task/006-information/04-search` (create with `scripts/branch.sh task 006-information 04-search`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T03
- **Read first:** spec 006 FR-011, FR-016-FR-019, NFR-004; plan 006 §2.3 (`search` and describer rows), §2.6 (search), §4 (performance), §5; spec 005 NFR-004; `features/search/`; `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/SearchPerformanceTest.kt`; `adapters/persistence-sqlite/src/main/kotlin/io/github/ertyio/suiterol/adapters/persistencesqlite/search/SqliteSearchIndexStore.kt` (its KDoc on `UNINDEXED` columns: never look rows up by `entity_type`, `entity_id` or `field` without `MATCH`); `tests/acceptance/features/search/search.feature`
- **Scope:**
  - `features/search`: `IndexDocument` converts `markdown` fields with `PlainText`; port `ResultSummaries` and its use in `SearchEntities` (name for hits without a `name` row; `draft`, `rumor` on every result); `matchedField` `text`; unit tests
  - The describers of `npcs`, `locations`, `organizations` and `player-characters` mark `description`, `secret` and `bonds` as `markdown = true`
  - REST: search results with `draft`, `rumor`, type `INFORMATION`; wiring of `PlainText` and `ResultSummaries` in `apps/api`; regenerate the contract files
  - `SearchPerformanceTest` (plan §4): 500 items, the information query, and the view unfiltered and with each filter; every median under 300 ms; print the medians
  - Remove `@pending` from the `@T04` scenarios once they pass
- **Out of scope:** web; information use cases (T03); a bulk reindex.
- **Allowed files:**
  - `features/search/src/`
  - `features/npcs/src/main/**/*Describer.kt`, `features/locations/src/main/**/*Describer.kt`, `features/organizations/src/main/**/*Describer.kt`, `features/player-characters/src/main/**/*Describer.kt`, `features/{npcs,locations,organizations,player-characters}/src/test/`
  - `adapters/markdown/src/`, `adapters/persistence-sqlite/src/main/kotlin/**/search/`, `adapters/persistence-sqlite/src/test/kotlin/**/search/`
  - `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/search/search.feature`, `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh features/search`, `scripts/test.sh apps/api`, `scripts/test.sh` and `scripts/test.sh acceptance` exit 0; no `@T04` scenario is `@pending`
  - [ ] The report lists the local medians of every query of the performance test
- **Status:** done

## T05 — Web rich text editor

- **Branch / worktree:** `task/006-information/05-rich-editor` (create with `scripts/branch.sh task 006-information 05-rich-editor`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01, T02 (runs in parallel with T03)
- **Read first:** spec 006 FR-014, FR-015, NFR-006, NFR-007, NFR-008; plan 006 §1 (dependencies), §2.7 (`RichTextEditor`, sheets), §4 (web unit), §5; `web/src/components/useAutosaveField.ts`, `web/src/components/SecretPart.tsx`; `web/src/features/npcs/NpcSheet.tsx`, `web/src/features/locations/LocationSheet.tsx`, `web/src/features/organizations/OrgSheet.tsx`, `web/src/features/player-characters/PcSheet.tsx`; `tests/acceptance/features/texts/rich-texts.feature`
- **Scope:**
  - Add exactly the web dependencies of plan §1 (`@mantine/tiptap` 9.8.3; `@tiptap/react`, `@tiptap/pm`, `@tiptap/starter-kit`, `@tiptap/extension-link`, `@tiptap/markdown` 3.35.1) and the Mantine TipTap styles; the npm licence check must pass
  - `web/src/components/RichTextEditor.tsx` as in plan §2.7, with Vitest tests first: Markdown round trip of texts like those already saved (plain text with single line breaks, which must come back byte for byte when not edited), toolbar, shortcuts, raw HTML shown as text, a `javascript:` link not rendered as a link, keyboard use of the toolbar
  - Replace the `Textarea` of the long texts in the four sheets (description and secret part of NPC, location and organization; description and bonds of PC) with the editor, keeping autosave and the form convention of the implementer definition; the editor never saves on open
  - Playwright specs for the `@T05` scenarios of `rich-texts.feature`; remove their `@pending`
  - Note the production bundle size before and after in the report
- **Out of scope:** `@` mentions; information views (T06); any backend change.
- **Allowed files:**
  - `web/package.json`, `web/package-lock.json`, `web/src/components/`, `web/src/main.tsx`, `web/src/i18n/es.json`
  - `web/src/features/npcs/`, `web/src/features/locations/`, `web/src/features/organizations/`, `web/src/features/player-characters/`
  - `web/e2e/`, `tests/acceptance/features/texts/rich-texts.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0; no `@T05` scenario is `@pending`
  - [ ] The report names every added package and its licence
- **Status:** done

## T06 — Web information: section, view, sheet, blocks and search

- **Branch / worktree:** `task/006-information/06-information-web` (create with `scripts/branch.sh task 006-information 06-information-web`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T04, T05
- **Read first:** spec 006 §4 (FR-002-FR-013, FR-016, FR-017, FR-020, FR-021), NFR-006; plan 006 §2.6, §2.7; US-013, US-025, US-026; `web/src/features/organizations/` (section and sheet pattern); `web/src/components/` (`EntitySelect`, `RichTextEditor`, `CreateEntityContext`); `web/src/features/search/`; `web/src/features/campaigns/`; the four sheets; `tests/acceptance/features/information/`, `tests/acceptance/features/journeys/connected-world.feature`
- **Scope:**
  - `features/information`: route, side bar entry after "Organizaciones", the view with its filters, "Quitar filtros" and the empty state; the sheet (title, marks, editor, "Vinculada a" with "Vincular a…"), "Eliminar" with the confirmation of FR-021; the creation dialog
  - `web/src/components/InformationBlock.tsx` in the NPC, location and organization sheets (before the secret part) and as the PC tab "Información (n)" after "Organizaciones"
  - Search overlay: badge and button "Información", mark badges; campaign delete dialog: the information count
  - Vitest tests (filters, confirmation, block, the form convention: close while a save is pending and reopen); Playwright specs for the `@T06` scenarios; remove their `@pending`
- **Out of scope:** `@` mentions; deleting other entities; backend changes (report any gap).
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/information/`, `tests/acceptance/features/journeys/connected-world.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0; no `@T06` scenario is `@pending`
  - [ ] `grep -rn "@pending" tests/acceptance/features` finds no `@spec-006` scenario
- **Status:** done
