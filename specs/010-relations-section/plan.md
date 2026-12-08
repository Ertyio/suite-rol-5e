---
spec: "010"
status: approved            # draft | approved | superseded
---

# Plan — Spec 010 Relations section

> The HOW. The spec is the WHAT. If writing this plan reveals a gap in the spec,
> fix the spec first.

## 1. Approach

The layers are those of spec 009, with few, large tasks. The orchestrator does the small fixes, regenerates the
contract after merges and makes the documentation changes.

**Key ideas:**

- **The section reads rows, not free relations.**
  - `features/links` gains one read use case, `ListRelationRows`. It reads the free relations, the typed links of six
    kinds from `link`, and the location hierarchy ("dentro de") through the existing port `LocationTree`, which
    gains two methods.
  - It merges them into rows (FR-003), filters them (FR-004, FR-005) and orders them (spec 009 FR-010).
  - `GET /relations` returns these rows instead of bare free relations.
  - Typed links are still written only through their existing use cases and routes; the web calls those routes.
- **Only one typed kind fits each pair of types in one direction** (NPC → organization admits only "miembro de",
  NPC → PC only "actitud hacia", and so on). So a pair has at most one typed link per direction, a typed-only row
  holds exactly one typed link, and the dialog of FR-007 offers at most one button. The contracts still use lists,
  so nothing breaks if a kind is added later.
- **Relations get a search index of their own.**
  - Migration `8.sqm` adds a table `relation_document` and an FTS5 table `relation_search`, beside `search_entry`.
    `search_entry` is keyed by `EntityRef`, which a relation does not have, and `core/**` does not change (NFR-001).
  - One document per free relation or typed link holds four texts: the reading from the source, the reading from the
    target, and the two ends' names (with disambiguator).
  - `features/links` builds the documents (`RelationSearchDocuments`). `features/search` stores and queries them
    through a new port, `RelationIndexStore`. `apps/api` connects them, as no feature imports another.
- **One way to keep the index current (FR-012).** Every change rebuilds the documents of a pair or of an entity from
  the current state, inside the write transaction:
  - a new port `RelationsChanged(a, b)` in `features/links` is called by every write of a free relation and of a
    typed link. It rebuilds the documents between `a` and `b`, in either direction (an inversion is covered);
  - a rename or a new disambiguator (the existing `EntityRenamed` ports, already wired to `renamed(type, id)` in
    `apps/api`) rebuilds every document of that entity;
  - a location that moves (the existing `LocationRenamedOrMoved`) rebuilds every document of that location. This
    covers "dentro de", whose only storage is `parentId`;
  - deleting an entity removes every document of that entity.
- **Existing campaigns.** `8.sqm` only creates the tables. The first time `apps/api` uses a campaign database that was
  migrated from a version below 8, it builds every relation document once (NFR-002).
- **Search merges two lists.** `SearchEntities` gains relation hits: the entity hits whose words all match the name
  group come first, then the relation hits, then the other entity hits (approximate and weak ones last, as today).
  The 50-result limit counts all of them. `namesOnly` never returns relations (the entity selector).
- **The `relations` field of spec 009 FR-018 goes away (FR-011).** The decorator on `indexEntity`, `RELATIONS_FIELD`,
  `FreeRelationLabels` and the reindexing of the ends of a free relation (`RelationEndsChanged`) are removed. Every
  entity document is rewritten without the field by the next write of that entity. Until then a stale field can still
  match. No spec asks for a full reindex, so the plan adds none (§6).
- **Readings live in the backend and in the web.** `features/links` holds the readings table of spec §4, because
  search indexes them. The web shows the same texts from `es.json`. A Vitest test and an `@api` scenario fix both.

**Tasks:**

1. **T01 Backend foundation:**
   - `features/links`: the typed kinds and readings, the rows, `ListRelationRows`, `RelationSearchDocuments`, and
     `RelationsChanged` in every write;
   - the `LocationTree` additions, and a read use case in `features/locations` if one is missing;
   - `features/search`: `RelationIndexStore` and the relation hits of `SearchEntities`;
   - persistence: migration `8.sqm`, `SqliteRelationIndexStore`, the typed-link query and the migration test;
   - unit and integration tests; wiring only as far as the build needs it.
2. **T02 Scenarios** (test-writer), in parallel with T01 from the start, tagged `@pending`. It also rewrites the
   spec 009 FR-018 scenarios that FR-011 changes.
3. **T03 Backend wiring:**
   - `apps/api`: the relation index wiring and its triggers, the rebuild after migrating, and the removal of the
     `relations` field;
   - REST: the rows of `GET /relations` and relation results in `GET /search`;
   - the performance test, the regenerated contract, and the web compile fixes the new contract forces;
   - the steps of spec 009 adapted to the new list shape.
4. **T04 Web:**
   - the typed chips, the rows, the filters "De ficha" and "Clase";
   - "Relación de ficha:" in the dialog, the FR-009 notice, and "Editar actitud" and "Quitar";
   - relation results in search;
   - the Playwright specs and the journey.

Then the owner's manual test of every FR (NFR-008), then the review.

