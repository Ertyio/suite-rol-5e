---
spec: "015"
status: approved         # draft | approved | superseded (owner, 2026-12-11)
---

# Plan — Spec 015 Entity type registry

> The HOW. The spec is the WHAT. If writing this plan reveals a gap in the spec,
> fix the spec first.

## 1. Approach

A refactor in five steps, each leaving the whole suite green: (1) the contract in `core/entity-graph`, one definition
per owning feature, the registry and one wiring file per type in `apps/api`; (2) the backend consumers (`knowledge`,
`portability`, `search`) read the registry; (3) the REST contract declares the type as an enumeration; (4) the web
registry and the generic views; (5) the architecture rule and the docs. A probe type then measures NFR-003.

The existing suite is the safety net, so there is no test-writer task: the implementers write the unit tests of the
new pieces (§4) and change an existing test only where it reaches an internal that moved, listing each one.

Checked before writing this plan, with a spike that was reverted: the OpenAPI generator writes `"enum": [...]`, inline,
for a DTO field of type `EntityType` (no annotation in `core`, no new dependency), and also for a string field with a
custom serializer whose descriptor is an enum (search results, which add `RELATION`). A `Map<EntityType, Int>` becomes
an object with integer `additionalProperties`, without the list of keys.

## 2. Components and contracts

### 2.1 Contract (`core/entity-graph`, new files; `api/entity-graph.api` updated)

| Piece | Interface |
|-------|-----------|
| `EntityTypeDefinition` | `describer: EntityDescriber`, `texts: MentionTexts`, `census: EntityCensus`, `knowledgeRole: KnowledgeRole`, `searchTraits: SearchTraits`, `packaging: PackageEntry` (T02), `type` derived from the describer |
| `MentionTexts` | `read(id, field): String?`, `rewrite(id, field, markdown)`; a field the type does not have reads as null |
| `EntityCensus` | `count(): Int`, `refs(): List<EntityRef>` |
| `KnowledgeRole` | `SOURCE` (can have a common knowledge block), `HOLDER` (keeps copies: the PC), `NONE` |
| `SearchTraits` | `weakFields: Set<String>` (information: `text`), `namedBySummary: Boolean` (information: an untitled item takes its name and marks from its summary) |
| `PackageEntry` | `position` (order of the index), `folder`, `tipo`, `label`, `noun`, `titleKey: String?` (information: `titulo`, else the first words of the text), `samples: List<PackageSample>`, one of them marked as the example of `FORMATO.md` |
| `PackageSample` | `name`, fixed id, and a function that builds its `PortablePart` from a context resolving other samples **by name** (reference, mention, link), so no feature names another type |
| `EntityTypeRegistry` | built from a list; `all` (registration order), `get(type)`. Its constructor throws when a type of `EntityType` has no definition or more than one, naming the type |

Each consumer receives only the piece it uses (a set, a function or a small interface), not the whole registry.

### 2.2 Definitions (one per owning feature)

`application/<Entity>Type.kt` in `npcs`, `locations`, `player-characters`, `organizations`, `information`,
`character-classes` and `concepts`. It takes the repository, the ports its describer already needs, and a function to
rewrite a text (the feature's `RewriteText` use case, passed lazily because the wiring is circular).

### 2.3 Wiring (`apps/api`, new package `api/types`)

- `EntityTypes.kt`: **the** list with one line per type, in today's import order (class, location, organization, NPC,
  PC, information, concept). Each line is a module object with two functions: `wire(context)` gives the definition and
  the use cases over an open campaign; `detached(plainText)` gives the definition over the existing `unavailable()`
  repositories. `detachedContributors` therefore loses its own per-type list.
- `<Type>Wiring.kt`, one per type: the use cases of today's `Composition`/`KnowledgeWiring` block, and the adapters of
  the ports that type declares (block text, knowledge calls, links of its deletion, reindex on rename).
  `BlockSearchText` and `SourceKnowledge` stop implementing one interface per type: each wiring file adapts them.
- `CampaignContext`: what a wiring file may use of the campaign (connection, transactions, clock, indexing, mentions,
  deletion, relation index, and `links`/`knowledge` read lazily).
- `Composition.kt` keeps the non-entity features (links, knowledge, free relations, images, search, portability) and
  one `override val` per service that `CampaignServices` exposes to the routes. That line belongs to the type's REST
  routes (NFR-003), not to its wiring.
- Start-up check: each wiring declares its `type` and `Composition` checks those types when it is created, before it
  opens any file, so a missing type stops the application (FR-002). The `detached` registry is built on first use:
  building it at start cost about 80 ms on a cold JVM (T01). A test proves that declared and defined types match.
