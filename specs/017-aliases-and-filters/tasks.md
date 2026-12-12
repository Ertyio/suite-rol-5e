---
spec: "017"
status: draft            # draft | approved | in-progress | done
---

# Tasks — Spec 017 Aliases, mentions with their own text, filters and "Añadir relación"

> Each task is a self-contained brief: a sub-agent receives ONLY this block plus
> the files it links. It must be executable without the orchestrator's context.

## T01 — Feature files and Cucumber step definitions

- **Branch / worktree:** `task/017-aliases-and-filters/01-acceptance-scenarios` (create with `scripts/branch.sh task 017-aliases-and-filters 01-acceptance-scenarios`)
- **Agent / model tier:** test-writer · Sonnet
- **Depends on:** — (runs in parallel with T02)
- **Read first:** spec 017 (all); `specs/017-aliases-and-filters/decisions.md` (DM walkthrough); plan 017 §1, §2.1, §2.7, §4, §8 (every row); US-038, US-039, US-040 (`docs/discussion/stories/`); `format/v2/FORMATO.md` (the part on mentions, lines ~60-75); style: `tests/acceptance/features/mentions/`, `tests/acceptance/features/search/`, `tests/acceptance/features/relations/`, `tests/acceptance/features/portability/format-v2.feature`, `tests/acceptance/features/npcs/` (the existing NPC filters); `tests/acceptance/src/test/kotlin/io/github/ertyio/suiterol/acceptance/` (`ServerWorld.kt`, `Kind.kt`, `Labels.kt` and the steps of mentions, search, NPCs, organizations, locations, character classes, free relations, deletion, package v2); `tests/acceptance/CLAUDE.md`
- **Scope:**
  - New files `aliases/aliases.feature`, `aliases/mentions-own-text.feature`, `filters/filters.feature`, `relations/add-relation-from-sheet.feature`, `portability/aliases-portability.feature`, Spanish Gherkin (`# language: es`): one scenario per row of plan §8 that names one (titles of spec §6; refine them only if needed and give the final ones in the report), plus one `@api` scenario for FR-025 (folding and oldest spelling) and the walkthrough's four cases as written in `decisions.md`; tags `@spec-017 @FR-nnn @Tnn @pending` plus `@api` or `@ui`, with the task of the "Task" column (where a row names two tasks, `@api` takes the backend one and `@ui` the web one)
  - Fixed texts: the last column of plan §8 and the UI texts of spec §4 (exact)
  - In `@api` steps, an alias is written in a text as `[<alias>]{.alias}` and an own-text mention as `@[<text>](entity:<uuid>?own)` (plan §2.1); search results read `alias` and `matchedField`; filters use `GET /classification-values?type=` and the repeatable `value` parameter (plan §2.7)
  - Step definitions in English Kotlin for every `@api` scenario; packages built in the test as the package v2 steps do; reuse `ServerWorld` and the earlier steps
- **Out of scope:** Playwright specs (T04, T05); production code.
- **Allowed files:**
  - `tests/acceptance/features/aliases/`, `tests/acceptance/features/filters/`, `tests/acceptance/features/relations/add-relation-from-sheet.feature`, `tests/acceptance/features/portability/aliases-portability.feature`
  - `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh acceptance` exits 0 (the new scenarios are pending; the others still run)
  - [ ] Running once without the `@pending` filter compiles every step and fails only on the missing behaviour (say so in the report)
  - [ ] Report written with `scripts/new-doc.sh report 017-aliases-and-filters T01`
- **Status:** todo

## T02 — Backend aliases, own-text mentions and format v2