**New dependencies:** none. A task that needs one stops and reports it (NFR-006).

## 2. Components and contracts

### 2.1 `features/links` (T01; wired in T03)

| Part | Contents |
|------|----------|
| Domain | `TypedRelationKind { MEMBER_OF, FREQUENTS, KNOWS, OPERATES_IN, INSIDE, ATTITUDE_TOWARDS, ROLE }`. Each kind has its readings from the source and from the target (spec §4 table, exact texts) and the pair of entity types it joins. `FREQUENTS` is the `FREQUENTS` link from an NPC, and `KNOWS` the same link from a PC. `ROLE` is `HAS_CLASS`. `INSIDE` is a location's `parentId`, not a link. `TypedRelation(key, kind, source: EntityRef, target: EntityRef, linkId: Uuid?, attitude: AttitudeValue?, note: String?, changedAt: Instant)`. `key` is the link id; for `INSIDE` it is `inside:<childId>` (`linkId` null, `changedAt` = the child location's `updatedAt`, spec §8). `RelationRow(source, target, relation: FreeRelation?, typed: List<TypedRelation>)`. `RelationRowFilter(entityId?, otherEntityId?, categoryKey?, typedKind?, validity?, kind: ALL\|FREE\|TYPED)`. `RelationSearchText(key, source: EntityRef, target: EntityRef, sourceReading, targetReading?, sourceName, targetName)`. The names include the disambiguator. A free relation's readings are its label and its inverse label. |
| `ListRelationRows(filter)` | One batch read of names (`EntitySummaries`), as in spec 009. It returns views with both ends' summaries. **Merge (FR-003):** each free relation is a row; each typed link joins, as a chip, every free row with the same source and target (stored direction) *(Superseded after the manual test: see §9, "After the owner's manual test".)*. A typed link with no such row gets its own row. **Filters:** `entityId` (either end) and `otherEntityId` (both ends, either direction) apply to free relations and typed links alike. `categoryKey` keeps free rows of that category, with their chips. `typedKind` keeps only typed links of that kind, each in its own row. `kind = FREE` keeps free rows without chips. `kind = TYPED` keeps only typed links, each in its own row (FR-004). Contradictory filters give an empty list, not an error. `validity` keeps free rows by validity, and typed-only rows only for `UNSPECIFIED` (FR-005). **Order:** spec 009 FR-010; a typed-only row is "Sin indicar" and is dated by its typed link's `changedAt` (FR-005). An unknown `entityId` or `otherEntityId` gives 404. |
| `RelationSearchDocuments` | `between(a, b)`: the texts of every free relation and typed link joining `a` and `b`, in either direction. `involving(entityId)`: those of every relation of the entity, including the location's parent and its direct children. `all()`: every text of the campaign, for the rebuild. |
| Ports | `RelationsChanged { changed(a: EntityRef, b: EntityRef) }`, called inside the transaction after every write that stored or removed something: `CreateFreeRelation`, `UpdateFreeRelation`, `DeleteFreeRelation`, `AddFrequents`, `RemoveFrequents`, `AddPcFrequents`, `RemovePcFrequents`, `SetClass`, `UnsetClass`, `SetAttitude` (insert and update), `RemoveAttitude`, `AddMember`, `RemoveMember`, `AddOperatesIn`, `RemoveOperatesIn`, and any other writer of these kinds the task finds (listed in the report). `LocationTree` gains `parentLinks(): List<ParentLink(child: EntitySummary, parent: EntitySummary, changedAt)>` and `children(locationId): List<EntitySummary>`. `LinkRepository` gains `ofKinds(kinds: Set<LinkKind>, entityId: Uuid?)`: the links of those kinds, of one entity (either end) or of all. |
| Removed | `FreeRelationLabels` and `RelationEndsChanged`, with the "reindex the other ends" step of `RemoveEntityLinks` (it was there only for the `relations` field). Their tests are rewritten for the new behaviour, not deleted silently: the report lists them. |

`MembershipChanged` and `FrequentsChanged` stay: the entity documents still hold organization and location names
(spec 008).

### 2.2 `features/locations` (T01)

If no use case returns every location with its `parentId` and `updatedAt`, add a read-only one (for example
`AllLocations`) over the existing `LocationRepository.all()`. Nothing else changes in this feature.

### 2.3 `features/search` (T01; wired in T03)

| Part | Contents |
|------|----------|
| Domain | `RelationDocument(key, sourceId, targetId, sourceReading, targetReading?, sourceName, targetName)`. It is a search type of its own, because `search` does not import `links`; `apps/api` maps `RelationSearchText` to it. `RelationHit(key, fromTarget: Boolean, parts)`: `fromTarget` is true when the reading words matched only `targetReading`; `parts` is the matched reading, highlighted. |
| `RelationIndexStore` port | `replaceBetween(a, b, documents)`, `replaceInvolving(entityId, documents)`, `removeInvolving(entityId)`, `replaceAll(documents)`, `find(words: List<List<TermAlternative>>, limit): List<RelationHit>`. A document matches when every word matches by prefix one of its four texts **and** at least one word matches `sourceReading` or `targetReading` (FR-010). Ranked by bm25, then by key. |
| Use cases | `IndexRelations` (`between`, `involving`, `remove`, `rebuild`) over the store. `SearchEntities` gains an optional `RelationIndexStore` and the parameter `relations: Boolean` (default true). It returns `SearchResult`, which becomes a sealed type: `EntityResult`, the current class renamed, and `RelationResult(key, fromTarget, fragment)`. The merge order is §1; there are no approximate relation hits; `namesOnly` implies `relations = false`. |
| Removed (T03) | `RELATIONS_FIELD` and the filter that uses it in `approximateOnly`. |

