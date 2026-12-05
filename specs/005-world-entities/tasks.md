---
spec: "005"
status: in-progress      # draft | approved | in-progress | done
---

# Tasks — Spec 005 World entities

> Each task is a self-contained brief: a sub-agent receives ONLY this block plus
> the files it links. It must be executable without the orchestrator's context.
>
> Common rules for every task: work only in your worktree; do not read, list or open anything outside it
> (secrets live in the main checkout); do not add dependencies (stop and report if one seems needed); every
> new source file starts with `SPDX-License-Identifier: AGPL-3.0-or-later`; run `scripts/test.sh` levels with
> the output redirected to a log and check `$?`; Node comes from nvm (`source ~/.bashrc >/dev/null 2>&1`
> before `npm`). Scenario tags and the `@pending` rule: plan §4. Routes changed → regenerate
> `openapi/openapi.json` (`./gradlew openApiUpdate`) and `web/src/api/schema.d.ts` (`npm run api:generate` in
> `web/`). Write the report with `scripts/new-doc.sh report 005-world-entities Tnn` (≤ 60 lines, with
> "Agent-introduced assumptions").
>
> Tasks are few and large on purpose (plan §1). Small fixes found at merge time are the orchestrator's.

## T01 — Foundation: entity graph, new modules, migration 3 and links without visibility

