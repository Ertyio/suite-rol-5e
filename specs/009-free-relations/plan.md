---
spec: "009"
status: approved         # draft | approved | superseded
---

# Plan — Spec 009 Free relations

> The HOW. The spec is the WHAT. If writing this plan reveals a gap in the spec,
> fix the spec first.

## 1. Approach

The layers are those of specs 005-008, with few, large tasks. The orchestrator does the small fixes, regenerates
the contract after merges and makes the documentation changes.

**Key ideas:**

- **A free relation is a row of `link`.**
  - It has kind `FREE_RELATION` and its own columns.
  - Its categories go in a table of their own.
  - The existing reads and deletions of `involving` and `deleteAllOf` already cover every link of an entity. So
    deleting an entity deletes its free relations with no new deletion path (FR-019).
  - `features/links` owns them: a `FreeRelation` domain class, its own repository port and use cases. The
    typed-link code does not change.
- **One indexing point for all six types (FR-018).**
  - `apps/api` decorates `indexEntity`: before a document reaches the index, it appends one field `relations`,
    the labels of the entity's free relations as read from it.
  - This covers every `toSearchDocument` call of every feature (create, update, rewrite, describer) without
    changing any feature.
  - A write of a relation reindexes both ends through a port `RelationEndsChanged` (as `MembershipChanged`).
  - Only labels are indexed, not the other end's name (FR-018 as clarified), so a rename needs no new cascade.
- **Names in batch.** The list reads both ends' names and types with one batch port (`EntitySummaries`), not one
  call per end, so 1,000 relations stay under the NFR-004 limit.
- **The web owns the typed-relation hint (FR-017).**
  - The four names and the pairs of types are a table in the web.
  - The button calls the existing typed-link routes: memberships, NPC and PC frequents, "opera en".
  - No new route is needed.
- **The suggested categories live in the backend (FR-016).** `GET /relation-categories` returns the twelve, then
  the campaign's own, so an `@api` scenario can check the list.

**Tasks:**

1. **T01 Backend foundation:**
   - `LinkKind.FREE_RELATION` in `core/entity-graph`;
   - migration `7.sqm`;
   - the `links` domain, use cases and ports, with their repository and SQL;
   - unit and integration tests; no wiring.
2. **T02 Scenarios** (test-writer), in parallel with T01 from the start, tagged `@pending`.
3. **T03 Backend wiring:**
   - routes;
   - the search decorator and reindexing;
   - the deletion impact and the reindexing of the other ends;
   - the performance test;
   - the regenerated contract.
4. **T04 Web:**
   - the "Relaciones" section, its filters in the URL, the dialog with its suggestions and the typed-relation
     hint, the star and the deletion;
   - `EntitySelect` with six types;
   - the deletion line and the search field label;
   - the Playwright specs and the journey.

Then the owner's manual test of every FR (NFR-009), then the review.

**New dependencies:** none. A task that needs one stops and reports it (NFR-007).

## 2. Components and contracts

### 2.1 `core/entity-graph` (T01, NFR-002)

| Declaration | Change |
|-------------|--------|
| `LinkKind` | adds `FREE_RELATION(EntityType.entries.toSet(), EntityType.entries.toSet())`, with KDoc |

`MODULE.md` and the `.api` dump are updated. `core/**` is allowed only in T01. T01 also makes the compile fixes the
new value forces elsewhere (exhaustive `when`), and reports them.

### 2.2 `features/links` (T01; wired in T03)