### 2.4 Persistence (T01)

- `SqliteRelationIndexStore` implements `RelationIndexStore` with raw SQL for `MATCH`, `bm25` and `highlight`, as
  `SqliteSearchIndexStore` does.
- `link.sq` gains the query behind `LinkRepository.ofKinds`.
- `CampaignConnection` gains `migratedFrom: Long?`, the version the database had before this opening migrated it
  (null when nothing was migrated). SQLDelight's `N.sqm` takes `user_version` N to N+1, so a campaign made with
  `1.sqm`-`7.sqm` has `user_version` 8 (T01). `apps/api` reads it once to decide the rebuild (§2.5).

### 2.5 Composition root (T03)

`apps/api` wires:

- `ListRelationRows`, `RelationSearchDocuments` and the new `LocationTree` methods, over `LocationUseCases`;
- `RelationsChanged` → `IndexRelations.between`;
- `renamed(type, id)` → also `IndexRelations.involving(id)` (FR-012: rename or disambiguator);
- `LocationRenamedOrMoved` → also `IndexRelations.involving(locationId)` (moves and the children of a deleted
  location);
- entity deletion → `IndexRelations.remove(id)`, in the same transaction as `RemoveEntityLinks`;
- the rebuild: when a campaign database has a non-null `migratedFrom` (any version before the relation tables;
  `user_version` 8 for a campaign of `7.sqm`, T01), its first use after opening runs `IndexRelations.rebuild` in one
  transaction, once;
- the removal of the decorator `withRelations`, `FreeRelationLabels` and `RelationEndsChanged`;
- `SearchEntities` with the relation store.

### 2.6 HTTP contracts (JSON, camelCase; all under `/api/campaigns/{campaignId}`)

| Resource | Shape |
|----------|-------|
| End | `RelationEndDto {id, type, name, disambiguator?}` (the existing end shape of `FreeRelationDto`) |
| Typed link | `TypedRelationDto {key, kind: MEMBER_OF\|FREQUENTS\|KNOWS\|OPERATES_IN\|INSIDE\|ATTITUDE_TOWARDS\|ROLE, linkId?, source: RelationEndDto, target: RelationEndDto, attitude?: TRUSTS\|NEUTRAL\|DISTRUSTS\|HOSTILE, note?, changedAt}` |
| Row | `RelationRowDto {source, target, relation?: FreeRelationDto, typed: [TypedRelationDto]}` |
| List | `GET /relations?entityId=&otherEntityId=&category=&typedKind=&validity=&kind=ALL\|FREE\|TYPED` → `[RelationRowDto]` in the order of §2.1. A bad `typedKind`, `validity` or `kind` gives 400; an unknown entity gives 404. The other routes of `/relations` are unchanged |
| Search | `GET /search?type=RELATION`: `RELATION` is a new value of `type`, repeatable with the others. With no `type`, entities and relations are searched; with types but not `RELATION`, entities only; with `match=names`, never relations. A relation result has `type: "RELATION"`, `id` = the relation key, `name` = the label as read from `relation.from`, `approximate: false`, `draft` = the free relation's draft mark, and `relation: {from: RelationEndDto, to: RelationEndDto, label, freeRelationId?, typed: [TypedRelationDto]}`. `from` and `to` follow the matched reading (FR-011). For a free relation, `typed` holds the typed links of its pair in its stored direction. For a typed link, `typed` holds the link itself and `label` is its reading. The `fragment` is the matched reading, highlighted |
| Typed-link writes | The existing routes of members, frequented and known locations, operating locations, attitudes (PUT and DELETE), classes, and the location `PATCH` with `parentId` (null removes "dentro de") |

Errors use the problem types of spec 004. Every task that changes routes regenerates `openapi/openapi.json` and
`web/src/api/schema.d.ts`.

### 2.7 Web (T04; compile fixes in T03)