- **Branch / worktree:** `task/005-world-entities/01-foundation` (create with `scripts/branch.sh task 005-world-entities 01-foundation`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** —
- **Read first:** spec 005 §2, §3, NFR-001-NFR-003; plan 005 §2.1, §2.2, §2.3 (`links` row), §3, §5; ADR-0015 (decision); `core/entity-graph/`; `features/links/`; `adapters/persistence-sqlite/src/main/sqldelight/`; `adapters/persistence-sqlite/src/main/kotlin/**/links/`
- **Scope:**
  - `core/entity-graph`: the changes of plan §2.2 (`EntityType` += `PC`, `ORGANIZATION`; `LinkKind` with `sourceTypes`, `targetType` and `admits`; `Visibility` removed; `EntitySummary.inactive = false`), with KDoc and unit tests; update `MODULE.md` and the `.api` dump
  - Register `features/player-characters` and `features/organizations` (plan §2.1) with their `build.gradle.kts` and no sources; add them as project dependencies to the build files of `adapters/persistence-sqlite`, `adapters/rest` and `apps/api`
  - Migration `3.sqm` with **every** schema change of plan §3 (new tables, added columns, `link` recreated without visibility and with `attitude` and `note`, `link_highlight`); `1.sqm` and `2.sqm` stay untouched
  - `features/links` and the links persistence (`link.sq`, repository, tests) adapted to links without visibility; only the existing `FREQUENTS` behaviour, no new use case
  - NFR-003 migration test: a version-2 database with NPCs, locations and `FREQUENTS` links migrates to 3 with every row kept, the visibility columns gone and the unique `FREQUENTS` index in place
  - Only the compile fixes that the new enum values force elsewhere (the exhaustive `when` in `SearchRoutes.kt`); regenerate the contract files if they change
- **Out of scope:** PC, organization, attitude, membership, highlight or search behaviour (T03-T05); any other route or web change.
- **Allowed files:**   <!-- enforced by .claude/hooks/guard.mjs: every backtick span in this item is a pattern relative to the
       repository root; * = within one path segment, ** = any depth, {a,b} = alternatives, trailing / = whole folder;
       the task report docs/reports/<scope>/*-T<nn>-report.md is always allowed; use no other backticks in this item -->
  - `settings.gradle.kts`, `core/entity-graph/`, `features/player-characters/build.gradle.kts`, `features/organizations/build.gradle.kts`
  - `adapters/persistence-sqlite/build.gradle.kts`, `adapters/rest/build.gradle.kts`, `apps/api/build.gradle.kts`
  - `adapters/persistence-sqlite/src/`, `features/links/`
  - `adapters/rest/src/main/kotlin/**/SearchRoutes.kt`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
- **Done when:**
  - [ ] `scripts/test.sh core`, `scripts/test.sh adapters/persistence-sqlite`, `scripts/test.sh` and `scripts/test.sh acceptance` exit 0 (spec 004 scenarios unchanged and passing)
  - [ ] No production or test source mentions visibility (`grep -rn -i visibility --include=*.kt --include=*.sq core features adapters apps` finds nothing)
- **Status:** done   <!-- todo | in-progress | review | done | blocked -->

## T02 — Feature files and Cucumber step definitions

- **Branch / worktree:** `task/005-world-entities/02-acceptance-scenarios` (create with `scripts/branch.sh task 005-world-entities 02-acceptance-scenarios`)
- **Agent / model tier:** test-writer · Sonnet
- **Depends on:** — (runs in parallel with T01)
- **Read first:** spec 005 (all); plan 005 §2.5 (HTTP contracts), §4; US-004, US-006, US-007, US-010, US-011, US-019; `tests/acceptance/features/`; `tests/acceptance/src/test/kotlin/io/github/ertyio/suiterol/acceptance/`
- **Scope:**
  - The `.feature` files of spec §6, Spanish Gherkin (`# language: es`): the six new files, and new scenarios in `search/search.feature` and `journeys/connected-world.feature`; one scenario per title of the §6 table (titles may be refined); tags `@spec-005 @FR-nnn @Tnn @pending` plus `@api` or `@ui`
  - `@Tnn` is the task that implements the scenario:
    - `@T03`: FR-001, the `@api` scenarios of FR-002/FR-003, FR-012/FR-013, FR-019, and a FR-017 scenario for an organization's secret part
    - `@T04`: FR-006/FR-007, the `@api` scenarios of FR-008/FR-009, FR-017 for NPCs and locations, FR-020, the `@api` scenarios of FR-021
    - `@T05`: FR-004/FR-011, FR-005, FR-010, FR-014, FR-015, FR-022/FR-023, the `@api` scenarios of FR-025
    - `@T06` (`@ui`): FR-008/FR-009 badges, FR-018, FR-021 filter kept
    - `@T07` (`@ui`): FR-002/FR-003 folded group, FR-016, FR-024, FR-025 default tab, the journey
  - Step definitions in English Kotlin for every `@api` scenario, using the contracts of plan §2.5, in new steps files per area; reuse `ServerWorld` and the spec 004 steps
- **Out of scope:** Playwright specs (written by T06 and T07); production code; changing spec 004 scenarios.
- **Allowed files:**
  - `tests/acceptance/`
- **Done when:**
  - [ ] `scripts/test.sh acceptance` exits 0 (new scenarios are pending; spec 001 and 004 scenarios still run)
  - [ ] Temporarily running without the `@pending` filter compiles every step and fails only on missing endpoints or fields (say so in the report)
- **Status:** done

## T03 — Player characters and organizations backend

- **Branch / worktree:** `task/005-world-entities/03-pcs-organizations` (create with `scripts/branch.sh task 005-world-entities 03-pcs-organizations`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01, T02
- **Read first:** spec 005 §4 preamble, FR-001-FR-003, FR-012, FR-013, FR-017, FR-019, FR-023, FR-026, §8; plan 005 §2.3-§2.5, §3; US-004, US-010; `features/npcs/` (the pattern to follow); `adapters/rest/src/main/kotlin/io/github/ertyio/suiterol/rest/NpcRoutes.kt`; `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Composition.kt`; `tests/acceptance/features/player-characters/player-characters.feature`, `tests/acceptance/features/organizations/organizations.feature`
- **Scope:**
  - `features/player-characters`: PC model; create (active), get, list, update with merge semantics (including `active`); duplicate-name rule; `PcDescriber` (summary with `inactive`; fields `name`, `disambiguator`, `player`, `description`, `bonds`); indexing through `PcSearchIndexer` inside the write transaction; unit tests
  - `features/organizations`: organization model with type tags (the rules and suggestions of NPC roles), secret part and duplicate-name rule; `OrganizationDescriber` (with the `secret` field marked secret); `OrganizationSearchIndexer`; unit tests
  - Persistence: `playerCharacter.sq` and `organization.sq` (the tables already exist in `3.sqm`), repositories and integration tests
  - Routes of plan §2.5 for PCs, organizations and `organization-types`; `CampaignServices` accessors; wiring in `apps/api` (describer registry, indexers → search); regenerate the contract files
  - Campaign content counts (FR-026, plan §2.5): `contents.pcs` and `contents.organizations` from `count()` queries, wired in `apps/api`; write the `@api` FR-026 scenario in `campaigns/campaigns.feature` (`@spec-005 @FR-026 @T03 @api`) and its steps, and the `@ui` one tagged `@T07 @pending`
  - Remove `@pending` from the `@T03` scenarios once they pass
- **Out of scope:** attitudes, memberships, highlights and the `organizations` search field (T05); search changes (T04); web.
- **Allowed files:**
  - `features/player-characters/src/`, `features/organizations/src/`
  - `adapters/persistence-sqlite/src/main/sqldelight/**/playerCharacter.sq`, `adapters/persistence-sqlite/src/main/sqldelight/**/organization.sq`
  - `adapters/persistence-sqlite/src/main/kotlin/**/playercharacters/`, `adapters/persistence-sqlite/src/main/kotlin/**/organizations/`, `adapters/persistence-sqlite/src/test/kotlin/**/playercharacters/`, `adapters/persistence-sqlite/src/test/kotlin/**/organizations/`
  - `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/player-characters/player-characters.feature`, `tests/acceptance/features/organizations/organizations.feature`, `tests/acceptance/features/secrets/secret-part.feature`, `tests/acceptance/features/search/search.feature`, `tests/acceptance/features/campaigns/campaigns.feature`, `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh features/player-characters`, `scripts/test.sh features/organizations`, `scripts/test.sh` and `scripts/test.sh acceptance` exit 0; no `@T03` scenario is `@pending`
- **Status:** done

## T04 — NPC dimensions, secret parts and search changes

- **Branch / worktree:** `task/005-world-entities/04-npc-dimensions-secret-search` (create with `scripts/branch.sh task 005-world-entities 04-npc-dimensions-secret-search`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01, T02 (may run in parallel with T03)
- **Read first:** spec 005 §4 preamble, FR-006-FR-009, FR-017, FR-020, FR-021, FR-023, §8; plan 005 §2.3 (`npcs`, `locations`, `search` rows), §2.5 (`Npc`, `Location`, search), §3 (search paragraph); US-006, US-011, US-019; `features/npcs/`, `features/locations/`, `features/search/`; `tests/acceptance/features/npcs/npc-dimensions.feature`, `tests/acceptance/features/secrets/secret-part.feature`, `tests/acceptance/features/search/search.feature`
- **Scope:**
  - `features/npcs`: party stance and narrative status (nullable enums), secret part, merge semantics, list filters by value or `NONE`; `NpcDescriber` adds the `secret` field; unit tests
  - `features/locations`: secret part; `LocationDescriber` adds the `secret` field; unit tests
  - `features/search`: index secret fields with field key `secret`, never as a name-group row; `SearchEntities(query, types, limit = 50)` filters by type before the limit, in the exact and in the approximate step; unit tests
  - Persistence (`npc.sq`, `location.sq`, `search.sq`) and integration tests; routes (NPC fields and filters, location field, repeated `type` in search); regenerate the contract files
  - Remove `@pending` from the `@T04` scenarios once they pass
- **Out of scope:** the `organizations` search field and the performance test (T05); PCs and organizations (T03); web.
- **Allowed files:**
  - `features/npcs/src/`, `features/locations/src/`, `features/search/src/`
  - `adapters/persistence-sqlite/src/main/sqldelight/**/{npc,location,search}.sq`
  - `adapters/persistence-sqlite/src/main/kotlin/**/{npcs,locations,search}/`, `adapters/persistence-sqlite/src/test/kotlin/**/{npcs,locations,search}/`
  - `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/npcs/npc-dimensions.feature`, `tests/acceptance/features/secrets/secret-part.feature`, `tests/acceptance/features/search/search.feature`, `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh features/npcs`, `scripts/test.sh features/search`, `scripts/test.sh` and `scripts/test.sh acceptance` exit 0; no `@T04` scenario is `@pending`
- **Status:** done

## T05 — Relations backend: attitudes, memberships, "opera en", highlights and search by organization

- **Branch / worktree:** `task/005-world-entities/05-relations` (create with `scripts/branch.sh task 005-world-entities 05-relations`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T03, T04
- **Read first:** spec 005 FR-004, FR-005, FR-010, FR-011, FR-014, FR-015, FR-022-FR-025, NFR-004, §8; plan 005 §2.3 (`links` row and the highlights paragraph), §2.5, §3 (`link`, `link_highlight`), §4 (performance), §5; ADR-0009 §2, §5; US-007, US-010; `features/links/`; reports T03 and T04; `tests/acceptance/features/links/`
- **Scope:**
  - `features/links`:
    - attitudes: set or replace, remove, list by NPC, list by PC with `highlighted`; a note without a value is rejected
    - memberships: idempotent add, remove, members in the order of plan §2.5, organizations of an NPC, organizations of a PC with types, description and `highlighted`
    - "opera en": idempotent add, remove, locations of an organization with their paths, organizations of a location with `includeContained` and relative paths
    - highlights: only on a link that has the PC as an end; deleting a link deletes its highlights in the same transaction
    - new ports `OrganizationDetails` and `MembershipChanged`; unit tests
  - Persistence: `link.sq` queries for the new kinds and for `link_highlight`; integration tests (one link per kind and pair, highlight deleted with its link)
  - Search by organization (FR-022, FR-023): field `organizations` in `NpcDescriber` and `PcDescriber`, through a port declared by each feature; `OrganizationRenamed` in `features/organizations`, called on a rename or a disambiguator change; reindexers wired in `apps/api`, inside the write transaction; integration test of a rename
  - Routes of plan §2.5 (attitudes, members, "opera en", highlights); accessors; wiring; regenerate the contract files
  - NFR-004 performance test in `apps/api` (plan §4)
  - Remove `@pending` from the `@T05` scenarios once they pass
- **Out of scope:** web; deleting entities; any other indirect search field.
- **Allowed files:**
  - `features/links/`, `features/npcs/src/`, `features/player-characters/src/`, `features/organizations/src/`
  - `adapters/persistence-sqlite/src/main/sqldelight/**/link.sq`, `adapters/persistence-sqlite/src/main/kotlin/**/links/`, `adapters/persistence-sqlite/src/test/kotlin/**/links/`
  - `adapters/rest/src/`, `apps/api/src/`, `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/links/`, `tests/acceptance/features/player-characters/player-characters.feature`, `tests/acceptance/features/search/search.feature`, `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh features/links`, `scripts/test.sh apps/api`, `scripts/test.sh` and `scripts/test.sh acceptance` exit 0; no `@api` scenario is `@pending`
  - [ ] The performance test passes locally, and the report lists its medians
- **Status:** done

## T06 — Web: NPC dimensions, attitudes, secret part and search filters

- **Branch / worktree:** `task/005-world-entities/06-web-npcs-secret-search` (create with `scripts/branch.sh task 005-world-entities 06-web-npcs-secret-search`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T05
- **Read first:** spec 005 FR-005-FR-011, FR-017, FR-018, FR-020, FR-021, NFR-006, §8; plan 005 §2.6; US-006, US-007, US-011; `web/src/features/npcs/`, `web/src/features/locations/`, `web/src/features/search/`, `web/src/components/`; `tests/acceptance/features/npcs/npc-dimensions.feature`, `tests/acceptance/features/secrets/secret-part.feature`, `tests/acceptance/features/search/search.feature`
- **Scope:**
  - Shared components in `web/src/components/`: `SecretPart` (FR-018) and `InactiveMark`
  - NPCs:
    - stance and status selectors on the sheet, and list badges
    - the two combinable filters, not remembered
    - the "Actitud hacia los PJs" block: one row per PC from the PC list, active PCs first, inactive ones marked and editable, a note saved only with a value
    - `SecretPart`
  - Locations: `SecretPart` on the sheet
  - Search overlay:
    - type filter buttons, kept while the overlay is open
    - badges "PJ" and "Organización"
    - the "Parte secreta" field, with its fragment in the secret style
    - inactive PCs marked from the PC list query
  - i18n keys; Vitest tests; Playwright specs for the `@T06` `@ui` scenarios, driven by keyboard where they apply (NFR-006); remove their `@pending`
- **Out of scope:** PC and organization sections, routes and sheets, and opening PC or organization results (T07); the organization blocks of NPC and location sheets (T07).
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/npcs/npc-dimensions.feature`, `tests/acceptance/features/secrets/secret-part.feature`, `tests/acceptance/features/search/search.feature`, `tests/acceptance/features/links/attitudes.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0; no `@T06` scenario is `@pending`
- **Status:** done

## T07 — Web: PCs and organizations, the PC sheet tabs, selectors and the journey

- **Branch / worktree:** `task/005-world-entities/07-web-pcs-organizations` (create with `scripts/branch.sh task 005-world-entities 07-web-pcs-organizations`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T06
- **Read first:** spec 005 FR-001-FR-005, FR-012-FR-016, FR-024-FR-026, NFR-006, §8 ("PC sheet" and the organization assumptions); plan 005 §2.6; US-004, US-010; `web/src/app/`; `web/src/components/`; `web/src/features/npcs/`, `web/src/features/locations/`; `tests/acceptance/features/player-characters/player-characters.feature`, `tests/acceptance/features/links/memberships.feature`, `tests/acceptance/features/journeys/connected-world.feature`
- **Scope:**
  - Routes and side bar of plan §2.6 ("PJs", "PNJs", "Ubicaciones", "Organizaciones"); opening PC and organization results from the search overlay
  - `EntitySelect` (generalizes and replaces `LocationSelect`) and `RelationItem` (collapsible with header, star and body) in `web/src/components/`
  - PCs:
    - list with the active PCs and a folded "Inactivos" group
    - creation dialog with the duplicate-name flow
    - sheet with the always-visible header and the tabs:
      - "Destacadas": the default tab, except "Ficha" right after creation; explains how to highlight when empty
      - "Ficha"
      - "PNJs (n)"
      - "Organizaciones (n)", with "Añadir organización"
    - highlights toggled from any tab
  - Organizations:
    - list and creation dialog
    - sheet with type tags and their suggestions
    - members: "Añadir miembro", inactive PCs marked
    - "opera en": "Añadir ubicación", with paths
    - `SecretPart`
  - "Organizaciones" block on the NPC sheet; organizations block on the location sheet with "Incluir las ubicaciones contenidas"
  - Delete campaign dialog: the four counts in the order PJs, PNJs, Ubicaciones, Organizaciones (FR-026)
  - i18n keys; Vitest tests; Playwright specs for the `@T07` `@ui` scenarios and the grown journey, driven by keyboard where they apply (NFR-006); remove their `@pending`
- **Out of scope:** tabs or highlights on other sheets; deleting PCs or organizations; portraits (empty slot only).
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/player-characters/player-characters.feature`, `tests/acceptance/features/links/memberships.feature`, `tests/acceptance/features/journeys/connected-world.feature`, `tests/acceptance/features/campaigns/campaigns.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0
  - [ ] No tag line has `@pending` (`grep -rn '^ *@.*@pending' tests/acceptance/features` finds nothing)
- **Status:** done

## T08 — Web: create from the selectors and confirm "Sin indicar" (owner's manual test)

- **Branch / worktree:** `task/005-world-entities/08-create-from-selectors` (create with `scripts/branch.sh task 005-world-entities 08-create-from-selectors`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T07
- **Read first:** spec 005 FR-011, FR-014-FR-016, FR-027, §8 (T07 assumptions, owner's manual test, the FR-027 **New** assumptions); spec 004 FR-013, FR-014, FR-022; `web/src/components/EntitySelect.tsx`; the creation dialogs in `web/src/features/*/`; `web/src/features/npcs/AttitudeBlock.tsx`; `tests/acceptance/features/links/memberships.feature`, `tests/acceptance/features/links/attitudes.feature`; report T07
- **Scope:**
  - `EntitySelect`: "Crear <tipo> «texto»" entries for the typed text (FR-027), opening the creation dialog of that type with the name filled in and the duplicate-name flow; on save, create and link at once and stay on the sheet
  - Every "Añadir …" selector: members (NPC and PC), organizations of an NPC, a PC and a location, locations where an organization operates, frequented locations of an NPC
  - Attitude rows: confirmation before "Sin indicar" deletes an attitude with a note; cancelling restores the value (FR-011)
  - i18n keys; Vitest tests; Playwright specs for the `@T08` `@ui` scenarios; remove their `@pending`
- **Out of scope:** several notes per attitude (US-033); backend or API changes (creation and linking use the existing routes); keyboard work beyond what the scenarios drive.
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/links/memberships.feature`, `tests/acceptance/features/links/attitudes.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0
  - [ ] No tag line has `@pending` (`grep -rn '^ *@.*@pending' tests/acceptance/features` finds nothing)
- **Status:** in-progress