| Part | Contents |
|------|----------|
| Domain | `FreeRelation(id, source: EntityRef, target: EntityRef, label, inverseLabel?, categories: List<String>, validity: RelationValidity, draft, description?, highlighted, createdAt, updatedAt)`. `RelationValidity { CURRENT, PAST, FUTURE, UNSPECIFIED }`. `RelationLabel.of(text)`: one line, trimmed, 1-80 characters (FR-003). `RelationCategory.of(text)`: 1-40 characters. The key of a label or a category is `NameKey` (ignoring case and accents). `FreeRelation.labelFrom(entityId)`: the label as read from that end, for search (FR-018). `SUGGESTED_CATEGORIES`: the twelve of FR-016, in that order. |
| Use cases | `CreateFreeRelation`: both ends exist (else 404) and differ (else 400 `same-entity`). A duplicate (same ends, direction and label key) gives 409 `duplicate-relation`. Categories are deduplicated and reuse the spelling already stored in the campaign (FR-016). `UpdateFreeRelation(id, patch)`: the optional fields, `highlighted`, and `invert` (swaps the ends and keeps the labels; the duplicate rule applies after swapping); it stores `updatedAt` (FR-005). `GetFreeRelation`. `DeleteFreeRelation`. `ListFreeRelations(filter)`: filters by `entityId`, `otherEntityId` (either direction), `category` (by key) and `validity`; ordered as FR-010. `LabelSuggestions(q)` and `CategorySuggestions` (FR-015, FR-016). `FreeRelationLabels(entity)`: the labels as read from that entity, for the search decorator. Every write runs in `TransactionRunner` and calls `RelationEndsChanged` for both ends. |
| Ports | `FreeRelationRepository`; `EntitySummaries` (`summaries(refs): Map<EntityRef, EntitySummary>`, a batch read, wired in `apps/api` over the describers); `RelationEndsChanged` (`changed(ref)`, wired to `SearchReindexer`). It uses the existing `EntityDirectory` for existence. |
| Changed | `LinkCounts` counts `FREE_RELATION` links as `LinkImpact.freeRelations`. `RemoveEntityLinks` reindexes the other ends of the deleted free relations after `deleteAllOf`. `insertIfAbsent` rejects `FREE_RELATION`, as it rejects `MENTION`. |

### 2.3 Composition root and REST (T03)

`apps/api` wires:

- the use cases of §2.2 and their ports;
- the search decorator: `indexEntity` appends the field `relations` (one line per label, plain text) from
  `FreeRelationLabels`, read lazily (the wiring is circular, as for locations);
- `RelationEndsChanged` → `reindexer.reindex`.

`features/search` shows a match in `relations` as `matchedField = "relations"` with its fragment. It is not a weak
field: the result keeps its place, like a match in locations or organizations.

### 2.4 HTTP contracts (JSON, camelCase; all under `/api/campaigns/{campaignId}`)

| Resource | Shape |
|----------|-------|
| Relation | `FreeRelationDto {id, source: {id, type, name, disambiguator?}, target: {…}, label, inverseLabel?, categories: [..], validity: CURRENT\|PAST\|FUTURE\|UNSPECIFIED, draft, description?, highlighted, createdAt, updatedAt}` |
| List | `GET /relations?entityId=&otherEntityId=&category=&validity=` → `[FreeRelationDto]` in the order of FR-010. An unknown `entityId` gives 404; a bad `validity` gives 400. Reading a row from the filtered entity is done in the web (the DTO carries both ends) |
| Create | `POST /relations {sourceId, targetId, label, inverseLabel?, categories?, validity?, draft?, description?}` → 201 `FreeRelationDto`. 400 for validation and `same-entity`; 404 for an unknown end; 409 `duplicate-relation` |
| Read, edit, delete | `GET`, `PATCH`, `DELETE /relations/{relationId}`. `PATCH` takes any of `label`, `inverseLabel` (empty = none), `categories`, `validity`, `draft`, `description`, `highlighted`, `invert: true`, and returns the DTO. `DELETE` → 204 |
| Suggestions | `GET /relation-labels?q=` → `[{text, pairedWith?, uses}]`: labels and inverse labels that contain `q` (ignoring case and accents), most used first, at most 10. `pairedWith` is the inverse most often used with that text. `GET /relation-categories` → `[string]`: the twelve, then the campaign's others, alphabetically |
| Impact | The spec 007 shape gains `links.freeRelations` |
| Search | `matchedField: "relations"` with its fragment |

Errors use the problem types of spec 004 plus `same-entity` (400) and `duplicate-relation` (409). Every task that
changes routes regenerates `openapi/openapi.json` and `web/src/api/schema.d.ts`.