| Area | Contract |
|------|----------|
| `web/src/features/relations/` | `RelationsPage`: new search params `typedKind` and `kind` (`all` default, `free`, `typed`), validated in the route. The category select shows the group "De ficha" (seven kinds, first) and then the free categories (FR-004). A filter "Clase": "Todas", "Libres", "De ficha". `RelationRow` renders a `RelationRowDto`. A typed chip is filled, with its kind's icon, before the free chips; an attitude's chip adds its value (FR-002). A typed-only row has no star, validity or draft mark, and its body shows the attitude's note. With the entity filter, the row and its chips read from that entity (spec §4 readings). The body gives, per typed link, "Editar actitud" (attitude only) and "Quitar" with its confirmation (FR-008). The empty text is "Aún no hay relaciones" (FR-006). *(Superseded after the manual test: see §9, "After the owner's manual test".)* |
| `RelationDialog` (create) | The line "Relación de ficha:" under "Etiqueta", with one button per typed kind that the ends admit in that direction and that does not exist yet (FR-007). "Dentro de" needs a source location without a parent, and a target that is not inside the source (from `GET /locations/{id}`). Pressing a button calls the existing route and closes the dialog. "Actitud hacia" first opens the attitude dialog (value required, note optional). Below it, the FR-009 notice, from `GET /relations?entityId=&otherEntityId=` (the request FR-020 already makes). *(Superseded after the manual test: see §9, "After the owner's manual test".)* |
| `AttitudeDialog` | Value and note, used by FR-007 and FR-008; it reuses the attitude texts of the NPC sheet. *(Superseded after the manual test: see §9, "After the owner's manual test".)* |
| `SearchOverlay` | The type filter gains "Relaciones" (`type=RELATION`). A relation result shows its header as read from `relation.from`, the badge "Relación", its typed chips and "Borrador". Opening it navigates to the section with `entity` = `from` and `other` = `to` (FR-011). The field label `search.fields.relations` is removed. |
| i18n | `relations.typed.*` (the seven chips and their readings from either end), `relations.kindFilter.*`, `relations.typedLine`, `relations.alreadyTyped.*`, `relations.editAttitude`, `relations.remove`, `search.types.relation`, `search.badges.relation`; `relations.empty` changes. |

**FR-009 notice texts** (one sentence per kind, read from "Desde"): "{Desde} ya es miembro de {Hacia}", "ya
frecuenta", "ya conoce", "ya opera en", "ya está dentro de", "ya tiene una actitud hacia", "ya tiene el rol", followed by
". Añade lo que esta relación tiene de propio." With several, they are joined with ", " and " y ".

## 3. Data model

New file `adapters/persistence-sqlite/src/main/sqldelight/migrations/8.sqm` (T01); `1.sqm`-`7.sqm` are unchanged
(NFR-002). The link model does not change.

| Change | Details |
|--------|---------|
| `relation_document` | `id INTEGER PRIMARY KEY` (the rowid of its `relation_search` row), `relation_key TEXT NOT NULL UNIQUE`, `source_id TEXT NOT NULL`, `target_id TEXT NOT NULL`; indexes on `source_id` and `target_id` |
| `relation_search` | `CREATE VIRTUAL TABLE relation_search USING fts5(source_reading, target_reading, source_name, target_name, tokenize = 'unicode61 remove_diacritics 2')`; its rowid is `relation_document.id` |

- The store writes both tables in the caller's transaction. Deleting by entity uses the indexes of
  `relation_document`, never a scan of the FTS table.
- The migration test (T01) migrates a version-7 database with free relations and typed links to 8 and checks that the
  tables exist, that every earlier row is kept, and that the new tables start empty.
- The `apps/api` test (T03) checks that a campaign migrated from the `7.sqm` schema (`user_version` 8) finds its
  relations in search (NFR-002).

## 4. Test strategy

As in plan 009 §4, with tag `@spec-010`:

- T02 writes every scenario of spec §6 with tags `@spec-010 @FR-nnn @Tnn @pending` plus `@api` or `@ui`;
- an implementation task removes `@pending` only from its own scenarios, once they pass;
- at `build-done` no `@pending` remains.

| Level | Additions in this spec |
|-------|------------------------|
| Unit | `TypedRelationKind` (readings, types, `FREQUENTS` vs `KNOWS`); `ListRelationRows` (the merge of FR-003, the opposite direction keeps its own row, every filter and their contradictions, the typed-only order and date, `INSIDE` from the hierarchy, 404); `RelationSearchDocuments` (texts and readings of every kind, `between` in both directions, `involving` with parent and children); `RelationsChanged` called by every write listed in §2.1 and not called when nothing changed; `IndexRelations`; `SearchEntities` (merge order, limit, `relations = false`, `namesOnly`, a name alone finds no relation, `fromTarget`) |
| Persistence integration | Migration 7 → 8; `SqliteRelationIndexStore` (the FR-010 matching rule, prefixes, accents, `replaceBetween`, `replaceInvolving`, `removeInvolving`, `replaceAll`); `ofKinds` |
| REST / `apps/api` | Routes with `testApplication`; `CompositionTest`: a rename, a move, a typed-link write, an inversion and a deletion update the relation index; the rebuild after migrating from 7 (NFR-002) |
| Web unit (Vitest) | `RelationRow` with typed chips and typed-only rows, read from either end; the filters ↔ URL; the "Relación de ficha" line (which kind for which types, "dentro de" rules, at most one button); `AttitudeDialog`; the FR-009 notice; the readings in `es.json` equal the spec §4 table; relation results in `SearchOverlay` |
| Performance (NFR-003) | `SearchPerformanceTest` adds 1,000 typed links. It measures the list (unfiltered and filtered by one entity), relation search queries, and a rename of an entity with 200 relations; it prints the medians (T03) |
| Acceptance `@api`, E2E `@ui` | The scenarios of spec §6. Every e2e test creates its own campaign |
| Architecture | NFR-001 keeps passing |