- **Branch / worktree:** `task/017-aliases-and-filters/02-aliases-backend` (create with `scripts/branch.sh task 017-aliases-and-filters 02-aliases-backend`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** — (runs in parallel with T01; enables its `@T02` scenarios once T01 is merged into the session branch)
- **Read first:** spec 017 §2-§5 (FR-003-FR-010, FR-012, FR-013, FR-015-FR-018, NFR-001, NFR-003); plan 017 §1, §2.1-§2.3 (T02 rows), §2.5-§2.7 (T02 rows), §3, §4, §5; ADR-0018; `features/links/src/main/kotlin/io/github/ertyio/suiterol/features/links/` (`domain/MentionTokens.kt`, `application/MentionUseCases.kt`); `features/search/src/main/kotlin/io/github/ertyio/suiterol/features/search/` (`domain/Words.kt`, `application/SearchUseCases.kt`, `application/SearchIndexStore.kt`); `adapters/persistence-sqlite/src/main/kotlin/io/github/ertyio/suiterol/adapters/persistencesqlite/search/SqliteSearchIndexStore.kt` and its test; `adapters/persistence-sqlite/CLAUDE.md`; `adapters/markdown/src/main/kotlin/io/github/ertyio/suiterol/adapters/markdown/MarkdownPlainText.kt`; `features/portability/src/main/kotlin/io/github/ertyio/suiterol/features/portability/domain/` (`StoredMentions.kt`, `InlineLinks.kt`, `MarkdownBody.kt`, `FormatDocuments.kt`, `FormatSample.kt`, `PackageRenderer.kt`); `adapters/rest/src/main/kotlin/io/github/ertyio/suiterol/rest/SearchRoutes.kt`; `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/SearchPerformanceTest.kt`; the `@T02` scenarios once T01 is merged (ask the orchestrator if they are not there)
- **Scope:**
  - Own-text tokens (plan §2.1, §2.2): parse and render `?own`; `SyncMentions` and `MentionsRenamed` leave own-text labels alone (unit tests first); deletion keeps the shown text (test)
  - Aliases in the search (plan §2.3, T02 rows): `AliasMarks`, the alias fields of `IndexDocument`, the `aliasFields` ranking in the port and in `SqliteSearchIndexStore` (integration tests: single-alias rule, name wins, secret alias), `EntityResult.alias`, `@` by alias prefix, one result per entity
  - `MarkdownPlainText` reads alias spans as their content (plan §2.6), bold inside included
  - Format v2 (plan §2.5): export, the import rule of FR-017 for v1 and v2, the check reports nothing new, `FORMATO.md` and `esquema.json` regenerated with `./gradlew formatUpdate`; `format/v1/` unchanged
  - `SearchResultDto.alias`; regenerate `openapi/openapi.json` and `web/src/api/schema.d.ts`
  - `SearchPerformanceTest`: one alias per entity in its data, same 500 ms limit (3× on CI)
  - Remove `@pending` from every `@T02` scenario once it passes
- **Out of scope:** filters and `Classification` (T03); web components (T04, T05; the regenerated client is the only web file); the relation index, information items, common knowledge (spec §3); `core/**`; step definitions (the orchestrator's; report a wrong one with the exact fix).
- **Allowed files:**
  - `features/links/src/`, `features/search/src/`, `features/portability/src/`
  - `adapters/markdown/src/`, `adapters/persistence-sqlite/src/`, `adapters/rest/src/`
  - `apps/api/src/`
  - `format/v2/`
  - `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/aliases/aliases.feature`, `tests/acceptance/features/aliases/mentions-own-text.feature`, `tests/acceptance/features/portability/aliases-portability.feature`
- **Done when:**
  - [ ] `scripts/test.sh features/links`, `scripts/test.sh features/search`, `scripts/test.sh features/portability`, `scripts/test.sh adapters/markdown`, `scripts/test.sh adapters/persistence-sqlite`, `scripts/test.sh adapters/rest`, `scripts/test.sh apps/api`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0
  - [ ] `scripts/test.sh acceptance --tags '@T02'` exits 0 and no `@T02` scenario is `@pending`
  - [ ] `git diff main -- format/v1/ tests/architecture/ core/` is empty
  - [ ] Report written with `scripts/new-doc.sh report 017-aliases-and-filters T02`
- **Status:** todo

## T03 — Backend filters by type and role

- **Branch / worktree:** `task/017-aliases-and-filters/03-filters-backend` (create with `scripts/branch.sh task 017-aliases-and-filters 03-filters-backend`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01, T02 (merged into the session branch)
- **Read first:** spec 017 §2-§5 (FR-019-FR-021, FR-024-FR-026, NFR-001, NFR-004); plan 017 §1, §2.3 (T03 rows), §2.4, §2.7 (T03 rows), §4; `core/entity-graph/src/main/kotlin/io/github/ertyio/suiterol/core/entitygraph/EntityTypeDefinition.kt`; `core/campaign` `NameKey`; the `…Type.kt` definitions and list use cases of `features/locations`, `features/organizations`, `features/concepts`, `features/items`; `features/npcs/.../application/NpcUseCases.kt` (the list with `DimensionFilter`); `features/player-characters/.../application/PcUseCases.kt`; `features/links/.../application/CharacterUseCases.kt` (`HAS_CLASS`); `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/types/` (`EntityTypes.kt`, `NpcWiring.kt`, `PcWiring.kt`, `CharacterClassWiring.kt`), `Composition.kt`; `adapters/rest/src/main/kotlin/io/github/ertyio/suiterol/rest/` (`SearchRoutes.kt`, `NpcRoutes.kt`, `LocationRoutes.kt`, `OrganizationRoutes.kt`, `ConceptRoutes.kt`, `ItemRoutes.kt`, `PlayerCharacterRoutes.kt`); `tests/architecture` rule `entity-type-named-outside`; the `@T03` scenarios of `filters/filters.feature`
- **Scope:**
  - `core/entity-graph` (plan §2.4): `Classification`, `ClassificationKind`, `ClassLabel`, the default member, tests, API dump
  - The four `TYPE` classifications in their features, the two `ROLE` ones in `apps/api` wiring (text roles + class names of `HAS_CLASS`, no specializations), each with unit tests
  - `features/search` `Classifications.kt` (`FilterValues`, `ClassifiedIds`: folding, counts of distinct entities, oldest spelling, alphabetical order) and `SearchEntities(only)` (plan §2.3, T03 rows)
  - Routes of plan §2.7 marked T03, with `testApplication` tests only for what scenarios do not cover (`400` cases); regenerate `openapi/openapi.json` and `web/src/api/schema.d.ts`
  - New `FilterPerformanceTest` in `apps/api` (values of a filter under 500 ms on the performance campaign; 3× on CI) and a filtered search in `SearchPerformanceTest`
  - Remove `@pending` from every `@T03` scenario once it passes
- **Out of scope:** web (T05; the regenerated client is the only web file); remembered filters, specializations, pinned views (spec §3); any new `EntityType` name outside the allowed places (NFR-004: the Konsist exempt list stays unchanged); step definitions (report a wrong one with the exact fix).
- **Allowed files:**
  - `core/entity-graph/src/`, `core/entity-graph/api/`, `core/entity-graph/MODULE.md`
  - `features/search/src/`, `features/locations/src/`, `features/organizations/src/`, `features/concepts/src/`, `features/items/src/`, `features/npcs/src/`, `features/player-characters/src/`, `features/links/src/`, `features/character-classes/src/`
  - `adapters/persistence-sqlite/src/`, `adapters/rest/src/`
  - `apps/api/src/`
  - `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/filters/filters.feature`
- **Done when:**
  - [ ] `scripts/test.sh core`, `scripts/test.sh features/search`, `scripts/test.sh adapters/rest`, `scripts/test.sh apps/api`, the level of each other module changed, `scripts/test.sh` and `scripts/test.sh e2e` exit 0
  - [ ] `scripts/test.sh acceptance --tags '@T03'` exits 0 and no `@T03` scenario is `@pending`
  - [ ] `git diff main -- tests/architecture/` is empty
  - [ ] Report written with `scripts/new-doc.sh report 017-aliases-and-filters T03`
- **Status:** todo

## T04 — Web: aliases and own-text mentions in the editor, "Añadir relación"

- **Branch / worktree:** `task/017-aliases-and-filters/04-editor-web` (create with `scripts/branch.sh task 017-aliases-and-filters 04-editor-web`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01, T02 (merged into the session branch); runs in parallel with T03
- **Read first:** spec 017 §4 (FR-001-FR-003, FR-006, FR-010, FR-011, FR-014, FR-027-FR-029), §5 (NFR-002, NFR-003); plan 017 §2.1, §2.8 (T04 rows), §4, §5; `web/CLAUDE.md`; `web/src/components/` (`RichTextEditor.tsx`, `richTextExtensions.ts`, `mentionToken.ts`, `mentionExtension.tsx`, `mentionSearch.ts`, `MentionList.tsx`, `SecretPart.tsx`, `FreeRelationsGroup.tsx` and their tests, `mentionRoundTrip.test.ts`, `richTextRoundTrip.test.ts`); `web/src/features/relations/RelationDialog.tsx`; the sheets that use those editors (`web/src/features/{npcs,locations,organizations,concepts,items,character-classes,player-characters}/*Sheet.tsx`, `PcRelations.tsx`); `web/src/i18n/es.json` (`richText`, `groups`); `web/e2e/mentions.spec.ts`, `web/e2e/relations.spec.ts`, `web/e2e/keyboard.ts`; the `@T04` scenarios
- **Scope:**
  - Round-trip tests first for every case of plan §2.1, then the `alias` mark, the `ownText` attribute and the tokenizers
  - The "Alias" control (only with `aliases`, on the fields of FR-001), its disabled states (FR-003), the look (FR-002); the "Texto de la mención" control and `MentionTextDialog` (FR-011: a click and Enter still open the sheet); the `@` item "<name> · alias: <alias>" and the own text on pick (FR-006, FR-010); tooltips (FR-014)
  - "Añadir relación" in `FreeRelationsGroup` (FR-027-FR-029), on every sheet with the group and on the PC's tab
  - Vitest for texts, states, accessible names and NFR-003; Playwright `web/e2e/aliases.spec.ts` (new) for the `@T04` scenarios of `aliases.feature` and `mentions-own-text.feature` (walkthrough 1), and `web/e2e/relations.spec.ts` for those of `add-relation-from-sheet.feature` (walkthrough 4); remove their `@pending`
  - New keys of `es.json` only under `richText` and `groups` (T05 edits other sections)
- **Out of scope:** `SearchOverlay.tsx`, the list pages and filters (T05); backend files; the regenerated client (T02, T03); a different look for own-text mentions (spec §3).
- **Allowed files:**
  - `web/src/components/`
  - `web/src/features/npcs/NpcSheet.tsx`, `web/src/features/locations/LocationSheet.tsx`, `web/src/features/organizations/OrgSheet.tsx`, `web/src/features/concepts/ConceptSheet.tsx`, `web/src/features/items/ItemSheet.tsx`, `web/src/features/character-classes/CharacterClassSheet.tsx`, `web/src/features/player-characters/PcSheet.tsx`, `web/src/features/player-characters/PcRelations.tsx`, `web/src/features/relations/RelationDialog.tsx`
  - `web/src/features/**/*.test.tsx`
  - `web/src/i18n/es.json`
  - `web/e2e/aliases.spec.ts`, `web/e2e/relations.spec.ts`, `web/e2e/mentions.spec.ts`, `web/e2e/keyboard.ts`
  - `tests/acceptance/features/aliases/aliases.feature`, `tests/acceptance/features/aliases/mentions-own-text.feature`, `tests/acceptance/features/relations/add-relation-from-sheet.feature`
- **Done when:**
  - [ ] `scripts/test.sh web` and `scripts/test.sh` exit 0
  - [ ] `scripts/test.sh e2e web/e2e/aliases.spec.ts web/e2e/relations.spec.ts web/e2e/mentions.spec.ts web/e2e/rich-texts.spec.ts` exits 0
  - [ ] No `@T04` scenario is `@pending`
  - [ ] Report written with `scripts/new-doc.sh report 017-aliases-and-filters T04`
- **Status:** todo

## T05 — Web: filters by type and role, search control and alias results

- **Branch / worktree:** `task/017-aliases-and-filters/05-filters-web` (create with `scripts/branch.sh task 017-aliases-and-filters 05-filters-web`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T03, T04 (merged into the session branch)
- **Read first:** spec 017 §4 (FR-004, FR-005, FR-019-FR-026), §5 (NFR-002, NFR-003); plan 017 §2.7, §2.8 (T05 rows), §4; `web/CLAUDE.md`; `web/src/features/search/SearchOverlay.tsx` and its tests; `web/src/entityTypes/` (`index.ts`, `orders.ts`, `types.ts`); the list pages `web/src/features/{locations,organizations,concepts,items,npcs,player-characters}/*Page.tsx` and `LocationTree.tsx` with their tests (`NpcsPage.tsx`: the existing filters to follow); `web/src/i18n/es.json` (`search`, the NPC filters); `web/e2e/search.spec.ts`, `web/e2e/keyboard.ts`; the `@T05` scenarios
- **Scope:**
  - `ClassificationFilter` (FR-019, FR-020, FR-023, NFR-002) on the six lists, with the values route and the `value` parameter (plan §2.7); not remembered; empty state with "Quitar filtros"
  - The flat locations list with paths while filtered (FR-022)
  - The search's second control "Tipo"/"Rol" after the entity type filter, cleared by "Todos" or another type (FR-024); the result line "alias: <alias>", with the secret mark when `matchedField` is `secret` (FR-004, FR-005)
  - Vitest for texts, states and accessible names; Playwright `web/e2e/filters.spec.ts` (new) for the `@T05` scenarios of `filters.feature` (walkthrough 3) and `web/e2e/search.spec.ts` for the one of `aliases.feature` (walkthrough 2); remove their `@pending`
  - New keys of `es.json` only under a new `filters` key and `search`
- **Out of scope:** the editor, mentions and `FreeRelationsGroup` (T04); backend files; remembered filters, pinned views (spec §3).
- **Allowed files:**
  - `web/src/components/ClassificationFilter.tsx`, `web/src/components/ClassificationFilter.test.tsx`
  - `web/src/features/search/`
  - `web/src/features/locations/`, `web/src/features/organizations/`, `web/src/features/concepts/`, `web/src/features/items/`, `web/src/features/npcs/`, `web/src/features/player-characters/` (pages, trees, hooks and their tests; not the sheets T04 changed)
  - `web/src/i18n/es.json`
  - `web/e2e/filters.spec.ts`, `web/e2e/search.spec.ts`, `web/e2e/keyboard.ts`
  - `tests/acceptance/features/filters/filters.feature`, `tests/acceptance/features/aliases/aliases.feature`
- **Done when:**
  - [ ] `scripts/test.sh web` and `scripts/test.sh` exit 0
  - [ ] `scripts/test.sh e2e web/e2e/filters.spec.ts web/e2e/search.spec.ts web/e2e/npcs.spec.ts web/e2e/locations.spec.ts` exits 0
  - [ ] No `@T05` scenario is `@pending`
  - [ ] Report written with `scripts/new-doc.sh report 017-aliases-and-filters T05`
- **Status:** todo
