---
spec: "004"
status: in-progress      # draft | approved | in-progress | done
---

# Tasks — Spec 004 Campaigns, NPCs and locations

> Each task is a self-contained brief: a sub-agent receives ONLY this block plus
> the files it links. It must be executable without the orchestrator's context.
>
> Common rules for every task: work only in your worktree; do not read, list or open anything outside it
> (secrets live in the main checkout); do not add dependencies (stop and report if one seems needed); every
> new source file starts with `SPDX-License-Identifier: AGPL-3.0-or-later`; run `scripts/test.sh` levels with
> the output redirected to a log and check `$?`; Node comes from nvm (`source ~/.bashrc >/dev/null 2>&1`
> before `npm`). Scenario tags and the `@pending` rule: plan §4. Write the report with
> `scripts/new-doc.sh report 004-campaigns-npcs-locations Tnn` (≤ 60 lines, with "Agent-introduced assumptions").

## T01 — Register the modules and create `core/entity-graph`

- **Branch / worktree:** `task/004-campaigns-npcs-locations/01-modules-entity-graph` (create with `scripts/branch.sh task 004-campaigns-npcs-locations 01-modules-entity-graph`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** —
- **Read first:** spec 004 §2, NFR-001, NFR-002; plan 004 §2.1, §2.2; ADR-0002 "Gobierno de core"; ADR-0009; `settings.gradle.kts`; `build-logic/src/main/kotlin/suite.kotlin-core.gradle.kts`; the build files of `adapters/rest`, `adapters/persistence-sqlite`, `apps/api`
- **Scope:**
  - Add `core/entity-graph`, `core/campaign`, `features/{locations,npcs,links,search}` to `settings.gradle.kts`, each with its `build.gradle.kts` (plugins and project dependencies of plan §2.1); `core/campaign` (except a draft `MODULE.md` so its `check` passes) and the features stay without sources
  - Add the project dependencies of plan §2.1 to the build files of `adapters/rest`, `adapters/persistence-sqlite` and `apps/api`
  - `core/entity-graph`: every declaration of plan §2.2 with KDoc and unit tests; `MODULE.md` (responsibility, API, out of scope, allowed dependencies); `.api` dump (`./gradlew :core:entity-graph:apiDump`)
- **Out of scope:** any other `core/campaign` content (T02); feature code.
- **Allowed files:**
  - `settings.gradle.kts`, `core/entity-graph/`, `core/campaign/build.gradle.kts`, `core/campaign/MODULE.md`, `core/campaign/api/`
  - `features/locations/build.gradle.kts`, `features/npcs/build.gradle.kts`, `features/links/build.gradle.kts`, `features/search/build.gradle.kts`
  - `adapters/rest/build.gradle.kts`, `adapters/persistence-sqlite/build.gradle.kts`, `apps/api/build.gradle.kts`
- **Done when:**
  - [ ] `scripts/test.sh core` and `scripts/test.sh` exit 0
  - [ ] `core/entity-graph` contains exactly the declarations of NFR-002 / plan §2.2
- **Status:** done   <!-- todo | in-progress | review | done | blocked -->

## T02 — `core/campaign`: campaign model, use cases and text rules

- **Branch / worktree:** `task/004-campaigns-npcs-locations/02-core-campaign`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01
- **Read first:** spec 004 §4 (preamble "Same name" and limits, FR-001-FR-009), §8; plan 004 §2.3; US-001; `core/entity-graph/MODULE.md`
- **Scope:**
  - `NameKey` (with the diacritics table of plan §5), `TextRules`, `FieldError`, `InvalidFields`
  - `Campaign`, `CampaignId`, the ports and the use cases of plan §2.3, with unit tests using in-memory fakes (ordering by last use, never-opened campaigns, exact `confirmName`, name taken on create and rename, newer version)
  - `MODULE.md` and `.api` dump of `core/campaign`
- **Out of scope:** persistence, REST, wiring.
- **Allowed files:**
  - `core/campaign/`
- **Done when:**
  - [ ] `scripts/test.sh core` and `scripts/test.sh` exit 0
  - [ ] `NameKey` tests include "Elira" = "elira" = " Élira " and a table of accented names
- **Status:** done

## T03 — Feature files and Cucumber step definitions

- **Branch / worktree:** `task/004-campaigns-npcs-locations/03-acceptance-scenarios`
- **Agent / model tier:** test-writer · Sonnet
- **Depends on:** —
- **Read first:** spec 004 (all); plan 004 §2.6 (HTTP contracts), §4; the five stories; `tests/acceptance/features/system/system-info.feature`; `tests/acceptance/src/test/kotlin/io/github/ertyio/suiterol/acceptance/`
- **Scope:**
  - The six `.feature` files of spec §6, Spanish Gherkin (`# language: es`), one scenario per row of §6 (titles may be refined), tags `@spec-004 @FR-nnn @Tnn @pending` plus `@api` or `@ui`; `@Tnn` = the task that implements it (campaigns T05, locations T07, NPCs T08, frequents T09, search T06; `@ui`: campaigns T10, NPCs T11, locations T12, search and journey T13)
  - Step definitions in English Kotlin for every `@api` scenario, using the contracts of plan §2.6; extend `ServerWorld` with POST/PATCH/PUT/DELETE and JSON helpers
  - `cucumber.filter.tags=not @ui and not @pending` in `junit-platform.properties`
- **Out of scope:** Playwright specs (written by the web tasks); production code.
- **Allowed files:**
  - `tests/acceptance/`
- **Done when:**
  - [ ] `scripts/test.sh acceptance` exits 0 (new scenarios are pending; spec 001 scenarios still run)
  - [ ] Temporarily running without the `@pending` filter compiles every step and fails only on missing endpoints (say so in the report)
- **Status:** done

## T04 — Persistence infrastructure: index, campaign databases, migration 2

- **Branch / worktree:** `task/004-campaigns-npcs-locations/04-persistence-infrastructure`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T02
- **Read first:** spec 004 FR-001, FR-005, FR-006, FR-022, NFR-004; plan 004 §2.3, §2.5, §3, §5; ADR-0010; `adapters/persistence-sqlite/`
- **Scope:**
  - `2.sqm` with every campaign table of plan §3 (including `search_entry`); `IndexDatabase` with its own `1.sqm`
  - F6 in `SqliteDatabases.open` (`NewerSchemaVersion`, file untouched) and the migration-path test with a two-version fake schema
  - `CampaignDatabases` (`withCampaign`, one open at a time, one lock), `TransactionRunner` implementation (nested calls join; rollback test), `CampaignCatalog` and `CampaignStorage` implementations (folder `campaigns/<id>/campaign.db`, delete folder)
- **Out of scope:** feature repositories (T06-T09); REST.
- **Allowed files:**
  - `adapters/persistence-sqlite/src/`
- **Done when:**
  - [ ] `scripts/test.sh adapters/persistence-sqlite` and `scripts/test.sh` exit 0
  - [ ] Tests: F6 refusal leaves the file byte-identical; migration 1 → 2 of the fake schema; transaction rollback
- **Status:** done

## T05 — Campaign REST, problem mapping and the composition root

- **Branch / worktree:** `task/004-campaigns-npcs-locations/05-campaign-rest`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T03, T04
- **Read first:** spec 004 FR-001-FR-009, NFR-003, NFR-005; plan 004 §2.5, §2.6; `adapters/rest/src/main/kotlin/io/github/ertyio/suiterol/rest/`; `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Server.kt`; `tests/acceptance/features/campaigns/campaigns.feature`
- **Scope:**
  - `CampaignRoutes.kt` with DTOs and KDoc; `respondProblem` helper and the problem slugs of plan §2.6; `InvalidFields` → `validation-failed`
  - `CampaignGateway` and `CampaignServices` (empty accessor list for now) in `adapters/rest`; their implementation and the wiring of `core/campaign` in `apps/api`
  - Regenerate `openapi/openapi.json` and `web/src/api/schema.d.ts`
  - Remove `@pending` from the `@T05` scenarios once they pass
- **Out of scope:** feature routes; web screens.
- **Allowed files:**
  - `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/campaigns/campaigns.feature`, `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh` and `scripts/test.sh acceptance` exit 0; no `@T05` scenario is `@pending`
- **Status:** done

## T06 — Search backend

- **Branch / worktree:** `task/004-campaigns-npcs-locations/06-search`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T05
- **Read first:** spec 004 FR-024-FR-026, FR-029 (fuzzy search amendment), §8; plan 004 §2.4 (`search`), §2.6 (search), §3 (search query, fuzzy search); `tests/acceptance/features/search/search.feature`
- **Scope:**
  - `features/search` domain and application (query parsing into prefix terms, name group first, fragment parts, approximate matching with the optimal-string-alignment distance of FR-029 over `search_vocab` candidates), with unit tests (thresholds, adjacent swaps, beginnings of words, short words excluded)
  - `SearchIndexStore` implementation over `search_entry` in the persistence adapter (`search.sq`), integration tests including accents and case
  - Search route; `search` accessor in `CampaignServices`; wiring; regenerate the contract files
  - `@T06` scenarios stay `@pending` until NPCs and locations exist: remove `@pending` only from those that pass now and list the others in the report (T09 removes them)
- **Out of scope:** web search UI (T13).
- **Allowed files:**
  - `features/search/`, `adapters/persistence-sqlite/src/main/sqldelight/io/`, `adapters/persistence-sqlite/src/main/kotlin/**/search/`, `adapters/persistence-sqlite/src/test/kotlin/**/search/`
  - `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/search/search.feature`, `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh` and `scripts/test.sh acceptance` exit 0
- **Status:** done

## T07 — Locations backend

- **Branch / worktree:** `task/004-campaigns-npcs-locations/07-locations`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T06
- **Read first:** spec 004 §4 preamble, FR-013-FR-020, FR-026; plan 004 §2.4 (`locations`), §2.6, §3; US-008; `tests/acceptance/features/locations/locations.feature`
- **Scope:**
  - `features/locations`: hierarchy, path, children, tree, move with cycle check, type tags and suggestions, duplicate-name rule, `LocationDescriber`, indexing through `LocationSearchIndexer` inside the write transaction; unit tests
  - Persistence repository (`location.sq`) and tests; routes; `locations` accessor in `CampaignServices`; wiring (describer registry, indexer → search); `CampaignContents` counts locations; regenerate the contract files
  - Remove `@pending` from the `@T07` scenarios once they pass
- **Out of scope:** links; NPCs; web.
- **Allowed files:**
  - `features/locations/`, `adapters/persistence-sqlite/src/main/sqldelight/io/`, `adapters/persistence-sqlite/src/main/kotlin/**/locations/`, `adapters/persistence-sqlite/src/test/kotlin/**/locations/`
  - `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/locations/locations.feature`, `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh features/locations`, `scripts/test.sh` and `scripts/test.sh acceptance` exit 0; no `@T07` scenario is `@pending`
- **Status:** done

## T08 — NPCs backend

- **Branch / worktree:** `task/004-campaigns-npcs-locations/08-npcs`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T06 (may run in parallel with T07)
- **Read first:** spec 004 §4 preamble, FR-010-FR-014, FR-026; plan 004 §2.4 (`npcs`), §2.6, §3; US-005; `tests/acceptance/features/npcs/npcs.feature`
- **Scope:**
  - `features/npcs`: create/get/list/update, roles and suggestions, duplicate-name rule with disambiguator, `NpcDescriber`, indexing through `NpcSearchIndexer` inside the write transaction; unit tests
  - Persistence repository (`npc.sq`) and tests; routes; `npcs` accessor in `CampaignServices`; wiring; `CampaignContents` counts NPCs; regenerate the contract files
  - Remove `@pending` from the `@T08` scenarios once they pass
- **Out of scope:** `CreateNpcAtLocation` and links (T09); web.
- **Allowed files:**
  - `features/npcs/`, `adapters/persistence-sqlite/src/main/sqldelight/io/`, `adapters/persistence-sqlite/src/main/kotlin/**/npcs/`, `adapters/persistence-sqlite/src/test/kotlin/**/npcs/`
  - `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/npcs/npcs.feature`, `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh features/npcs`, `scripts/test.sh` and `scripts/test.sh acceptance` exit 0; no `@T08` scenario is `@pending`
- **Status:** done

## T09 — Links: frequents and creating an NPC from a location

- **Branch / worktree:** `task/004-campaigns-npcs-locations/09-links-frequents`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T07, T08
- **Read first:** spec 004 FR-021-FR-023; plan 004 §2.4 (`links`, `npcs` `CreateNpcAtLocation`), §2.6, §3; ADR-0009 §2, §5; US-009; `tests/acceptance/features/links/frequents.feature`
- **Scope:**
  - `features/links`: link model with visibility `GameMasterOnly`, `AddFrequents` (idempotent), `RemoveFrequents`, `FrequentedLocations`, `NpcsOfLocation` (with contained locations and relative paths) through the ports `EntityDirectory` and `LocationTree`; unit tests
  - `CreateNpcAtLocation` in `features/npcs` with `NpcLocationLinker` inside `TransactionRunner`; integration test: a failing link write rolls back the NPC
  - Persistence (`link.sq`) and tests; routes; `links` accessor; wiring; regenerate the contract files
  - Remove `@pending` from the `@T09` scenarios and from the remaining `@T06` search scenarios once they pass
- **Out of scope:** visibility UI; deleting entities; web.
- **Allowed files:**
  - `features/links/`, `features/npcs/src/`, `adapters/persistence-sqlite/src/main/sqldelight/io/`, `adapters/persistence-sqlite/src/main/kotlin/**/links/`, `adapters/persistence-sqlite/src/test/kotlin/**/links/`
  - `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/links/frequents.feature`, `tests/acceptance/features/search/search.feature`, `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh`, `scripts/test.sh acceptance` exit 0; no `@api` scenario is `@pending`
- **Status:** done

## T10 — Web: campaign list and campaign shell

- **Branch / worktree:** `task/004-campaigns-npcs-locations/10-web-campaigns`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T05
- **Read first:** spec 004 FR-001-FR-008, FR-027, NFR-006; plan 004 §2.7, §4 (E2E isolation), §5; `web/src/app/`; `web/src/features/system/`; `web/e2e/system-info.spec.ts`; `tests/acceptance/features/campaigns/campaigns.feature`
- **Scope:**
  - Home = campaign list (create, rename/describe, delete with typed confirmation and content counts, open), system name and version kept in its footer; F6 and other problems shown via `web/src/api/problems.ts`
  - `CampaignShell` with top bar (name, search box placeholder that T13 completes, empty AI slot on the right), side bar, routes of plan §2.7, `NotFoundPage` for unknown campaigns
  - Vitest tests; Playwright spec for the `@T10` `@ui` scenario; remove its `@pending`
- **Out of scope:** NPC and location screens; search overlay.
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/campaigns/campaigns.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0 (spec 001 e2e unchanged and passing)
- **Status:** done

## T11 — Web: NPCs section

- **Branch / worktree:** `task/004-campaigns-npcs-locations/11-web-npcs`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T08, T10
- **Read first:** spec 004 FR-010-FR-014, FR-027; plan 004 §2.6, §2.7; US-005; `web/src/app/`; `web/src/features/campaigns/`; `tests/acceptance/features/npcs/npcs.feature`
- **Scope:**
  - NPC list and sheet edited in place (name, disambiguator, description, motivations, roles with suggestions), no "incomplete" warnings, duplicate-name dialog (list with "Abrir", then disambiguator), disambiguator shown next to names
  - Vitest tests; Playwright spec for the `@T11` `@ui` scenario; remove its `@pending`
- **Out of scope:** frequented locations on the sheet (T12).
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/npcs/npcs.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0
- **Status:** done

## T12 — Web: locations section and frequents

- **Branch / worktree:** `task/004-campaigns-npcs-locations/12-web-locations`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T09, T11
- **Read first:** spec 004 FR-013-FR-023, NFR-006; plan 004 §2.6, §2.7, §5; US-008, US-009; `web/src/features/npcs/`; `tests/acceptance/features/locations/locations.feature`, `tests/acceptance/features/links/frequents.feature`
- **Scope:**
  - Location tree (expand/collapse, keyboard, native drag and drop onto nodes and a root area, cycle message), sheet edited in place and saved automatically like the NPC sheet (FR-027, spec §8 "Saving sheets") with path, children, "Inside" searchable selector, type tags with suggestions, duplicate-name dialog
  - Frequents: locations on the NPC sheet (add one at a time with an "Añadir ubicación" button that shows one searchable selector of existing locations, saved on choice; remove; spec §8 "Adding frequented locations"), NPCs on the location sheet with "include contained locations", "create NPC here"
  - Replace the `page.route` injection of content counts in the T10 e2e delete spec with real NPCs and locations
  - Vitest tests; Playwright specs for the `@T12` `@ui` scenarios; remove their `@pending`
- **Out of scope:** search overlay.
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/locations/locations.feature`, `tests/acceptance/features/links/frequents.feature`
- **Done when:**
  - [x] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0
- **Status:** done

## T13 — Web: search overlay, shortcut and the journey

- **Branch / worktree:** `task/004-campaigns-npcs-locations/13-web-search`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T06, T12, T14
- **Read first:** spec 004 FR-024, FR-025, FR-027, FR-028, NFR-006; plan 004 §2.6 (search), §2.7; US-019; `web/src/app/CampaignShell.tsx`; `tests/acceptance/features/search/search.feature`, `tests/acceptance/features/journeys/connected-world.feature`
- **Scope:**
  - Search overlay (`Modal`) opened from the top bar box and with `mod+K`; results with type, name, disambiguator, matched field (including `locations`, shown as "Ubicaciones", FR-031) and highlighted fragment; choosing a result opens its sheet; closing restores the screen
  - Vitest tests; Playwright specs for the `@T13` `@ui` scenarios (shortcut, journey); remove their `@pending`
- **Out of scope:** type filters, secret parts, performance target.
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/search/search.feature`, `tests/acceptance/features/journeys/connected-world.feature`
- **Done when:**
  - [x] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0; no tag line has `@pending` (`grep -rn '^ *@.*@pending' tests/acceptance/features` finds nothing; the header comment of each feature mentions the tag)
- **Status:** done

## T14 — Search NPCs by the locations they frequent (amendment)

- **Branch / worktree:** `task/004-campaigns-npcs-locations/14-search-npc-locations`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T09
- **Read first:** spec 004 FR-024, FR-026, FR-031, §8 ("NPCs found by their locations"); plan 004 §2.4 (paragraph "NPCs found by their locations"); US-019 criterion 12; reports T06-T09; `tests/acceptance/features/search/search.feature`
- **Scope:**
  - `features/npcs`: field `locations` in `NpcDescriber.searchDocument` through a new port `FrequentedLocationNames`; unit tests
  - `features/links` and `features/locations`: ports called inside the write transaction when frequents change, or a location is renamed (name or disambiguator) or moved, so the affected NPC search documents are rebuilt; unit tests
  - Composition-root reindexer and wiring in `apps/api`; integration test that a rename and a move update the NPC documents in the same transaction
  - Remove `@pending` from the `@T14` scenarios once they pass
- **Out of scope:** web (T13 shows the field); any other indirect result.
- **Allowed files:**
  - `features/npcs/src/`, `features/links/src/`, `features/locations/src/`, `features/search/src/`
  - `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/search/search.feature`, `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh`, `scripts/test.sh acceptance` exit 0; no `@T14` scenario is `@pending`
- **Status:** done