T01 runs `scripts/test.sh e2e`, because it changes persistence.

## 5. Risks and mitigations

| Risk | Mitigation |
|------|------------|
| A typed-link writer forgets `RelationsChanged`, so search is stale | §2.1 lists every writer; a unit test per writer; an `@api` scenario per kind family; T01 greps for every `insertIfAbsent`, `delete` and `updateAttitude` call and lists them in the report |
| A rename with 200 relations rebuilds 200 documents and passes 300 ms | One batch read of names; deletes by indexed `relation_document` columns; the performance test measures it (NFR-003) |
| The rebuild after migrating runs on every request | It runs only when `migratedFrom` is set, and `apps/api` remembers it per connection; a test checks that it runs once |
| Removing the `relations` field leaves stale fields in old entity documents | The field is rewritten away by the next write of each entity. An old campaign only gains a few false matches, and only until those writes (§6) |
| The changed `GET /relations` breaks the spec 009 web and steps before T04 | T03 adapts the steps and makes the minimal web compile fix (the section shows the free rows as before); T04 builds the rest |
| Readings differ between the backend and `es.json` | A Vitest test compares `es.json` with the spec §4 table; `@api` scenarios check the backend texts |
| Merge and filters get complex in the web | All merging and filtering is in `ListRelationRows`; the web only renders rows and reads them from an end |

## 6. Out of scope (technical)

- No full reindex of entity documents to drop the old `relations` field (§5).
- No change of the link model, of the typed-link use cases beyond calling `RelationsChanged`, or of their routes.
- No approximate search over relations; no search in relation descriptions (spec §3).
- No change to CI, `scripts/`, hooks or the convention plugins.

## 7. Task breakdown guidance

- **Order:**
  - T01 first, with T02 in parallel from the start;
  - T03 after T01 and T02;
  - T04 after T03 (the web client is typed from the contract T03 regenerates).
- **Shared files:**
  - `8.sqm` and `link.sq` only in T01;
  - `Composition.kt`, the routes and the contract only in T03 (T01 only makes what compiles);
  - the web only in T03 (compile fixes) and T04;
  - `search.feature` and `relations-section.feature` are written by T02 and later only lose `@pending` or get step
    fixes.
- **Briefs:** from `docs/templates/agent-brief.md`, with the Bash-write rule and the known failures (the Vitest
  timeouts: rerun once before reporting a failure).
- **The orchestrator does itself:**
  - contract regeneration and merge conflicts;
  - leftover `@pending` scenarios;
  - status updates and fixes of up to ~50 lines (regression test first);
  - the glossary entries of spec §7 (with this plan) and US-034 to `done` at the end.
- **After each merge:**
  - always `scripts/test.sh`;
  - after T01 and T03, `scripts/test.sh acceptance` and `scripts/test.sh e2e`;
  - after T04, `scripts/test.sh web` and `scripts/test.sh e2e`;
  - `acceptance` and `e2e` again before `build-done`.
- **Before the review:** the owner's manual test of every FR (NFR-008). The orchestrator writes the script of steps
  per FR (doc 40) after T04, and records the result in the spec.
- **Checkpoints:**
  - `plan-approved` before T01;
  - `build-done` after T04, the manual test and the `@pending` check;
  - `review-passed` after the reviewer's verdict;
  - `merged` after the owner merges.
- **Size:** 4 tasks, spec of size M-L.

## 8. Traceability (second reading, before launching any task)

> Filled by the orchestrator before launching any task, against the code and the spec §6 titles; checked again after
> T02 (its final titles are below; extra scenarios at the end of the table). Every sentence of every FR that states a behaviour gets
> a row; a row with an empty cell is a gap to fix before launching.

