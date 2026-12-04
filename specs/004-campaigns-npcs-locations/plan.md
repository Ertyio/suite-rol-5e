---
spec: "004"
status: approved         # draft | approved | superseded
---

# Plan — Spec 004 Campaigns, NPCs and locations

> The HOW. The spec is the WHAT. If writing this plan reveals a gap in the spec,
> fix the spec first.

## 1. Approach

First real vertical slice. Backend first, bottom-up, then the web:

1. **Modules and `core`**: register every new Gradle module once; `core/entity-graph` (types and ports of
   NFR-002) and `core/campaign` (campaign model, use cases and the text rules shared by campaigns, NPCs and
   locations).
2. **Persistence infrastructure**: `index.db` (campaign list), the campaign database lifecycle (one open at a
   time, F6 refusal, migration path test), `TransactionRunner`, and **one** new migration `2.sqm` with every
   table of this spec (§3).
3. **Campaign REST** and the **composition root** pattern every feature then follows (§2.4).
4. **Search** before the entity features, so `npcs` and `locations` index their documents from the start.
5. **Locations** and **NPCs** in parallel; then **links** (frequents, create NPC from a location).
6. **Web**: shell and campaigns; NPCs; locations and frequents; search overlay and the journey.

Executable scenarios are written up front by the test-writer (T03) and tagged `@pending`; each implementation
task removes `@pending` from the scenarios tagged with its id when they pass (§4).

No new dependency is expected: the backend uses Kotlin stdlib (`kotlin.uuid.Uuid.generateV7()`,
`kotlin.time.Clock`), Ktor, SQLDelight and sqlite-jdbc already in the catalog; the web uses Mantine `Tree`,
`TagsInput`, `Combobox`, `Modal` and `@mantine/hooks` `useHotkeys`, and the native HTML5 drag and drop API.
A task that still needs a dependency stops and reports it (ADR-0008).

## 2. Components and contracts

### 2.1 Gradle modules and dependencies

Package = module path without hyphens under `io.github.ertyio.suiterol` (spec 001 plan §8).

| Module | Plugin | Depends on | Layers (packages) |
|--------|--------|------------|-------------------|
| `core/entity-graph` | `suite.kotlin-core` | — | `core.entitygraph` |
| `core/campaign` | `suite.kotlin-core` | `core/entity-graph` | `core.campaign.domain`, `core.campaign.application` |
| `features/locations` | `suite.kotlin-domain` | `core/*` | `features.locations.domain`, `….application` |
| `features/npcs` | `suite.kotlin-domain` | `core/*` | same pattern |
| `features/links` | `suite.kotlin-domain` | `core/*` | same pattern |
| `features/search` | `suite.kotlin-domain` | `core/*` | same pattern |
| `adapters/persistence-sqlite` | (existing) | `core/*`, `features/*` | implements the repository ports |
| `adapters/rest` | (existing) | `core/*`, `features/*` | routes, DTOs, problem mapping |
| `apps/api` | (existing) | everything | composition root |

T01 adds every module to `settings.gradle.kts` and every project dependency of this table to the existing
build files, so later tasks never edit build files.

### 2.2 `core/entity-graph` (types and ports only, NFR-002)

| Declaration | Contract |
|-------------|----------|
| `EntityType` | enum `NPC`, `LOCATION` |
| `EntityRef(type, id: Uuid)` | reference to an entity |
| `LinkKind` | enum `FREQUENTS` with `sourceType = NPC`, `targetType = LOCATION` |
| `Visibility` | sealed: `GameMasterOnly` (default), `Party`, `Characters(refs: Set<EntityRef>)` |
| `EntitySummary(ref, name, disambiguator?)` | what lists and search show (portrait comes with US-016) |
| `SearchField(key: String, text: String, secret: Boolean)`, `SearchDocument(ref, fields)` | field keys: `name`, `disambiguator`, `description`, `motivations`, `tags` |
| `EntityDescriber` | `type`; `summary(id): EntitySummary?`; `searchDocument(id): SearchDocument?`. Export/import members arrive with spec 6. |
| `TransactionRunner` | `fun <T> inTransaction(block: () -> T): T` (nested calls join the outer transaction) |

