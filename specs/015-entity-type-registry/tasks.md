---
spec: "015"
status: in-progress      # draft | approved | in-progress | done
---

# Tasks — Spec 015 Entity type registry

> Each task is a self-contained brief: a sub-agent receives ONLY this block plus
> the files it links. It must be executable without the orchestrator's context.

Rules for every task: no behaviour change (NFR-001). Never delete, skip or weaken a test; an existing test changes only
where it reaches an internal that moved, and the report lists each changed test with the reason. No new dependency
(NFR-004). New source files start with the SPDX comment.

## T01 — Contract, definitions, registry and wiring files

- **Branch / worktree:** `task/015-entity-type-registry/01-definitions` (create with `scripts/branch.sh task 015-entity-type-registry 01-definitions`)
- **Agent / model tier:** implementer · Opus (circular wiring)
- **Depends on:** —
- **Read first:** spec FR-001-FR-004, NFR-001, NFR-005; plan §2.1-§2.3, §5; `core/entity-graph/src/main` (`EntityDescriber.kt`, `EntityType.kt`, `MentionField.kt`); `apps/api/src/main` (`Composition.kt`, `KnowledgeWiring.kt`, `PortabilityWiring.kt`); in each owning feature, `application/*Describer.kt` and `application/Ports.kt`; `CompositionTest.kt`, `PortabilityWiringTest.kt`
- **Scope:**
  - The contract of plan §2.1 without `PackageEntry` and `PackageSample` (T02), with KDoc; `EntityTypeRegistry` and its check; `./gradlew :core:entity-graph:apiDump`
  - One definition per owning feature (plan §2.2). Roles: organization, location, class and concept `SOURCE`; PC `HOLDER`; NPC and information `NONE`. Search traits: only information has any
  - Package `api/types`: the list, the campaign context and one wiring file per type (plan §2.3). Move there `LocationHierarchy`, `LinkedAbout`, `InfoItemIndexer`, `classUseCases` and the name helpers of one type
  - `Composition.kt` and `KnowledgeWiring.kt` lose every per-type block, list, map and `when`: counts, describers, porting owners, refs to reindex, reading and rewriting of texts. The `COMMON_KNOWLEDGE` field stays handled by field, not by type
  - Start-up check when `Composition` is created; a test that a list without a type, or with one twice, fails with its name, and that the check takes under 10 ms (30 ms with `CI=true`)
  - Keep the three orders of plan §2.3; reading the contents of a campaign does not trigger the relation index check
- **Out of scope:** the consumers inside `knowledge`, `portability` and `search` (T02: until then `apps/api` passes them what they take today); REST (T03); the architecture rule (T05); grouping `CampaignServices`.
- **Allowed files:**
  - `core/entity-graph/`
  - `features/{npcs,locations,player-characters,organizations,information,character-classes,concepts}/src/`
  - `apps/api/src/`
- **Done when:**
  - [ ] `scripts/test.sh <module path>` for `core/entity-graph`, each owning feature and `apps/api`, then `scripts/test.sh`, exit 0
  - [ ] `scripts/test.sh acceptance` exits 0 with no change under `tests/`
  - [ ] No `EntityType` value is named in `Composition.kt`, `KnowledgeWiring.kt` or `PortabilityWiring.kt`
  - [ ] Report written with `scripts/new-doc.sh report 015-entity-type-registry T01`
- **Status:** done

## T02 — Backend consumers: knowledge, portability, search