| FR (sentence) | Scenario(s) | Task (`@Tnn`) | Scenario's file in that task's Allowed files | Fixed UI texts / §8 assumptions for the brief |
|---------------|-------------|---------------|----------------------------------------------|-----------------------------------------------|
| FR-001 the section lists every typed link of the seven kinds besides free relations | "La sección muestra las relaciones de ficha" (one per kind, `dentro de` included) | T03 | `tests/acceptance/features/relations/relations-section.feature` | the seven kinds of spec §4 |
| FR-001 mentions and "Sobre" are not listed | "Las menciones no son relaciones" | T03 | `tests/acceptance/features/relations/relations-section.feature` | — |
| FR-002 typed chip: filled, icon, before the free chips; attitude adds its value | `@ui` "La relación de ficha es un chip aparte" | T04 | `tests/acceptance/features/relations/relations-section.feature` | "actitud hacia · Confía" |
| FR-002 typed-only row: no star, validity or draft; body shows the attitude's note | `@ui` "La relación de ficha es un chip aparte"; "La sección muestra las relaciones de ficha" (note in the API) | T04, T03 | `tests/acceptance/features/relations/relations-section.feature` | — |
| FR-003 one row per pair and direction; the typed link is a chip on each free row of its stored direction | "Una relación libre lleva el chip de la relación de ficha del mismo par" | T03 | `tests/acceptance/features/relations/relations-section.feature` | stored direction (spec §8) |
| FR-003 with no free row in that direction the typed link has its own row ("Elira — miembro de → Gremio") | "Sin relación libre, la de ficha tiene su fila" (with a free relation stored the other way round) | T03 | `tests/acceptance/features/relations/relations-section.feature` | — |
| FR-003 with an entity filter rows and chips read from that entity | "Filtrar por el otro extremo lee la relación de ficha desde él" (the API returns both ends; the web reads) and `@ui` "La relación de ficha es un chip aparte" (read from the organization: "tiene como miembro: Kael", the spec 009 FR-008 pattern) | T03, T04 | `tests/acceptance/features/relations/relations-section.feature` | readings from the target (spec §4) |
| FR-004 category filter: seven typed kinds first in "De ficha", then free categories | "Filtrar por una relación de ficha"; `@ui` "El filtro de clase se conserva al volver atrás" (the group is visible) | T03, T04 | `tests/acceptance/features/relations/relations-section.feature` | "De ficha"; a typed kind filter lists each link in its own row (plan §9) |
| FR-004 "Clase": Todas / Libres / De ficha, in the URL; Libres without chips; De ficha each in its own row | "Filtrar solo libres o solo de ficha"; `@ui` "El filtro de clase se conserva al volver atrás" | T03, T04 | `tests/acceptance/features/relations/relations-section.feature` | "Clase", "Todas", "Libres", "De ficha" |
| FR-005 typed-only rows count as "Sin indicar" for filter and order; dated by their newest typed link | "Las relaciones de ficha cuentan como sin indicar" | T03 | `tests/acceptance/features/relations/relations-section.feature` | "dentro de" dated by the location's last change (spec §8) |
| FR-006 "Aún no hay relaciones" | `@ui` "La sección vacía"; the spec 009 scenarios that show the old text | T04 | `tests/acceptance/features/relations/relations-section.feature`, `tests/acceptance/features/relations/free-relations.feature`, `tests/acceptance/features/deletion/deletion.feature` | "Aún no hay relaciones" |
| FR-007 "Relación de ficha:" with one button per admitted kind not yet existing; press creates and closes | `@ui` "Crear una relación de ficha desde Nueva relación" | T04 | `tests/acceptance/features/relations/relations-section.feature` | "Relación de ficha:" |
| FR-007 "Dentro de" only when the source has no parent and the target is not inside it | "No se ofrece dentro de a una ubicación con padre" (`@api`: the location PATCH rejects the cycle; the button rule in Vitest) | T03, T04 | `tests/acceptance/features/relations/relations-section.feature` | — |
| FR-007 "actitud hacia" asks for the value (required) and the note | `@ui` "Crear una actitud pide su valor" | T04 | `tests/acceptance/features/relations/relations-section.feature` | the attitude values of spec 008 |
| FR-008 "Editar actitud" edits value and note | "Editar una actitud desde la sección"; `@ui` journey | T03, T04 | `tests/acceptance/features/relations/relations-section.feature`, `tests/acceptance/features/journeys/relations-section.feature` | "Editar actitud" |
| FR-008 "Quitar" confirms with the row header and deletes | "Quitar una relación de ficha"; `@ui` journey | T03, T04 | `tests/acceptance/features/relations/relations-section.feature`, `tests/acceptance/features/journeys/relations-section.feature` | "Quitar"; header "Elira — miembro de → Gremio" |
| FR-008 deleting the last free relation leaves the typed links in their own row | "Al borrar la libre queda la de ficha" | T03 | `tests/acceptance/features/relations/relations-section.feature` | — |
| FR-009 notice when the ends already have typed links in that direction, without blocking; names them all | `@ui` "Dos extremos con relación de ficha lo avisan" | T04 | `tests/acceptance/features/relations/relations-section.feature` | "Elira ya es miembro de Gremio. Añade lo que esta relación tiene de propio."; per-kind sentences (plan §2.7) |
| FR-010 a free relation found by label and inverse label, with the ends' names | "Buscar una relación por su etiqueta y un extremo" ("hermano de Elira" and "hermano de") | T03 | `tests/acceptance/features/search/search.feature` | — |
| FR-010 a typed link found by its two readings | "Buscar una relación de ficha" ("miembro de Gremio"; "tiene como miembro") | T03 | `tests/acceptance/features/search/search.feature` | readings of spec §4 |
| FR-010 a relation needs one word in its texts; a name alone finds none | "El nombre solo no encuentra relaciones" | T03 | `tests/acceptance/features/search/search.feature` | spec §8 |
| FR-011 the result reads from the matched end, with "Relación" badge, typed chips and "Borrador" | "Buscar una relación por su etiqueta y un extremo" (`from` follows the inverse label); `@ui` "Abrir una relación desde la búsqueda filtra la sección" | T03, T04 | `tests/acceptance/features/search/search.feature` | "Relación" |
| FR-011 opening it shows the section filtered by both ends | `@ui` "Abrir una relación desde la búsqueda filtra la sección"; journey | T04 | `tests/acceptance/features/search/search.feature`, `tests/acceptance/features/journeys/relations-section.feature` | — |
| FR-011 the type filter gains "Relaciones" | "Filtrar la búsqueda por relaciones" (`type=RELATION`; added by this plan) | T03 | `tests/acceptance/features/search/search.feature` | "Relaciones" |
| FR-011 entities no longer found by their relations' labels | "La entidad ya no se encuentra por la etiqueta"; the spec 009 FR-018 scenarios rewritten by T02 | T03 | `tests/acceptance/features/search/search.feature` | — |
| FR-012 creating, editing, inverting or deleting a relation or a typed link updates the relation documents | "Leer una relación desde el otro extremo cambia el resultado" and "Quitar una relación de ficha la quita de la búsqueda" (added by this plan) | T03 | `tests/acceptance/features/search/search.feature` | — |
| FR-012 renaming an entity or changing its disambiguator updates them | "Renombrar un extremo actualiza la búsqueda de sus relaciones" | T03 | `tests/acceptance/features/search/search.feature` | — |
| FR-012 deleting an entity removes its relations' documents | "Eliminar una entidad quita sus relaciones de la búsqueda" | T03 | `tests/acceptance/features/search/search.feature` | — |
| NFR-005 keyboard only | `@ui` "La sección con relaciones de ficha se maneja solo con el teclado" (added by this plan) | T04 | `tests/acceptance/features/relations/relations-section.feature` | — |
| FR-004 contradictory filters and bad values (T02 extras) | "Los filtros contradictorios dan una lista vacía"; "Un filtro mal escrito da 400 y una entidad desconocida 404" | T03 | `tests/acceptance/features/relations/relations-section.feature` | plan §9 |
| FR-005 typed-only rows by their latest change, "dentro de" by the location's (T02 extra) | "Las filas de ficha van por su cambio más reciente y dentro de por el de la ubicación" | T03 | `tests/acceptance/features/relations/relations-section.feature` | — |
| FR-010 every typed kind by both readings (T02 extra) | Esquema "Cada relación de ficha se encuentra por su lectura desde el origen y desde el destino" | T03 | `tests/acceptance/features/search/search.feature` | readings of spec §4 |
| FR-011 draft, typed chips and fragment of a result (T02 extra) | "El resultado lleva el borrador, las relaciones de ficha y el fragmento"; `@ui` "El resultado de una relación muestra su insignia y sus marcas" | T03, T04 | `tests/acceptance/features/search/search.feature` | "Relación", "Borrador" |
| FR-012 moving a location updates "dentro de" (T02 extra) | "Mover una ubicación actualiza la búsqueda de dentro de" | T03 | `tests/acceptance/features/search/search.feature` | — |
| FR-011 spec 009 FR-018 scenarios rewritten (T02) | "Buscar por la etiqueta encuentra la relación y no a sus extremos"; "Sin etiqueta inversa la relación se encuentra por su etiqueta y por cualquiera de sus extremos"; "El nombre de un extremo encuentra a la entidad y no a su relación"; "Se encuentran relaciones entre entidades de cualquier tipo por sus etiquetas"; "Leer una relación desde el otro extremo no cambia lo que se encuentra"; "Editar o eliminar una relación actualiza la búsqueda de la relación"; "La descripción de la relación no se busca" | T03 | `tests/acceptance/features/search/search.feature` | — |
| Journey (FR-007, FR-008, FR-011) | `@ui` "Crear una relación de ficha, editar una actitud, encontrarla en la búsqueda y quitarla" | T04 | `tests/acceptance/features/journeys/relations-section.feature` | — |
| FR-003 (2026-12-08) the whole line in every row, from the filtered entity | `@ui` "Con el filtro la línea completa empieza por la entidad filtrada"; the spec 009 `@ui` scenarios that check "hermana de: Varo" | T05 | `tests/acceptance/features/relations/relations-section.feature`, `tests/acceptance/features/relations/free-relations.feature` | "Varo — hermano de → Elira" from Varo |
| FR-007 (2026-12-08) basic categories in "Categorías"; label optional with one; attitude value and note in the dialog; unmarking deletes after confirming | `@ui` "Marcar una categoría básica crea la relación de ficha junto a la libre"; `@ui` "Una categoría básica sin etiqueta crea solo la relación de ficha"; `@ui` "Marcar actitud hacia pide su valor en el diálogo"; `@ui` "Desmarcar una categoría básica quita la relación de ficha" | T05 | `tests/acceptance/features/relations/relations-section.feature` | "Valor", "Nota"; "Elira — es maestra del → Gremio" with "miembro de" |
| FR-008 (2026-12-08) "Editar" and "×" on every row | `@ui` "Editar una fila solo de ficha y darle etiqueta"; journey | T05 | `tests/acceptance/features/relations/relations-section.feature`, `tests/acceptance/features/journeys/relations-section.feature` | — |
| FR-003 (2026-12-08) a typed link is a chip on the free rows of its pair in either direction; after "Leer desde el otro extremo" it stays | "Sin relación libre, la de ficha tiene su fila" and the search scenarios that checked the stored direction, adapted by T05 | T05 | `tests/acceptance/features/relations/relations-section.feature`, `tests/acceptance/features/search/search.feature` | "Gremio — tiene como maestra → Elira" with "tiene como miembro" |
| FR-004 (2026-12-08) the category filter follows "Clase" | `@ui` "El filtro de clase se conserva al volver atrás" (extended by T05) | T05 | `tests/acceptance/features/relations/relations-section.feature` | — |
| FR-009 (2026-12-08) existing typed links show marked | `@ui` "Dos extremos con relación de ficha lo avisan" | T05 | `tests/acceptance/features/relations/relations-section.feature` | — |