### 2.5 Web (T04)

| Area | Contract |
|------|----------|
| `web/src/features/relations/` | `RelationsPage` at `/campaigns/$campaignId/relations`, with the search params `entity`, `other`, `category` and `validity` (validated in the route). Filters on top, then "Nueva relación", then the list. `RelationRow`: the header and the collapsible body of FR-007; with the entity filter it reads from that entity (spec §4, "Text of a relation as read from an end"). `RelationDialog`: create and edit (FR-011, FR-012) with the folded "Enriquecer" part, "Invertir sentido" in edit, the label autocomplete (FR-015), the categories input (FR-016) and `TypedRelationHint` (FR-017). The deletion confirmation (FR-014). |
| Navigation | The entry "Relaciones" after "Información" in `CampaignShell` and its route in `router.tsx` (FR-006) |
| `EntitySelect` | The `entity` kind gains information items and classes or trades: six types, with their badges |
| `DeleteEntityDialog` | The line "N relaciones libres" |
| Search | The field label `search.fields.relations` = "relaciones" |
| i18n | The key group `relations` in `web/src/i18n/es.json` |

## 3. Data model

New file `adapters/persistence-sqlite/src/main/sqldelight/migrations/7.sqm` (T01); `1.sqm`-`6.sqm` are unchanged
(NFR-003).

| Change | Details |
|--------|---------|
| `link` gains columns | `label TEXT`, `label_key TEXT`, `inverse_label TEXT`, `inverse_label_key TEXT`, `validity TEXT`, `draft INTEGER`, `description TEXT`, `highlighted INTEGER`, `updated_at INTEGER`; all null on other kinds |
| Unique index | `link_free_relation_unique ON link(source_id, target_id, label_key) WHERE kind = 'FREE_RELATION'` (FR-002) |
| `link_category` | `link_id TEXT NOT NULL`, `category`, `category_key`; primary key `(link_id, category_key)`; index on `category_key` |

- The repository deletes a relation's categories with it, in its own deletion and in `deleteAllOf`.
- The free-relation queries go in a new `freeRelation.sq`. `link.sq` changes only in the deletion of every link of
  an entity (it also deletes their `link_category` rows).
- The NFR-003 test opens a version-6 database with every entity type and link kind and checks every row after
  migrating to 7.

## 4. Test strategy

As in plan 008 §4, with tag `@spec-009`:

- T02 writes every scenario of spec §6 with tags `@spec-009 @FR-nnn @Tnn @pending` plus `@api` or `@ui`;
- an implementation task removes `@pending` only from its own scenarios, once they pass;
- at `build-done` no `@pending` remains.

| Level | Additions in this spec |
|-------|------------------------|
| Unit | `RelationLabel`, `RelationCategory`; `FreeRelation.labelFrom`; create (same entity, duplicate ignoring case and accents, opposite direction allowed, category reuse); update and `invert` (duplicate after swapping, `updatedAt`, both ends reindexed); the list order and filters; label suggestions (contains, accents, most used, `pairedWith`); category suggestions; `LinkCounts.freeRelations`; `RemoveEntityLinks` reindexes the other ends |
| Persistence integration | Migration 6 → 7 (NFR-003); `SqliteFreeRelationRepository` (unique index, categories, filters, deletion with categories) |
| REST / `apps/api` | Routes with `testApplication`; the search decorator adds `relations` to every type's document |
| Web unit (Vitest) | `RelationsPage` (filters ↔ URL, empty texts), `RelationRow` (read from the filtered entity, marks), `RelationDialog` (required fields, folded part, invert, a suggestion fills only its field), `TypedRelationHint` (the four names, the pairs of types, the direction), `EntitySelect` with six types |
| Performance (NFR-004) | `SearchPerformanceTest` adds 1,000 free relations and 300 distinct labels. It measures the list (unfiltered and filtered by one entity) and the label suggestions, and prints the medians (T03) |
| Acceptance `@api`, E2E `@ui` | The scenarios of spec §6. Every e2e test creates its own campaign |
| Architecture | NFR-001 keeps passing |