### 2.3 `core/campaign`

| Declaration | Contract |
|-------------|----------|
| `NameKey` | value class built from a text: trim, collapse inner spaces, lowercase, fold diacritics (pure Kotlin table covering Latin-1 Supplement and Latin Extended-A). Implements the spec's "same name". |
| `TextRules` | the limits of spec §4 and `FieldError(field, code)` with codes `required`, `too-long`; `InvalidFields(errors)` exception. Used by campaigns, NPCs and locations (admission rule: ≥ 2 consumers). |
| `Campaign(id, name, description?, createdAt, lastUsedAt)` | domain model; `CampaignId` value class over `Uuid` |
| Ports | `CampaignCatalog` (index rows: add, list, find, findByNameKey, update, remove), `CampaignStorage` (create, open → `Opened` / `NewerVersion`, delete folder), `CampaignContents` (counts per `EntityType`), `Clock` |
| Use cases | `CreateCampaign`, `ListCampaigns` (order by `lastUsedAt` desc), `GetCampaign` (with counts), `OpenCampaign` (records last use), `UpdateCampaign` (name/description), `DeleteCampaign` (exact `confirmName`) |
| Errors | `CampaignNotFound`, `CampaignNameTaken`, `CampaignNewerVersion`, `DeletionNotConfirmed` |

Both `core` modules get `MODULE.md` and an `.api` dump (ADR-0002).

### 2.4 Features (domain + application)

| Feature | Owns | Ports it declares (implemented in `apps/api` or the persistence adapter) |
|---------|------|--------------------------------------------------------------------------|
| `search` | FTS entries, query | `SearchIndexStore` (persistence). Public use cases: `IndexDocument`, `RemoveDocument`, `SearchEntities(query, limit = 50)` |
| `locations` | location, parent, type tags | `LocationRepository` (persistence), `LocationSearchIndexer` (→ `search`). Use cases: create, get (path, children), tree, update (incl. move, cycle check), type suggestions, `descendantsOf(id)`; `LocationDescriber` |
| `npcs` | NPC, roles | `NpcRepository`, `NpcSearchIndexer` (→ `search`), `NpcLocationLinker` (→ `links`, T09). Use cases: create, get, list, update, role suggestions, `CreateNpcAtLocation` (T09, inside `TransactionRunner`); `NpcDescriber` |
| `links` | all links | `LinkRepository`, `EntityDirectory` (→ describers: summaries), `LocationTree` (→ `locations`: path, descendants). Use cases: `AddFrequents` (idempotent), `RemoveFrequents`, `FrequentedLocations(npc)`, `NpcsOfLocation(location, includeContained)` |

Duplicate-name rule (FR-013) lives in each entity feature's create/update use case, using `NameKey` and its
repository's `findByNameKey`. Every write use case calls its search indexer inside the same transaction (FR-026).

**NPCs found by their locations (FR-031, amendment, task T14):** `NpcDescriber.searchDocument` adds a field
`locations` (names and disambiguators of the frequented locations and all their containing locations) read
through a new `npcs` port `FrequentedLocationNames` (→ `links` + `locations`, wired in `apps/api`). A
composition-root `SearchReindexer(ref)` (describer `searchDocument` → `IndexDocument`) is called inside the
write transaction by `links` after adding/removing a frequents link (port `FrequentsChanged` in `links`) and by
`locations` after a rename or move (port `LocationRenamedOrMoved` in `locations`, which reindexes the NPCs of the
location including contained ones). `locations` is not in the name group.

### 2.5 Composition root and REST

- **Campaign database scope**: the persistence adapter exposes `CampaignDatabases.withCampaign(id) { db -> … }`,
  which opens the campaign database if it is not the open one (closing the previous one) and **serializes**
  every campaign-scoped request with one lock (single user; spec §8 "one open at a time").