## 9. Agent-introduced assumptions

- Relations have their own search tables (`relation_document`, `relation_search`) rather than rows of
  `search_entry`, because `search_entry` is keyed by an entity type and `core/**` does not change.
- `8.sqm` only creates the tables. `apps/api` builds the relation index on the first use of a campaign migrated from a
  version below 8, instead of filling it in SQL.
- One port `RelationsChanged(a, b)` covers every write of a free relation or a typed link. Rename, move and deletion
  reuse the existing ports of the owning features.
- `RelationEndsChanged`, `FreeRelationLabels` and the reindexing of the other ends after a deletion are removed with
  the `relations` field. No full reindex removes the stale field from old documents.
- Only one typed kind fits a pair of types in one direction, so a typed-only row holds one typed link and the dialog of
  FR-007 offers at most one button. FR-009 "with several typed links" cannot happen today; the sentence still joins
  several.
- The key of "dentro de" is `inside:<childId>`, and its `linkId` is null.
- The readings of spec §4 are in the backend (for search) and in `es.json` (for the web); a test compares them.
- **New:** with a typed kind in the category filter, each typed link of that kind has its own row, as with "De ficha".
  A free category keeps the typed chips on its rows.
- **New:** contradictory filters ("Libres" with a typed kind, "De ficha" with a free category, "De ficha" with a
  validity other than "Sin indicar") give an empty list ("Ninguna relación cumple el filtro"), not an error.