T01 runs `scripts/test.sh e2e`, because it changes persistence.

## 5. Risks and mitigations

| Risk | Mitigation |
|------|------------|
| The search decorator reads the relations of an entity on every index call and slows bulk writes | One indexed query by `source_id` or `target_id`; the performance test covers search after seeding |
| The decorator runs before `links` is built (circular wiring) | It reads `links` lazily, as the existing ports do; `CompositionTest` checks a document with a relation |
| A relation write forgets to reindex an end, so search is stale | `RelationEndsChanged` is called in every write use case; unit tests check create, edit, invert and delete; an `@api` scenario checks invert |
| `deleteAllOf` leaves orphan categories | The repository deletes the categories in the same transaction; an integration test checks it |
| Listing reads 2,000 names one by one | The batch port `EntitySummaries`; the performance test measures 1,000 relations |
| T04 edits `EntitySelect`, used by many sheets | The existing selector tests keep passing; the four-type uses are unchanged |

## 6. Out of scope (technical)

- No reindex job for existing documents: no campaign has free relations yet.
- No change to the typed-link tables or use cases beyond §2.2 "Changed".
- No change to CI, `scripts/`, hooks or the convention plugins.

## 7. Task breakdown guidance

- **Order:**
  - T01 first, with T02 in parallel from the start;
  - T03 after T01 and T02;
  - T04 after T03 (the web client is typed from the contract T03 regenerates).
- **Shared files:**
  - `core/**` and `7.sqm` only in T01;
  - `Composition.kt`, the routes and the contract only in T03;
  - `EntitySelect`, `DeleteEntityDialog`, `CampaignShell`, `router.tsx` and `es.json` only in T04.
- **Briefs:** from `docs/templates/agent-brief.md`, with the Bash-write rule and the known failures (the Vitest
  timeouts: rerun once before reporting a failure).
- **The orchestrator does itself:**
  - contract regeneration and merge conflicts;
  - leftover `@pending` scenarios;
  - status updates and fixes of up to ~50 lines (regression test first);
  - US-018 to `done` at the end.
- **After each merge:**
  - always `scripts/test.sh`;
  - after T01 and T03, `scripts/test.sh acceptance`;
  - after T04, `scripts/test.sh web` and `scripts/test.sh e2e`;
  - `acceptance` and `e2e` again before `build-done`.
- **Before the review:** the owner's manual test of every FR (NFR-009). The orchestrator writes the script of steps
  per FR after T04, and records the result in the spec.
- **Checkpoints:**
  - `plan-approved` before T01;
  - `build-done` after T04, the manual test and the `@pending` check;
  - `review-passed` after the reviewer's verdict;
  - `merged` after the owner merges.
- **Size:** 4 tasks, spec of size M.

## 8. Traceability (second reading, before launching any task)

> Filled by the orchestrator after `tasks.md` and T02's feature files exist, checked against the code. Every sentence
> of every FR that states a behaviour gets a row; a row with an empty cell is a gap to fix before launching.

| FR (sentence) | Scenario(s) | Task (`@Tnn`) | Scenario's file in that task's Allowed files | Fixed UI texts / §8 assumptions for the brief |
|---------------|-------------|---------------|----------------------------------------------|-----------------------------------------------|
| *(filled after T02, before T03)* | | | | |

## 9. Agent-introduced assumptions

- A free relation is a row of `link` with extra columns, and its categories are a table `link_category`, rather
  than a table of its own. This reuses the existing deletion of every link of an entity.
- The search decorator in `apps/api` appends the field `relations` to every document, instead of each feature
  reading its relations through a port.
- A match in `relations` is not a weak field: the result keeps its place.
- The typed-relation hint is web-only and calls the existing typed-link routes.
- The suggested categories come from the backend.
- **New:** label suggestions return at most 10 items. A text used with several inverses shows the one used most
  often.
- **New:** problem types `same-entity` (400) and `duplicate-relation` (409).
- **New:** `invert` is a field of `PATCH`, not a route of its own.
- **New:** reading a row from the filtered entity is done in the web; the API always returns source and target.