- `adapters/rest` declares `CampaignGateway.inCampaign(campaignId) { services: CampaignServices -> … }` and the
  interface `CampaignServices` (accessors for each feature's use cases). `apps/api` implements both: per request
  it builds repositories bound to the open database and the use cases on top (cheap objects, no DI library).
- Each feature has its own routes file (`CampaignRoutes.kt`, `NpcRoutes.kt`, …) with `@Serializable` DTOs and
  KDoc for the OpenAPI generator; errors map to Problem Details through one helper `respondProblem(slug, status,
  extra)` added by T05. Unknown API routes keep spec 001's `about:blank` 404.
- `openapi/openapi.json` and `web/src/api/schema.d.ts` are regenerated by every task that changes routes
  (`./gradlew openApiUpdate`, then `npm run api:generate`).

### 2.6 HTTP contracts (JSON, camelCase)

| Resource | Shape |
|----------|-------|
| `Campaign` | `{id, name, description?, createdAt, lastUsedAt}` (ISO-8601 instants); `GET /campaigns/{id}` adds `contents: {npcs, locations}` |
| Campaign create / update | `POST {name, description?}` → 201; `PATCH {name?, description?}` (absent = unchanged, `null` = clear) → 200; `POST …/open` → 200 `Campaign`; `DELETE ?confirmName=` → 204 |
| `EntityRef` (in lists) | `{id, name, disambiguator?}` |
| `Npc` | `{id, name, disambiguator?, description?, motivations?, roles: [string]}`; list → `[EntityRef]` sorted |
| NPC create / update | `POST {name, disambiguator?, description?, motivations?, roles?}` → 201; `PATCH` same fields, merge semantics |
| `Location` | `{id, name, disambiguator?, description?, types: [string], parentId?, path: [EntityRef], children: [EntityRef]}` (`path` from the root, includes itself) |
| Location tree | `GET /locations` → `[{id, name, disambiguator?, children: [...]}]` |
| Location create / update | `POST {name, disambiguator?, description?, types?, parentId?}` → 201; `PATCH` same fields (`parentId: null` = move to root) |
| Suggestions | `GET npc-roles?prefix=` / `location-types?prefix=` → `[string]`, at most 20, sorted |
| Frequents | `PUT` / `DELETE …/npcs/{npcId}/frequented-locations/{locationId}` → 204; `GET …/npcs/{npcId}/frequented-locations` → `[{location: EntityRef, path: [EntityRef]}]` |
| NPCs of a location | `GET …/locations/{id}/npcs?includeContained=false` → `[{npc: EntityRef, location: EntityRef, relativePath: [EntityRef]}]`; `POST …/locations/{id}/npcs` (NPC create body) → 201 `Npc` |
| Search | `GET search?q=` → `{results: [{type: "NPC"\|"LOCATION", id, name, disambiguator?, matchedField?, fragment?: [{text, highlighted}], approximate: boolean}]}`; empty `q` → no results (FR-029 amendment: `approximate`) |
| Problems | `type: urn:suite-rol-5e:problem:<slug>`; `validation-failed` 400 + `errors: [{field, code}]`; `duplicate-name` 409 + `matches: [EntityRef]`; `campaign-name-taken`, `campaign-newer-version`, `location-cycle` 409; `deletion-not-confirmed` 400; `not-found` 404 |

### 2.7 Web

| Area | Contract |
|------|----------|
| Routes | `/` campaign list (keeps spec 001's system name and version in its footer, test ids `system-name`, `system-version`); `/campaigns/$campaignId` shell → redirects to `npcs`; `/campaigns/$campaignId/npcs/$npcId?`; `/campaigns/$campaignId/locations/$locationId?`. An unknown campaign renders `NotFoundPage` (spec 001 e2e opens `/campaigns/x`). |
| Shell | `web/src/app/CampaignShell.tsx`: top bar (campaign name, search box, empty `data-testid="ai-menu-slot"` area on the right), side bar (PNJs, Ubicaciones), content = list + sheet |
| Features | `web/src/features/{campaigns,npcs,locations,search}`; each with its components, hooks over `$api` and tests (Vitest + Testing Library) |
| Problems | one mapper from problem slug and field codes to i18n keys (`web/src/api/problems.ts`) |
| i18n | every text in `web/src/i18n/es.json`, one key group per feature |

## 3. Data model

`adapters/persistence-sqlite`. `1.sqm` is unchanged (NFR-004).

**Campaign database** — `src/main/sqldelight/migrations/2.sqm`:

| Table | Columns (all `TEXT` unless noted) | Notes |
|-------|-----------------------------------|-------|
| `npc` | `id` PK, `name`, `name_key`, `disambiguator?`, `disambiguator_key?`, `description?`, `motivations?`, `created_at` INTEGER, `updated_at` INTEGER | index `name_key` |
| `npc_role` | `npc_id` → `npc`, `role`, `role_key` | PK (`npc_id`, `role_key`); index `role_key` |
| `location` | `id` PK, `name`, `name_key`, `disambiguator?`, `disambiguator_key?`, `description?`, `parent_id?` → `location`, `created_at`, `updated_at` | index `name_key`, `parent_id` |
| `location_type` | `location_id` → `location`, `type`, `type_key` | PK (`location_id`, `type_key`) |
| `link` | `id` PK, `kind`, `source_type`, `source_id`, `target_type`, `target_id`, `visibility` (default `GAME_MASTER_ONLY`), `visibility_characters?` (JSON, unused until spec 3), `created_at` | unique (`source_id`, `target_id`) where `kind = 'FREQUENTS'`; index `target_id`. No foreign keys across features (ADR-0009). |
| `search_entry` | FTS5 virtual table (`entity_type` UNINDEXED, `entity_id` UNINDEXED, `field` UNINDEXED, `text`), `tokenize = 'unicode61 remove_diacritics 2'` | one row per entity field; name-group fields are `name` and `disambiguator` |

**Index database** — new SQLDelight database `IndexDatabase` (`src/main/sqldelight-index/`, its own
`migrations/1.sqm`): `campaign(id PK, name, name_key UNIQUE, description?, created_at INTEGER, last_used_at INTEGER)`.
`last_used_at = created_at` on creation (spec §8).

**Search query**: stop words (FR-030, spec §8) are dropped unless every searched word is one; each remaining
word becomes a quoted prefix term (`"eli"*`, quotes escaped). An entity matches when every word matches some
row of that entity (words may match in different fields; amendment of 2026-12-04); entities whose words all
match in their `name`/`disambiguator` rows come first, then the rest, each group by `bm25`; for non-name
matches the best row's field and `highlight()` output (converted to `{text, highlighted}` parts, fragment ≤ 120
characters) are returned.

**Fuzzy search (FR-029, amendment)**: `2.sqm` also creates `search_vocab` (`fts5vocab(search_entry, 'row')`).
For each searched word of ≥ 4 characters, `features/search` reads the candidate terms from `search_vocab`
(through `SearchIndexStore`), keeps those whose beginning is within the allowed optimal-string-alignment
distance of the folded word (pure Kotlin), and runs a second FTS query with those terms. Entities found only
that way are returned after the exact/prefix ones, with `approximate = true`.

**F6**: `SqliteDatabases.open` reads `PRAGMA user_version` first and throws `NewerSchemaVersion` without
creating, migrating or writing when it is greater than the schema version.

## 4. Test strategy

| Level | What it proves | Where |
|-------|----------------|-------|
| Unit (domain/application) | rules: `NameKey`, limits, duplicate names, cycles, tags, ordering; use cases with in-memory fakes of the ports | each `core`/`features` module; mutation testing (report mode) runs on them |
| Persistence integration | repositories, `TransactionRunner` rollback (FR-022), migration path with a two-version fake schema and F6 refusal without file change (NFR-004, FR-006), FTS queries | `adapters/persistence-sqlite` tests, temporary folders |
| REST | status codes and problem bodies per route | `adapters/rest` tests where routing logic exists; mostly covered by acceptance |
| Acceptance `@api` | every scenario of spec §6 against the real server | Cucumber-JVM, `tests/acceptance` |
| E2E `@ui` | the `@ui` scenarios of spec §6, keyboard-driven where NFR-006 applies | Playwright, `web/e2e/*.spec.ts`, each test cites its scenario |
| Architecture | NFR-001 on the new modules (existing rules scan `core`, `features`, `adapters`, `apps`) | `tests/architecture` |
| Contract | OpenAPI drift and web type check | existing checks |

**Pending scenarios.** T03 writes every scenario with tags `@spec-004 @FR-nnn @Tnn @pending` (and `@api` or
`@ui`). `cucumber.filter.tags` becomes `not @ui and not @pending`. An implementation task removes `@pending`
only from the scenarios tagged with its own id, and only after they pass; it may fix a step definition if the
step contradicts this plan's contracts, and says so in its report. It never changes a scenario's meaning.
At `build-done` no `@pending` tag remains (orchestrator check: `grep -r @pending tests/acceptance/features`).

**E2E isolation.** Playwright runs tests in parallel against one server: every test creates its own campaign
with a unique name (campaign names are unique, FR-003).

## 5. Risks and mitigations

| Risk | Mitigation |
|------|------------|
| FTS5 virtual table not accepted by the SQLDelight dialect in a migration | Fallback: the table is created by `CampaignDatabases` with raw SQL right after migrating, and the FTS queries run through the driver; the T04 report says which path was used |
| Two SQLDelight databases in one module | Separate `srcDirs` and package names; if the plugin refuses, `index.db` uses raw SQL through the driver (reported) |
| The `.api` dump / `MODULE.md` of `core` drift as features need more | Any `core` change after T02 stops the task and is reported; the orchestrator decides with the owner |
| Diacritic folding in pure Kotlin misses characters | Tests compare `NameKey` with the FTS tokenizer on a table of Spanish, Catalan, French, Portuguese and German names; uncovered scripts compare case-insensitively only (documented) |
| Merge conflicts in `apps/api` wiring, `openapi.json`, `schema.d.ts` when T07 and T08 run in parallel | The orchestrator resolves them and regenerates the contract after each merge |
| Changing the home page breaks spec 001's e2e | System name and version stay on the home page (footer); `/campaigns/x` renders `NotFoundPage` |
| Native drag and drop is not keyboard accessible | The "Inside" field is the keyboard path (NFR-006); drag and drop is an extra |
| One global lock serializes requests | Acceptable for one local user; revisit with M2 (players on the network) |

## 6. Out of scope (technical)

- No search index rebuild, no export/import members on `EntityDescriber`, no visibility logic beyond storing
  the default, no deletion of NPCs or locations, no new runtime or development dependency.
- No change to CI, `scripts/`, hooks or the convention plugins.

## 7. Task breakdown guidance

- Order: T01 → T02 → T04 → T05 → T06 → {T07 ∥ T08} → T09. T03 runs in parallel from the start (it only
  touches `tests/acceptance`). Web: T10 after T05; T11 after T08 and T10; T12 after T09 and T11; T13 after
  T06 and T12. T14 (amendment) after T09, before T13. At most two Gradle-heavy agents at the same time.
- **Shared files**: `settings.gradle.kts` and build files only in T01; `2.sqm` and the index schema only in
  T04; the `CampaignServices` interface is created by T05 and extended by T06-T09 (one accessor each);
  `es.json` and the router are edited by the web tasks in sequence.
- `core/**` is allowed only in T01 and T02 (ADR-0002: the owner approves these tasks by approving this plan).
- After merging each task, the orchestrator runs `scripts/test.sh`, the task's level and, from T05 on,
  `scripts/test.sh acceptance`; web tasks also `scripts/test.sh e2e`.
- Checkpoints: `plan-approved` before T01; `build-done` after T13 and the `@pending` check; `review-passed`
  after the reviewer's verdict; `merged` after the owner merges the pull request.
- 13 tasks (size L estimated 9-12 in the roadmap): input for the recalibration after this spec.

## 8. Agent-introduced assumptions

- Module and package layout of §2.1; `CampaignGateway`/`CampaignServices` pattern without a DI library.
- `NameKey`, `TextRules` and `InvalidFields` in `core/campaign` rather than duplicated in three modules.
- `GET …/npcs/{npcId}/frequented-locations` (not in the spec's table) so `npcs` does not depend on `links`.
- A match in the disambiguator counts as a name match (ordering and no fragment), because the disambiguator
  is always shown next to the name.
- Suggestions return at most 20 values; search fragments are at most 120 characters.
- One lock serializes campaign-scoped requests.
- `@pending` tag mechanism for scenarios written before their implementation.
- No new dependency: native HTML5 drag and drop and Mantine components instead of a drag-and-drop or
  spotlight library.