- **New:** search order: entities found by name first, then relations, then the other entities, then approximate and
  weak ones; the 50-result limit counts them all.
- **New:** `type=RELATION` is a value of the existing `type` parameter. With types but not `RELATION`, no relations;
  with `match=names`, never.
- **New:** a free relation's result shows the typed chips of its pair in its stored direction; a typed link's result
  shows its own chip.
- **New:** the FR-009 sentences per kind: "ya es miembro de", "ya frecuenta", "ya conoce", "ya opera en", "ya está
  dentro de", "ya tiene una actitud hacia", "ya tiene el rol".
- **New:** "Quitar" on "dentro de" sends the location `PATCH` with `parentId: null`; the location moves to the root.
- **New:** three scenarios not titled in spec §6: "Filtrar la búsqueda por relaciones", "Leer una relación desde el
  otro extremo cambia el resultado" with "Quitar una relación de ficha la quita de la búsqueda" (FR-012), and the
  keyboard scenario (NFR-005).
- After T01 and T02 (orchestrator, 2026-12-07):
  - `SearchEntities` also takes `entities: Boolean` (T01), so `type=RELATION` alone returns only relations.
  - The rebuild runs for any non-null `migratedFrom` (SQLDelight versions, §2.4).
  - With an entity filter a typed-only row reads like a free row (spec 009 FR-008): "tiene como miembro: Kael". The
    form "Gremio — tiene como miembro → Elira" is the neutral header, used without a filter, in search results and in
    confirmations. The `@ui` scenario of T02 was corrected to this.
  - Stop words ("de", "hacia", "en", "por") are still ignored, so "actitud de Elira" finds the attitude read from its
    source; the owner keeps it so (2026-12-07).
- After the owner's manual test (2026-12-08; spec §8, §10), task T05, web only:
  - every row shows the whole line from the filtered entity ("Line of a row" in spec §4); the spec 009 forms
    "hermana de: Varo" and "Elira → hermana de" leave the section;
  - typed kinds are basic categories in the "Categorías" field of the dialog (create and edit), with an optional label
    when one is marked and the attitude's value and note in the dialog; the "Relación de ficha:" buttons,
    `AttitudeDialog` as a separate flow and the row actions "Editar actitud" and "Quitar" go away; every row has
    "Editar" and "×";
  - the save of one dialog is several requests (the free relation and the corresponding typed link, if any), as the
    spec 009 hint already does; no new route;
  - the category filter offers only the typed kinds with "De ficha" and only the free categories with "Libres";
  - backend (corrected by the owner, 2026-12-08): `ListRelationRows` joins a typed link to the free rows of its pair in
    either stored direction (it replaces "same source and target" of §2.1), and a free relation's search result
    carries the typed link of its pair whatever the direction (it replaces "in its stored direction" of §2.6). The web
    reads the chip from the row's first entity.
- After the review (2026-12-08): the FR-007 offer of "dentro de" is covered by Vitest (`RelationsTyped.test.tsx`); the
  `@api` scenario "No se ofrece dentro de a una ubicación con padre" checks the hierarchy rule behind it and is tagged
  `@FR-012` too (review F4). F1 and F2 go to T06.