- Orders that must not change: package contributors follow the registration order; reindexing after an import follows
  `EntityType.entries` (today's order; the row order of the index can break ties in results); the package index
  follows `position`.
- Reading the contents of a campaign must not trigger the relation index check, as today.

### 2.4 Consumers

| Module | Change |
|--------|--------|
| `knowledge` | `BLOCK_SOURCE_TYPES` goes; `KnowledgePorting` and the use cases receive the role of each type; `keys`/`sections` are an exhaustive `when` over `KnowledgeRole`, without `else` |
| `portability` | `PackageFolder`, `folderNoun`, `FormatSample.exampleOf` and the `INFORMATION` branch of `PackageRenderer` go. `FormatDeclarations` carries the package entries next to the contributors; `PortingContext` provides them |
| `search` | `isWeakField` and the summary lookup read the traits through a port; `IndexHit.weak` loses its per-type default. `SqliteSearchIndexStore` receives the rule in its constructor |
| `adapters/rest` | Every DTO field that holds an entity type is an `EntityType`; `SearchResultDto.type` has a serializer built from `EntityType.entries` plus `RELATION`; `CampaignContentsDto` becomes `Map<EntityType, Int>`, always with every type |

### 2.5 Web

- `web/src/entityTypes/`: `types.ts` (`EntityType`, taken from the generated schema, and `EntityTypeEntry`),
  `index.ts` (`entityTypes: Record<EntityType, EntityTypeEntry>`, one line per type) and `EntitySheetLink.tsx`.
- `web/src/features/<feature>/entityType.tsx`, one per type: `resource` (API path segment), `sheet` (typed route and
  its parameters, with or without id), `labels` (i18n keys), `color`, `personal` (NPC, PC), `createDialog?`,
  `list` (query options and how the rows become `{ id, name, label, inactive? }`), `filterOrder` and `selectorOrder`.
- i18n: `entityTypes.<TYPE>.*` holds the name, the "Crear…" and "No hay…" texts and the counts of the campaign
  deletion dialog. The Spanish texts do not change. Texts of groups and of relations stay where they are.
- Selector groups are computed: `entity` = every type but `INFORMATION`, through a flag of the entry; `any` = every
  type; `member` = the `personal` ones.
- Lists use `useQueries` over the registry with the same query keys as today, so the cache and the invalidations do
  not change, and a selector still loads only the lists of its kind.
- Import cycle: an entry imports its creation dialog, which imports the selectors, which import the registry. It is
  safe under two rules: only `index.ts` imports the entry files, and nobody reads `entityTypes` while a module loads
  (only inside functions and components). `CreateEntityContext` stays, so a selector without a provider still offers
  no creation.

## 3. Data model

No change: no schema, no migration, no export format.

## 4. Test strategy

| Level | Location | What it proves |
|-------|----------|----------------|
| Unit (core) | `core/entity-graph/src/test` | Registry: missing type, duplicated type, message with the name, order |
| Unit (features) | `features/<owner>/src/test` | Each definition: texts read and rewritten, unknown field, count and refs, role and traits |
| Unit (consumers) | `features/{knowledge,portability,search}/src/test` | Existing tests against an explicit registry; `portability` keeps today's sample as its test data |
| Integration | `adapters/persistence-sqlite/src/test` | Existing search tests with the rule passed in |
| `apps/api` | `apps/api/src/test` | One definition per type; a registry without a type refuses to start; check under 10 ms (30 ms on CI); format and OpenAPI drift checks |
| Architecture | `tests/architecture` | New rule with its violating fixture |
| Acceptance, e2e | existing | NFR-001. Only the 14 steps naming a field of `contents` change (§9.2) |
| Web unit | `web/src` | Registry (routes, orders, groups); existing suites |
| Manual (orchestrator) | — | NFR-002: export compared byte by byte; NFR-003: probe type |

## 5. Risks and mitigations

| Risk | Mitigation |
|------|------------|
| A list, search or import order changes silently | Orders fixed in §2.3 and §2.5; drift check, byte comparison and existing suites |
| The circular wiring fails at start | Lazy access as today; `CompositionTest` and acceptance in T01 itself |
| Moving the format sample changes `FORMATO.md` | `formatCheck` without regenerating; `formatUpdate` is forbidden in T02 |
| The web import cycle breaks a page or a test | The two rules of §2.5; `web` and the whole `e2e` in T04 |
| A test is adapted until it passes | Each report lists every changed test; the reviewer checks that list against NFR-001 |

## 6. Out of scope (technical)

- Grouping `CampaignServices` or the REST routes by type; changing `LinkKind` or the matrices of `links`.
- Acceptance `Kind` and `Labels`, and other test code that lists types (spec §3).
- Splitting the non-entity parts of `Composition.kt`.

## 7. Task breakdown guidance

T01 → (T02 ∥ T03) → T04 → T05 → T06. T04 only needs T03, so it may overlap T02. T02 and T03 share no file. T05 is
small and the orchestrator does it. The full suite runs after T02+T03, after T04 and before `build-done`.

Byte comparison (NFR-002, orchestrator): before merging T02, on `main`, create in a temporary data folder a campaign
with an entity of every type, every link kind, a block, copies (one of a deleted source), mentions and a portrait;
keep the folder and its export. After T02, export the same folder with the branch and compare with `cmp`.

## 8. Traceability (second reading, before launching any task)

No `@Tnn` scenarios: the spec has no new `.feature` (spec §6). "Verification" replaces the scenario column.

| FR (sentence) | Main level | Verification | Task | Allowed files cover it |
|---------------|-----------|--------------|------|------------------------|
| FR-001 one definition per feature: describer, texts, count, refs, role, search rules | Unit (features) | Test of each definition | T01 | `core/entity-graph/`, the seven features |
| FR-001 folder, name, sample and file naming in the package | Unit (consumers) | `FormatDocumentsTest`, `formatCheck` | T02 | same, plus `features/portability/` |
| FR-002 one registry, one line per type | `apps/api` | `CompositionTest`: one definition per type | T01 | `apps/api/` |
| FR-002 refuses to start, names the type | Unit (core) + `apps/api` | Registry tests (missing, duplicated) | T01 | `core/entity-graph/`, `apps/api/` |
| FR-003 one wiring file per type; `Composition.kt` without per-type blocks | Architecture | Rule of FR-005 over `Composition.kt`; review | T01, T05 | `apps/api/`, `tests/architecture/` |
| FR-004 nobody else names a type; closed exempt list | Architecture | Rule and its list | T02, T03, T05 | per task |
| FR-005 rule with a failing fixture | Architecture | `each rule fails on its violating fixture` | T05 | `tests/architecture/` |
| FR-006 type sent as its name without a mapping | `apps/api` | Existing route tests of search and links | T03 | `adapters/rest/` |
| FR-006 contents as a count per type | Acceptance | The 14 existing steps, with the new names | T03 | three `.feature` files |
| FR-006 OpenAPI enumeration | `apps/api` | `openApiCheck` | T03 | `openapi/`, web schema |
| FR-007 sources from the registry; no silent `else` | Unit (`knowledge`) | `KnowledgePortingTest`, one case per role | T02 | `features/knowledge/` |
| FR-008 everything per type from the registry | Unit (`portability`) | Existing suite, `formatCheck` | T02 | `features/portability/` |
| FR-009 web registry, one entry per type | Web unit | `tsc`; registry test | T04 | `web/src/` |
| FR-010 generic views without per-type branches | Web unit | Existing suites; review of the grep in T04 | T04 | `web/src/` |
| FR-010 missing entry is a compile error | Web unit | `tsc` (`Record`); seen in the probe | T04, T06 | `web/src/` |
| FR-011 only the API name; groups stay | Web unit | Existing suites; review of the grep | T04 | `web/src/` |
| FR-012 `CLAUDE.md`, `modules.md` | Review | Checklist | T05 | both files |

## 9. Points for the owner (both approved, 2026-12-11)

1. **Exempt list (FR-004):** two rules the inventory did not separate, now in FR-004, and one place to name:
   - the ends of each typed link in `links`: `LinkUseCases`, `AboutUseCases` and `MembershipUseCases` build the
     reference of "the NPC", "the location"… of a link and put NPCs before PCs among the members. ADR-0019 point 5
     already exempts rules of a link kind; the list of the spec names only admission;
   - the type stored for the copy of a deleted source in `KnowledgePorting` (`ORGANIZATION`, decided in spec 013);
   - the routes of `CharacterRoutes`, which exist once for PCs and once for NPCs (covered by "character class, roles";
     named here so that the list is explicit).
2. **`.feature` files:** FR-006 renames the fields of `contents`, and 14 existing steps in three files name them
   (`contents.npcs` → `contents.NPC`). Only the name changes; values and scenarios stay (NFR-001).

## 10. Agent-introduced assumptions

- Names and split of the interfaces in §2.1, the `api/types` package and the two functions of a type's module.
- `KnowledgeRole` with three values instead of a yes/no, so that every type declares its case (FR-007).
- `filterOrder` and `selectorOrder`: today's lists have different orders, and the spec forbids changing them.
- The `override val` of each service in `Composition.kt` counts as part of the type's REST routes (NFR-003).
- The 30 ms limit on CI applies the 3× rule of `CLAUDE.md` to NFR-005.
