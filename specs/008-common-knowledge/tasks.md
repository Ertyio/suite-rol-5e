---
spec: "008"
status: approved         # draft | approved | in-progress | done
---

# Tasks — Spec 008 Common knowledge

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
> failure: rerun once before reporting it. Write the report with `scripts/new-doc.sh report 008-common-knowledge
> Tnn` (≤ 60 lines, with "Agent-introduced assumptions" and the file of each of your `@Tnn` scenarios).
>
> Tasks are few and large on purpose (plan §1). Small fixes found at merge time are the orchestrator's.

## T01 — Foundation: entity graph, migration 6, the character-classes and knowledge modules

- **Branch / worktree:** `task/008-common-knowledge/01-foundation` (create with `scripts/branch.sh task 008-common-knowledge 01-foundation`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** —
- **Read first:** spec 008 §2, FR-001, FR-008, FR-011, FR-015-FR-017, NFR-001-NFR-003; plan 008 §1, §2.1-§2.3, §3, §4, §5; ADR-0015 §8; ADR-0016; `core/entity-graph/`; `features/organizations/` (the pattern for a new entity); `features/links/` (`MentionTokens`); `adapters/persistence-sqlite/src/main/sqldelight/`; `settings.gradle.kts`; `tests/architecture/`
- **Scope:**
  - `core/entity-graph`: plan §2.2 (`EntityType.CHARACTER_CLASS`, `LinkKind.HAS_CLASS`, PC as a `FREQUENTS` source, `MENTION` with classes, `MentionField.COMMON_KNOWLEDGE`), with KDoc and unit tests; update `MODULE.md` and the `.api` dump; only the compile fixes the new values force elsewhere (exhaustive `when`: today only `Composition.kt` and `SearchRoutes.kt`; the features' `when`s have an `else`; a fix needed anywhere else is reported, not made)
  - Gradle: the two modules of plan §2.1, registered in `settings.gradle.kts` and in the dependencies of `adapters/persistence-sqlite`, `adapters/rest` and `apps/api`
  - Migration `6.sqm` with plan §3; `1.sqm`-`5.sqm` untouched; the NFR-003 migration test (a version-5 database with every entity type and link kind migrates to 6 with every row kept)
  - `features/character-classes`: domain, use cases and ports of plan §2.3, with unit tests over fake ports
  - `features/knowledge`: `KnowledgeText.sameKnowledge`, the use cases and ports of plan §2.3 (`sources` of `PcCommonKnowledge` through the `PcKnowledgeSources` port), with unit tests over fake ports
  - Repositories and their SQL (`characterClass.sq`, `commonKnowledge.sq`, the `pc_role` queries in `playerCharacter.sq`), with integration tests. Nothing calls them from `apps/api` yet
  - Architecture tests keep passing and cover the two modules; `knowledge` imports no feature
- **Out of scope:** wiring in `apps/api`, routes (T03, T04); changes to existing features beyond compile fixes; web.
- **Allowed files:**   <!-- enforced by .claude/hooks/guard.mjs: every backtick span in this item is a pattern relative to the
       repository root; * = within one path segment, ** = any depth, {a,b} = alternatives, trailing / = whole folder;
       the task report docs/reports/<scope>/*-T<nn>-report.md is always allowed; use no other backticks in this item -->
  - `core/entity-graph/`, `features/character-classes/`, `features/knowledge/`, `settings.gradle.kts`
  - `adapters/persistence-sqlite/build.gradle.kts`, `adapters/rest/build.gradle.kts`, `apps/api/build.gradle.kts`
  - `adapters/persistence-sqlite/src/main/sqldelight/migrations/6.sqm`, `adapters/persistence-sqlite/src/main/sqldelight/**/{characterClass,commonKnowledge,playerCharacter}.sq`
  - `adapters/persistence-sqlite/src/main/kotlin/`, `adapters/persistence-sqlite/src/test/`
  - `tests/architecture/`, `adapters/rest/src/main/kotlin/**/*.kt`, `apps/api/src/main/kotlin/**/*.kt`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
- **Done when:**
  - [ ] `scripts/test.sh core`, `scripts/test.sh features/character-classes`, `scripts/test.sh features/knowledge`, `scripts/test.sh adapters/persistence-sqlite`, `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0 (earlier scenarios unchanged and passing)
  - [ ] The report lists every file outside the two new modules that changed only for a compile fix
- **Status:** done   <!-- todo | in-progress | review | done | blocked -->

## T02 — Feature files and Cucumber step definitions

- **Branch / worktree:** `task/008-common-knowledge/02-acceptance-scenarios` (create with `scripts/branch.sh task 008-common-knowledge 02-acceptance-scenarios`)
- **Agent / model tier:** test-writer · Sonnet
- **Depends on:** — (runs in parallel with T01)
- **Read first:** spec 008 (all); plan 008 §1, §2.5 (HTTP contracts), §4; US-027; ADR-0016; `tests/acceptance/features/`; `tests/acceptance/src/test/kotlin/io/github/ertyio/suiterol/acceptance/`
- **Scope:**
  - The `.feature` files of spec §6, Spanish Gherkin (`# language: es`): `character-classes/character-classes.feature`, `knowledge/common-knowledge.feature`, `player-characters/roles-and-known-locations.feature`, `journeys/common-knowledge.feature`, and new scenarios in `deletion/deletion.feature` and `search/search.feature`; one scenario per title of the §6 table (titles may be refined); tags `@spec-008 @FR-nnn @Tnn @pending` plus `@api` or `@ui`
  - `@Tnn` is the task that implements the scenario:
    - `@T03` (`@api`): FR-001-FR-004 (except "La ficha de la clase lista quién la tiene"), FR-008-FR-011, FR-014-FR-020 (the copies of a class added through its source, not through roles)
    - `@T04` (`@api`): FR-002, FR-005-FR-007, FR-012 (the rows' states through `sources`), FR-013
    - `@T05` (`@ui`): the `@ui` scenarios of FR-001 and FR-005/FR-006
    - `@T06` (`@ui`): the `@ui` scenarios of FR-011/FR-012, FR-014 and FR-017, and the journey
  - FR-015 includes a check that renaming an entity mentioned in a block does not mark the copy outdated (plan §5)
  - Step definitions in English Kotlin for every `@api` scenario, using the contracts of plan §2.5, in new steps files per area; reuse `ServerWorld` and the earlier steps
- **Out of scope:** Playwright specs (written by T05 and T06); production code; changing earlier scenarios.
- **Allowed files:**
  - `tests/acceptance/`
- **Done when:**
  - [ ] `scripts/test.sh acceptance` exits 0 (new scenarios are pending; earlier scenarios still run)
  - [ ] Temporarily running without the `@pending` filter compiles every step and fails only on missing endpoints or fields (say so in the report)
- **Status:** done

## T03 — Classes and knowledge backend: routes, wiring, search, mentions, deletion

- **Branch / worktree:** `task/008-common-knowledge/03-knowledge-backend` (create with `scripts/branch.sh task 008-common-knowledge 03-knowledge-backend`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01, T02
- **Read first:** spec 008 §4 (FR-001-FR-004, FR-008-FR-011, FR-014-FR-020), NFR-004, §8; plan 008 §1, §2.3-§2.5, §4, §5; spec 007 FR-016; `features/character-classes/`, `features/knowledge/` (T01); the application layers of `features/{organizations,locations,player-characters,links,search}`; `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Composition.kt`; `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/SearchPerformanceTest.kt`; `adapters/rest/src/main/kotlin/io/github/ertyio/suiterol/rest/`; the T02 feature files
- **Scope:**
  - `apps/api`: wiring of plan §2.4 for classes and knowledge (describer, `TextMentions`, `SourceReindex` through the existing `SearchReindexer`, `MentionedTexts` read and write for `COMMON_KNOWLEDGE`, deletion ports, `TransactionRunner`); `PcKnowledgeSources` wired to an empty answer until T04
  - `organizations`, `locations`, `player-characters` and `links`: the T03 parts of plan §2.3 (block text and emphasis in every search document of a source: describer, create, update, text rewrite; the knowledge calls in deletion and its impact, `links.roles` in `LinkCounts`)
  - `features/search`: the weak-field rule of plan §2.3, the `CHARACTER_CLASS` type and the `commonKnowledge` field and fragment; spec 007 FR-016 tests unchanged and passing
  - REST (plan §2.5): classes, blocks, copies, the PC's common knowledge (without the classes route), impact and contents; the `no-common-knowledge` problem; regenerate the contract files
  - `SearchPerformanceTest` (plan §4): classes, blocks and copies seeded; copy one block to 50 PCs and read a PC with 30 copies; print the medians
  - Remove `@pending` from the `@T03` scenarios once they pass
- **Out of scope:** roles, `HAS_CLASS`, PC frequents and the PC's knowledge sources (T04); web.
- **Allowed files:**
  - `features/character-classes/src/`, `features/knowledge/src/`, `features/organizations/src/`, `features/locations/src/`, `features/player-characters/src/`, `features/links/src/`, `features/search/src/`, `features/npcs/src/`, `features/information/src/`
  - `adapters/persistence-sqlite/src/main/sqldelight/**/*.sq`, `adapters/persistence-sqlite/src/main/kotlin/`, `adapters/persistence-sqlite/src/test/`
  - `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/character-classes/character-classes.feature`, `tests/acceptance/features/knowledge/common-knowledge.feature`, `tests/acceptance/features/deletion/deletion.feature`, `tests/acceptance/features/search/search.feature`, `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh features/knowledge`, `scripts/test.sh features/search`, `scripts/test.sh apps/api`, `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0; no `@T03` scenario is `@pending`
  - [ ] The report lists the local medians of the performance test
- **Status:** done

## T04 — Roles and known locations backend

- **Branch / worktree:** `task/008-common-knowledge/04-roles-backend` (create with `scripts/branch.sh task 008-common-knowledge 04-roles-backend`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T03
- **Read first:** spec 008 FR-002, FR-005-FR-007, FR-012, FR-013, §8; plan 008 §2.3 (T04 rows), §2.5 (holders, roles, known locations, PC), §7; spec 004 FR-031 (NPCs found by their locations); `features/links/` (frequents, memberships); `features/player-characters/`, `features/npcs/` (roles); `features/knowledge/` (`PcKnowledgeSources`, `UpdatePcClasses`); `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Composition.kt`; `tests/acceptance/features/player-characters/roles-and-known-locations.feature`
- **Scope:**
  - `player-characters`: `roles` with `pc_role`, the union suggestions through `CampaignRoles`, and the search document with roles and known locations; renaming or moving a location reindexes the PCs that know it (as `LocationRenamedOrMoved` does for NPCs in `Composition.kt`); `npcs`: the union suggestions
  - `links`: `SetClass`, `UnsetClass`, `ClassesOf`, `ClassHolders`, PC frequents with reindexing, `KnowledgeSourcesOf`; unit tests
  - `apps/api`: `PcKnowledgeSources` wired to `KnowledgeSourcesOf`; `POST /player-characters/{pcId}/common-knowledge/classes`
  - REST (plan §2.5) and the regenerated contract files
  - Remove `@pending` from the `@T04` scenarios once they pass
- **Out of scope:** web; any change to blocks or copies beyond the wiring.
- **Allowed files:**
  - `features/player-characters/src/`, `features/npcs/src/`, `features/links/src/`, `features/knowledge/src/`, `features/character-classes/src/`
  - `adapters/persistence-sqlite/src/main/sqldelight/**/*.sq`, `adapters/persistence-sqlite/src/main/kotlin/`, `adapters/persistence-sqlite/src/test/`
  - `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/player-characters/roles-and-known-locations.feature`, `tests/acceptance/features/knowledge/common-knowledge.feature`, `tests/acceptance/features/character-classes/character-classes.feature`, `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh features/links`, `scripts/test.sh features/player-characters`, `scripts/test.sh apps/api`, `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0; no `@T04` scenario is `@pending`
- **Status:** done

## T05 — Web: classes and trades, roles and known locations

- **Branch / worktree:** `task/008-common-knowledge/05-classes-web` (create with `scripts/branch.sh task 008-common-knowledge 05-classes-web`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T04 (the typed web client needs the routes T03 and T04 regenerate)
- **Read first:** spec 008 FR-001-FR-007, NFR-006; plan 008 §2.5, §2.6 (T05 rows), §5; `web/src/app/CampaignShell.tsx`, `web/src/app/router.tsx`, `web/src/app/createEntityDialogs.tsx`; `web/src/features/organizations/` (the pattern for a section); `web/src/features/npcs/RolesInput.tsx`, `web/src/features/npcs/NpcSheet.tsx`, `web/src/features/npcs/FrequentedLocations.tsx`; `web/src/features/player-characters/`; `web/src/components/` (`DeleteEntityDialog`, `MentionedInBlock`, `DuplicateNameDialog`, `EntitySelect`); `web/src/features/search/`; `tests/acceptance/features/character-classes/character-classes.feature`, `tests/acceptance/features/player-characters/roles-and-known-locations.feature`
- **Scope:**
  - `web/src/features/character-classes/` and the navigation entry (plan §2.6), with a slot for the T06 block
  - `RolesInput` moved to `web/src/components/` with class suggestions, creation and chips (plan §2.6); the NPC sheet and the PC "Ficha" tab use it
  - The PC tab "Ubicaciones conocidas (n)"
  - The search type filter and badge for "Clase u oficio"; a class opens its own sheet from search, mentions, mention suggestions and "Mencionada en" (`useOpenEntity` and `MentionedInBlock` fall back to the location sheet for an unknown type today)
  - Vitest tests for each; Playwright specs for the `@T05` scenarios; remove their `@pending`
- **Out of scope:** blocks, copies and their buttons (T06); backend changes (report any gap).
- **Allowed files:**
  - `web/src/app/`, `web/src/components/`, `web/src/i18n/es.json`
  - `web/src/features/character-classes/`, `web/src/features/npcs/`, `web/src/features/player-characters/`, `web/src/features/search/`
  - `web/e2e/`, `tests/acceptance/features/character-classes/character-classes.feature`, `tests/acceptance/features/player-characters/roles-and-known-locations.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0; no `@T05` scenario is `@pending`
- **Status:** done

## T06 — Web: blocks, copies, the PC's section and deletion counts

- **Branch / worktree:** `task/008-common-knowledge/06-knowledge-web` (create with `scripts/branch.sh task 008-common-knowledge 06-knowledge-web`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T04, T05
- **Read first:** spec 008 FR-008-FR-020, NFR-006; plan 008 §2.5, §2.6 (T06 rows), §5; ADR-0016; US-027; `web/src/components/` (`RichTextEditor`, `useAutosaveField`, `DeleteEntityDialog`, `MentionedInBlock`, `RolesInput`); the organization, location, class and PC sheets; `web/src/features/player-characters/PcRelations.tsx`; `tests/acceptance/features/knowledge/common-knowledge.feature`, `tests/acceptance/features/journeys/common-knowledge.feature`
- **Scope:**
  - `CommonKnowledgeBlock` and `CommonKnowledgeDialog` on the three sheets (plan §2.6)
  - The row buttons in "Organizaciones" and "Ubicaciones conocidas", the roles button, and `PcCommonKnowledge` (folded, one inner tab per copy, "Desactualizado", "Quitar" with its confirmation)
  - `DeleteEntityDialog`: the roles and copies lines; the "conocimiento común" field label in search and "Mencionada en"
  - Vitest tests for each; Playwright specs for the `@T06` scenarios and the journey; remove their `@pending`
- **Out of scope:** backend changes (report any gap); the player version.
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/knowledge/common-knowledge.feature`, `tests/acceptance/features/journeys/common-knowledge.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0; no `@T06` scenario is `@pending`
  - [ ] `grep -rn "@pending" tests/acceptance/features` finds no `@spec-008` scenario
- **Status:** done

## T07 — Investigate the intermittent Vitest timeouts

- **Branch / worktree:** `task/008-common-knowledge/07-vitest-timeouts` (create with `scripts/branch.sh task 008-common-knowledge 07-vitest-timeouts`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T06
- **Read first:** spec 008 NFR-007; plan 008 §6; `docs/reports/007-mentions-and-deletion/` (the review, finding F3); `web/vite.config.ts` or `web/vitest.config.ts`, `web/src/test-setup.ts`; the tests that wait for "Cargando la campaña…"
- **Scope:**
  - Reproduce: run the web suite 10 times idle and 10 times under CPU load (for example `stress-ng` if installed, or a parallel `scripts/test.sh core`); record failures, test names and durations
  - Find the cause (timeouts, waits, shared state, workers) and, if it is in the web tests or their setup, fix it; the fixed suite passes 5 runs in a row under load
  - If the cause is only machine load, change nothing and give the measurements and a recommendation
- **Out of scope:** CI, `scripts/`, hooks (report a needed change instead); production code; weakening or skipping tests.
- **Allowed files:**
  - `web/src/**/*.test.ts`, `web/src/**/*.test.tsx`, `web/src/test-setup.ts`, `web/vite.config.ts`, `web/vitest.config.ts`
- **Done when:**
  - [ ] `scripts/test.sh web` and `scripts/test.sh` exit 0
  - [ ] The report gives the runs, the failures, the cause and the fix or the recommendation (NFR-007)
- **Status:** done