- **Branch / worktree:** `task/015-entity-type-registry/02-consumers` (create with `scripts/branch.sh task 015-entity-type-registry 02-consumers`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01 (merged); runs in parallel with T03
- **Read first:** spec FR-001, FR-004, FR-007, FR-008, NFR-002; plan §2.1, §2.4, §5; the T01 report; `features/knowledge/src/main` (`Knowledge.kt`, `KnowledgePorting.kt`); `features/portability/src/main` (`PackageLayout.kt`, `FormatSample.kt`, `FormatDeclarations.kt`, `FormatDocuments.kt`, `Ports.kt`, and the uses of `PackageFolder` found with grep); `features/search/src/main` (`Words.kt`, `SearchIndexStore.kt`, `SearchUseCases.kt`); `SqliteSearchIndexStore.kt`
- **Scope:**
  - `PackageEntry` and `PackageSample` in `core/entity-graph`, filled in by each definition with the values of `PackageFolder`, `folderNoun` and `FormatSample`; a sample refers to others by name, never by type. `apiDump`
  - `knowledge`, `portability` and `search` as in plan §2.4. `PackageFolder`, `BLOCK_SOURCE_TYPES`, `folderNoun`, `exampleOf` and the per-type default of `weak` disappear
  - `knowledge` keeps naming `PC` for the copies and `ORGANIZATION` for the copy of a deleted source (exempt)
  - The unit tests of `portability` cannot import features: move today's sample and folder values to its test sources
  - A `KnowledgePortingTest` case per role, with `NONE` giving no keys and no sections
- **Out of scope:** running `formatUpdate` or editing `format/`: a drift means the refactor is wrong. Searching or sorting improvements. `adapters/rest` and `web/` (T03).
- **Allowed files:**
  - `core/entity-graph/`
  - `features/{npcs,locations,player-characters,organizations,information,character-classes,concepts}/src/`
  - `features/{knowledge,portability,search}/src/`
  - `adapters/persistence-sqlite/src/main/kotlin/io/github/ertyio/suiterol/adapters/persistencesqlite/search/`
  - `adapters/persistence-sqlite/src/test/`
  - `apps/api/src/main/`
  - `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/{CompositionTest,FormatDocumentsTest,FormatTool,PortabilityWiringTest,PortabilityFixtures,PortabilityRoundTripTest}.kt`
- **Done when:**
  - [ ] `scripts/test.sh <module path>` for each module changed, then `scripts/test.sh` (includes `formatCheck`), exit 0, with no change under `format/`
  - [ ] `scripts/test.sh acceptance` and the whole `scripts/test.sh e2e` (persistence adapter changed) exit 0
  - [ ] Report written with `scripts/new-doc.sh report 015-entity-type-registry T02`
- **Status:** in-progress

## T03 — REST: the entity type as an enumeration, contents per type

- **Branch / worktree:** `task/015-entity-type-registry/03-rest-contract` (create with `scripts/branch.sh task 015-entity-type-registry 03-rest-contract`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01 (merged); runs in parallel with T02
- **Read first:** spec FR-004, FR-006; plan §1 (spike), §2.4, §9.2; `adapters/rest/src/main` (`CampaignRoutes.kt`, `SearchRoutes.kt`, and the DTO fields found with grep of `type.name` and `val type: String`); `web/src/features/campaigns/DeleteCampaignModal.tsx`
- **Scope:**
  - DTO fields that hold an entity type become `EntityType`; the `type` of a problem (RFC 9457) stays a string
  - `SearchResultDto.type`: a serializer whose enum descriptor is `EntityType.entries` plus `RELATION`, without naming any type
  - `contents` becomes a map from type to count, with every type present even at 0
  - `./gradlew openApiUpdate`, then `npm run api:generate` in `web/`
  - Web: only what the new contract needs; the campaign deletion dialog shows the same sentence. The registry is T04
  - The 14 steps `el campo "contents.<…>"` take the new names; nothing else changes in the `.feature` files
- **Out of scope:** the PC and NPC routes of `CharacterRoutes.kt` (exempt); the rest of the web.
- **Allowed files:**
  - `adapters/rest/src/`
  - `openapi/openapi.json`
  - `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/{ConceptRoutesTest,ClassRoutesTest,PortabilityRoutesTest,OpenApiToolTest,ServerTest}.kt`
  - `web/src/`
  - `tests/acceptance/features/campaigns/campaigns.feature`
  - `tests/acceptance/features/character-classes/character-classes.feature`
  - `tests/acceptance/features/concepts/world-concepts.feature`
- **Done when:**
  - [ ] `scripts/test.sh adapters/rest`, `scripts/test.sh apps/api`, `scripts/test.sh web` and `scripts/test.sh` (includes `openApiCheck`) exit 0
  - [ ] `scripts/test.sh acceptance` and `scripts/test.sh e2e campaigns.spec.ts search.spec.ts` exit 0
  - [ ] The generated web types list the seven types in every field that holds an entity type
  - [ ] Report written with `scripts/new-doc.sh report 015-entity-type-registry T03`
- **Status:** in-progress

## T04 — Web registry and generic views

- **Branch / worktree:** `task/015-entity-type-registry/04-web-registry` (create with `scripts/branch.sh task 015-entity-type-registry 04-web-registry`)
- **Agent / model tier:** implementer · Opus (about 25 files, import cycle)
- **Depends on:** T03 (merged)
- **Read first:** spec FR-004, FR-009-FR-011, NFR-001; plan §2.5, §5; the T03 report; in `web/src/components/`: `useOpenEntity.ts`, `MentionList.tsx`, `MentionedInBlock.tsx`, `EntitySelect.tsx`, `CreateEntityContext.tsx`, `DeleteEntityDialog.tsx`; `web/src/app/createEntityDialogs.tsx`; `web/src/features/relations/` (`EntityLink.tsx`, `useEntityIndex.ts`); `web/src/features/search/SearchOverlay.tsx`; `web/src/features/information/InformationSheet.tsx`; `web/src/features/campaigns/DeleteCampaignModal.tsx`
- **Scope:**
  - `web/src/entityTypes/` and one `entityType.tsx` per type feature (plan §2.5), with a unit test of routes, orders and groups
  - Every route switch becomes `EntitySheetLink` or the entry's `sheet`: the files above, plus `ImageCard.tsx`, `ClassHolders.tsx` and `OrgMembers.tsx` where they only choose a link, a badge or a colour
  - Search filters and badges, mention list, entity index, selector, creation dialogs, deletion menu and the sentence of the campaign deletion dialog read the registry. Filters, selectors and that sentence keep today's three orders
  - `EntityKind`, `CreatableKind`, `DeletableKind` and the `npc`/`pc` kinds of `LocationPeople.tsx` become API names; `member`, `entity` and `any` stay as groups
  - i18n keys under `entityTypes.<TYPE>`; no Spanish text changes
  - Exempt, may stay: `typedKinds.ts`, `typedRelation.ts`, `typedPair.ts`, `RowPortrait`, inactive PCs, PC knowledge, and what only an information item has in «Mencionado en»
  - The report lists, from a grep of the seven names, each place left outside the registry and why
- **Out of scope:** any visible change; the sidebar and the route table of `router.tsx` (the type's own pages).
- **Allowed files:**
  - `web/src/`
- **Done when:**
  - [ ] `scripts/test.sh web` and `scripts/test.sh` exit 0
  - [ ] The whole `scripts/test.sh e2e` exits 0 with no change under `web/e2e/`
  - [ ] Removing one line of the registry makes the type check fail (tried and reported, not committed)
  - [ ] Report written with `scripts/new-doc.sh report 015-entity-type-registry T04`
- **Status:** todo

## T05 — Architecture rule and documentation

- **Branch / worktree:** the session worktree (small; done by the orchestrator)
- **Agent / model tier:** orchestrator
- **Depends on:** T02, T03 and T04 (merged)
- **Read first:** spec FR-004, FR-005, FR-012; plan §9.1 as the owner answered it; `tests/architecture/src/test/kotlin`
- **Scope:**
  - Rule `entity-type-named-outside`: a production file that names an `EntityType` value (qualified or imported) fails, unless it is in `core/entity-graph`'s `EntityType.kt` or `LinkKind.kt`, in the exempt list, or in an owning feature or a wiring file that names a single type. A feature is an owner when it has an `EntityTypeDefinition`, so a new type does not touch the rule
  - The exempt list next to the rule: file and reason, one line each; a listed file that no longer names a type fails too
  - Violating fixture `entity-type-named-outside` and a compliant case
  - `CLAUDE.md` (Entities section) and `docs/discussion/modules.md` (contents of `core/entity-graph` and `apps/api`, and the steps to add an entity type, in Spanish)
- **Out of scope:** the web (its check is the compiler).
- **Allowed files:**
  - `tests/architecture/src/`
  - `CLAUDE.md`
  - `docs/discussion/modules.md`
- **Done when:**
  - [ ] `scripts/test.sh` exits 0
  - [ ] The steps in `modules.md` match what T06 had to touch
- **Status:** todo

## T06 — Probe type (never merged)

- **Branch / worktree:** `task/015-entity-type-registry/06-probe-type` (create with `scripts/branch.sh task 015-entity-type-registry 06-probe-type`); deleted at the end, unmerged
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T05
- **Read first:** spec NFR-003; `docs/discussion/modules.md` §5, steps to add an entity type; `features/concepts/` as the model
- **Scope:**
  - Add a throwaway type `PROBE` with only a name, following the steps of `modules.md`: first only the `EntityType` value, noting what fails (backend start, web type check); then the minimum to compile, start, create one, find it in the search, mention it, export it and import it
  - Report every file touched, classed as: the type's own (module, persistence, REST routes, web pages), allowed by NFR-003, or **extra**. Each extra is a finding with file and line
- **Out of scope:** fixing the extras; tests of the probe; merging. Generated files and drift checks may differ here.
- **Allowed files:**
  - `core/entity-graph/`, `features/`, `adapters/`, `apps/api/`, `web/`, `openapi/`, `format/`, `settings.gradle.kts`
- **Done when:**
  - [ ] The list of files is compared with NFR-003
  - [ ] Report written with `scripts/new-doc.sh report 015-entity-type-registry T06`; the orchestrator copies only the report to the session branch
- **Status:** todo

## Orchestrator checkpoints

- Before merging T02: the export of the test campaign with `main` (plan §7). After it: export with the branch and `cmp`.
- Full suite (fast, `acceptance`, `e2e`, `web`) after T02+T03, after T04 and before `build-done`.
