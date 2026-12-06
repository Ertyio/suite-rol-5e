---
spec: "008"
status: approved         # draft | approved | superseded
---

# Plan — Spec 008 Common knowledge

> The HOW. The spec is the WHAT. If writing this plan reveals a gap in the spec,
> fix the spec first.

## 1. Approach

Same layering as specs 005-007, with few, large tasks. Small fixes, contract regeneration after merges and
documentation touches are done by the orchestrator.

**Key ideas:**

- **Two new modules.**
  - `features/character-classes` owns the class or trade entity, like `organizations` owns organizations.
  - `features/knowledge` owns blocks and copies (ADR-0015 §8, ADR-0016). Copies are rows of its own, never links.
  - Neither imports another feature: they reach names, relations, mentions, reindexing and deletion through
    ports wired in `apps/api`.
- **Blocks live in `knowledge`, but are indexed with their source.**
  - Organizations, locations and classes build their search document with the block text, read through a port.
  - Saving a block reindexes its source through the port `SourceReindex`, wired in `apps/api` to the existing
    describer-based `SearchReindexer`. Every search document of a source includes its block: the describer and
    every `toSearchDocument` call of create, update and text rewrite.
- **"Outdated" ignores mention names.** A copy is outdated when its text differs from the block, with every token
  reduced to its id (`@[Elira](entity:x)` → `@(entity:x)`). Renaming a mentioned entity rewrites the block's tokens
  (spec 007), but must not mark every copy outdated (FR-015).
- **A copy keeps its source's last name.** The PC's section shows the current name while the source exists. When
  the source is deleted, `knowledge` stores its last name in the copies (FR-017, §8 of the spec).
- **One rule for weak search results.** A result is weak when every field it matches in is a "weak field": the
  text of an information item, or a block. Weak results go last. A match in a name or in a bold span keeps the
  result in its place. This replaces the information-only rule of spec 007 FR-016, with the same behaviour for
  information items.

**Tasks:**

1. **T01 Foundation:**
   - the `core/entity-graph` changes (§2.2) and migration `6.sqm` (§3);
   - the two new modules, registered in Gradle, with their domain, use cases, ports and SQL repositories, and
     no wiring.
2. **T02 Scenarios** (test-writer), in parallel from the start, tagged `@pending`.
3. **T03 Classes and knowledge backend:**
   - routes and wiring of classes and knowledge;
   - blocks in search with the weak-field rule;
   - mentions in blocks;
   - campaign contents;
   - deletion of classes and its effect on copies (sources deleted, PCs deleted);
   - the performance test.
4. **T04 Roles and known locations backend:**
   - roles for PCs;
   - the `HAS_CLASS` links of PCs and NPCs and the "La tienen" read;
   - `FREQUENTS` for PCs and their search document, reindexed when a known location is renamed or moved;
   - the PC's knowledge sources, so FR-012 and FR-013 work.
5. **T05 Web: classes, roles and known locations:**
   - the "Clases y oficios" section and sheet;
   - the shared roles input with classes;
   - the PC roles field and the "Ubicaciones conocidas" tab.
6. **T06 Web: blocks and copies:**
   - the block on three sheets, with its indicator and dialog;
   - the row buttons and the roles button;
   - the PC's collapsible section;
   - the deletion counts and the journey.
7. **T07 Vitest timeouts** (NFR-007): the investigation and, if it applies, a fix in the web test setup.

Then the owner's manual test of every FR (NFR-010), then the review.

**New dependencies:** none. A task that needs one stops and reports it (NFR-008).

## 2. Components and contracts

### 2.1 Gradle modules (T01)

- `:features:character-classes` and `:features:knowledge`: `suite.kotlin-domain`, depending on
  `:core:entity-graph` and `:core:campaign`, like `features/organizations`.
- T01 registers them in `settings.gradle.kts` and adds them to the dependencies of `adapters/persistence-sqlite`,
  `adapters/rest` and `apps/api`.
- `tests/architecture` already scans every feature. T01 checks that the two modules are covered, and that
  `knowledge` imports no feature.

### 2.2 `core/entity-graph` (T01, NFR-002)

| Declaration | Change |
|-------------|--------|
| `EntityType` | adds `CHARACTER_CLASS` |
| `LinkKind` | adds `HAS_CLASS(setOf(PC, NPC), setOf(CHARACTER_CLASS))`; `FREQUENTS` gains `PC` as a source; `MENTION` gains `CHARACTER_CLASS` as a source and a target |
| `MentionField` | adds `COMMON_KNOWLEDGE` (`commonKnowledge`) |

`ABOUT` and the highlights do not gain `CHARACTER_CLASS` (spec §3). `MODULE.md` and the `.api` dump are updated.
`core/**` is allowed only in T01. T01 also makes the compile fixes that the new values force elsewhere
(exhaustive `when`).

### 2.3 Features

| Feature | Owns / changes | Ports and use cases |
|---------|----------------|---------------------|
| `character-classes` (T01, wired in T03) | `CharacterClass(id, name, createdAt, updatedAt)` | **Use cases:** `CreateCharacterClass` (name required, unique by `NameKey`, `duplicate-name` problem as spec 004); `RenameCharacterClass`; `ListCharacterClasses` (alphabetical by `NameKey`); `GetCharacterClass`; `CharacterClassDescriber`; `CharacterClassDeletionImpact` and `DeleteCharacterClass` (the organization pattern of spec 007). **Ports:** its repository; `CharacterClassSearchIndexer`; `EntityRenamed` (the rename cascade of spec 007); `CharacterClassCommonKnowledge` (`text(id)` and `emphasis(id)`, for the search document); `CharacterClassDeletionLinks` (ties and removeAll, as organizations); `CharacterClassKnowledge` (`copiesKept(id): Int` and `sourceRemoved(id, lastName)`); `CharacterClassDocumentRemover`. |
| `knowledge` (T01, wired in T03, T04) | `CommonKnowledgeBlock(source: EntityRef, text, updatedAt)`; `CommonKnowledgeCopy(pc: Uuid, source: EntityRef, sourceName, text, copiedAt)` | **Domain:** `KnowledgeText.sameKnowledge(a, b)` compares two Markdown texts with every token reduced to its id (pure, unit-tested). **Use cases:** `SaveBlock(source, markdown?)`: the source must exist and be an organization, a location or a class (else 400 or 404); blank means delete; it syncs mentions through `TextMentions` (field `COMMON_KNOWLEDGE`), stores the canonical text and calls `SourceReindex.reindex(source)`, all in one transaction. `GetBlock(source)`: the text and the assignees, each `UP_TO_DATE` or `OUTDATED`. `CopyToPcs(source, pcIds)`: FR-011 and FR-014 in one transaction; an unknown PC gives 404 and changes nothing; a source with no block gives 409 `no-common-knowledge`. `UpdatePcClasses(pcId)`: FR-013, through the `PcKnowledgeSources` port. `PcCommonKnowledge(pcId)`: the copies, with the current name if the source exists, and `outdated`; plus the state of every related source that has a block (`MISSING`, `OUTDATED` or `UP_TO_DATE`, from `PcKnowledgeSources`). `RemoveCopy(pcId, sourceId)`. `RewriteBlockText(source, markdown)`: for `MentionedTexts`; it does not touch `updatedAt`. **Deletion:** `SourceRemoved(source, lastName)` deletes the block and its `MENTION` links and freezes the name in the copies; `PcRemoved(pcId)` deletes its copies; `CopiesKept(source)` and `CopiesOf(pc)` count for the impact. **Ports:** `TextMentions`, `SourceReindex`, `PcKnowledgeSources(pcId) → {organizations, locations, classes}` (→ `links`), `KnowledgeDirectory` (summaries and existence through `EntityDirectory`), and its repository. |
| `organizations`, `locations` (T03) | — | Each declares `<Entity>CommonKnowledge` (`text(id)` and `emphasis(id)`), read in `toSearchDocument` as the fields `commonKnowledge` (Markdown) and `commonKnowledgeEmphasis`, in every call: the describer, create, update and text rewrite, so no write drops the block from the index. Each also declares `<Entity>Knowledge` (`copiesKept` and `sourceRemoved`), used in its deletion impact and in `Delete<Entity>`. No reindex use case is needed: `SourceReindex` uses the existing `SearchReindexer` of `apps/api`, which rebuilds a document from its describer. |
| `player-characters` (T03, T04) | `roles` (T04) | **T03:** `DeletePlayerCharacter` calls `PcKnowledge.pcRemoved(id)`, and its impact counts the copies. **T04:** `PlayerCharacter.roles`, stored in `pc_role` like `npc_role`; create and patch accept `roles`; `GET /player-characters/roles?prefix=` suggests roles through a port `CampaignRoles` wired to the union of PC and NPC roles; the search document gains `tags` (roles) and `locations` (known locations, through a port, as NPCs); renaming or moving a location reindexes the PCs that know it, as `LocationRenamedOrMoved` does for NPCs. |
| `npcs` (T04) | — | Its role suggestions use the same union (`CampaignRoles`). |
| `links` (T03, T04) | `HAS_CLASS`, PC `FREQUENTS` | **T03:** `LinkCounts` adds `roles` (`HAS_CLASS` links) for the impact; `RemoveEntityLinks` already removes every kind. **T04:** `SetClass` / `UnsetClass(character: EntityRef, classId)` and `ClassesOf(character)`; `ClassHolders(classId)` ("La tienen", FR-002); `AddPcFrequents` / `RemovePcFrequents` / `PcFrequents` (as NPCs; `FrequentsChanged` reindexes the PC); `KnowledgeSourcesOf(pcId)` (memberships, frequents and classes, for `PcKnowledgeSources`). |
| `search` (T03) | weak fields | `WEAK_FIELDS = {"text" of INFORMATION, "commonKnowledge"}` and `EMPHASIS_FIELDS = {"emphasis" → "text", "commonKnowledgeEmphasis" → "commonKnowledge"}`. A hit is weak when every matched field is weak. The partition and the store's ordering use this rule instead of `type == INFORMATION && !strong`. The behaviour of spec 007 FR-016 is unchanged. |

**Why `SourceReindex` and `MentionedTexts` dispatch in `apps/api`:** `knowledge` must reindex three owners and
import none. `MentionedTexts` (spec 007) gains one rule, checked before the type: field `COMMON_KNOWLEDGE` is read
from the block (`GetBlock`) and written with `knowledge.RewriteBlockText`, whatever the source's type. The rename
cascade and the deletion of a mentioned entity both read the text before rewriting it.

### 2.4 Composition root and REST

`apps/api` wires:

- `CharacterClassDescriber` in the entity directory;
- the ports of §2.3, with `TransactionRunner` around every multi-feature write;
- deletion: `Delete<Organization|Location|CharacterClass>` call `sourceRemoved` before deleting, and
  `DeletePlayerCharacter` calls `pcRemoved`.

Errors use the existing problem types, plus `no-common-knowledge` (409) for copying from a source with no block.
Every task that changes routes regenerates `openapi/openapi.json` and `web/src/api/schema.d.ts`.

### 2.5 HTTP contracts (JSON, camelCase; all under `/api/campaigns/{campaignId}`)

| Resource | Shape |
|----------|-------|
| Classes (T03) | `GET /character-classes` → `[{id, name}]`. `POST /character-classes {name}` → 201 `{id, name, createdAt, updatedAt}`; a duplicate gives 409 `duplicate-name`. `GET`/`PATCH {name}`/`DELETE /character-classes/{id}`. `GET /character-classes/{id}/deletion-impact` |
| Holders (T04) | `GET /character-classes/{id}/holders` → `[{id, type: PC\|NPC, name, disambiguator?}]`, alphabetical |
| Block (T03) | `GET /common-knowledge/blocks/{sourceId}` → `{source: {id, type, name}, text?, updatedAt?, assignees: [{pcId, name, state}]}`. `PUT /common-knowledge/blocks/{sourceId} {text}` returns the same shape, with the canonical text; a blank text deletes the block. An unknown source gives 404; a source of another type gives 400. |
| Copies (T03) | `POST /common-knowledge/copies {sourceId, pcIds: [..]}` → 200 with the block shape (FR-011, FR-012, FR-014) |
| PC (T03, extended by T04) | `GET /player-characters/{pcId}/common-knowledge` → `{copies: [{source: {id, type, name, exists}, text, copiedAt, outdated}], sources: [{sourceId, type, state}]}`. `sources` is empty until T04. `POST /player-characters/{pcId}/common-knowledge/classes` → the same shape (FR-013, T04). `DELETE /player-characters/{pcId}/common-knowledge/{sourceId}` → 204 |
| Roles (T04) | PC `POST`/`PATCH` accept `roles: [..]` and the PC shape returns them. `GET /player-characters/roles?prefix=` and the NPC route return the union. `GET`/`PUT`/`DELETE /{npcs\|player-characters}/{id}/classes/{classId}`; `GET` lists `[{id, name}]` |
| Known locations (T04) | `GET /player-characters/{pcId}/frequented-locations` and `PUT`/`DELETE …/frequented-locations/{locationId}`, with the paths and shapes of the NPC routes |
| Impact (T03) | The shape of spec 007 gains `links.roles` and `commonKnowledgeCopies`, which is "kept" for sources and "deleted" for a PC. A type that cannot have a count answers 0. |
| Contents (T03) | `CampaignContentsDto` gains `characterClasses` |
| Search (T03) | `types` accepts `CHARACTER_CLASS`; a hit in `commonKnowledge` gives field `commonKnowledge` and its fragment |

### 2.6 Web

| Area | Contract |
|------|----------|
| `web/src/features/character-classes/` (T05) | Page, create modal (with `DuplicateNameDialog`) and `CharacterClassSheet`: the name (autosave), the "La tienen" list, the `MentionedInBlock`, the "Eliminar" menu with `DeleteEntityDialog`, and a slot for the block that T06 fills. The navigation entry "Clases y oficios" and its route sit in the campaign shell. |
| `web/src/components/RolesInput.tsx` (T05) | It moves from `features/npcs` and gains class suggestions (type badge and "Crear clase u oficio «…»"). Class chips have a badge, come first and open the sheet. The NPC sheet and the PC "Ficha" tab both use it. |
| `web/src/features/player-characters/` (T05) | The roles field, and the tab "Ubicaciones conocidas (n)" after "Organizaciones", reusing the frequents selector pattern. |
| `web/src/components/CommonKnowledgeBlock.tsx` (T06) | The block on the organization, location and class sheets, after the description: the rich editor (`entityId` = the source), "Asignado a N PJs" / "Sin asignar" with a drop-down of PCs and their states, and the "Actualizar conocimiento común" button. The button opens `CommonKnowledgeDialog`: all PCs, check boxes unchecked, the states, the inactive mark, and the "Todos" and "Los activos" shortcuts. |
| `web/src/features/player-characters/` (T06) | Row buttons in "Organizaciones" and "Ubicaciones conocidas" (FR-012); the roles button (FR-013); `PcCommonKnowledge`, the collapsible section at the end of "Ficha" with one inner tab per copy, the "Desactualizado" mark and "Quitar" with its confirmation (FR-016, FR-017). |
| `DeleteEntityDialog` (T06) | New lines: roles of a class, and copies kept or deleted |
| Search (T06) | The type filter adds "Clase u oficio"; the badge and the field label "conocimiento común" (also in "Mencionada en") |
| i18n | Key groups `classes` (T05) and `commonKnowledge` (T06) in `web/src/i18n/es.json` |

## 3. Data model

New file `adapters/persistence-sqlite/src/main/sqldelight/migrations/6.sqm` (T01); `1.sqm`-`5.sqm` are unchanged
(NFR-003).

| Table | Columns |
|-------|---------|
| `character_class` | `id TEXT PRIMARY KEY`, `name`, `name_key`, `created_at`, `updated_at`; index on `name_key` |
| `pc_role` | `pc_id` (references `player_character`, cascades on delete), `role`, `role_key`; primary key `(pc_id, role_key)`; index on `role_key` (as `npc_role`) |
| `common_knowledge_block` | `source_id TEXT PRIMARY KEY`, `source_type`, `text`, `updated_at` |
| `common_knowledge_copy` | `pc_id`, `source_id`, `source_type`, `source_name`, `text`, `copied_at`; primary key `(pc_id, source_id)`; index on `source_id` |

- `HAS_CLASS` and PC `FREQUENTS` are rows of `link`, with no schema change.
- Copies do not reference the source by foreign key: they outlive it (FR-016).
- `source_name` is written at each copy and frozen by `SourceRemoved`.
- T01 writes the repositories with their SQL in new `characterClass.sq` and `commonKnowledge.sq` files. The
  `pc_role` queries go in `playerCharacter.sq`.

## 4. Test strategy

As in plan 007 §4, with tag `@spec-008`:

- T02 writes every scenario of spec §6 with tags `@spec-008 @FR-nnn @Tnn @pending` plus `@api` or `@ui`;
- an implementation task removes `@pending` only from its own scenarios, once they pass;
- at `build-done` no `@pending` remains.

| Level | Additions in this spec |
|-------|------------------------|
| Unit | `KnowledgeText.sameKnowledge` (renamed token, changed text, a token whose entity was deleted); `SaveBlock` (blank deletes, mentions synced, reindex called); `CopyToPcs` (replace, up to date unchanged, unknown PC, no block); `PcCommonKnowledge` (current name, frozen name, outdated, source states); `SourceRemoved`, `PcRemoved`; the class use cases; the weak-field rule (information items as in spec 007, blocks, emphasis); `SetClass`, `ClassHolders`, PC frequents |
| Persistence integration | Migration 5 → 6 keeps every entity type and link kind (NFR-003); the class, block, copy and `pc_role` repositories |
| Web unit (Vitest) | `RolesInput` with classes (suggest, create, chip order, removal); `CommonKnowledgeBlock` and its dialog (shortcuts, states); the row buttons' three states; `PcCommonKnowledge` (folded, tabs, frozen name, "Quitar"); the new `DeleteEntityDialog` lines |
| Performance (NFR-004) | `SearchPerformanceTest` adds classes, blocks and copies. It measures copying one block to 50 PCs and reading a PC with 30 copies (T03) |
| Acceptance `@api`, E2E `@ui` | The scenarios of spec §6. Every e2e test creates its own campaign. |
| Architecture | NFR-001: the two new modules are scanned; `knowledge` imports no feature |

T01 runs `scripts/test.sh e2e`, because it changes persistence. T07 adds no scenario: its evidence is its report
(NFR-007).

## 5. Risks and mitigations

| Risk | Mitigation |
|------|------------|
| A rename of a mentioned entity marks every copy outdated | `sameKnowledge` compares texts with tokens reduced to ids, with a unit test and an `@api` check inside the FR-015 scenarios |
| Deleting a mentioned entity turns the block's token into text, so copies show as outdated | Accepted: the source's text did change. It is recorded as an assumption (§8); the copy still shows the name as text (FR-018) |
| Changing the weak rule breaks the information ordering of spec 007 | T03 keeps the spec 007 FR-016 scenarios and unit tests unchanged and passing, and adds the block cases |
| Two new modules and three wiring tasks touch `Composition.kt`, routes and the contract | T03 and T04 run in sequence; the orchestrator regenerates the contract after each merge |
| Moving `RolesInput` breaks the NPC sheet | T05 moves it with its tests; the NPC sheet tests keep passing |
| The PC sheet grows (roles, a new tab, buttons, a section) and T05 and T06 both edit it | T06 starts after T05 is merged; the section is its own component |
| T07 changes web test settings that T05 and T06 rely on | T07 runs last |

## 6. Out of scope (technical)

- No reindex job for existing documents: no existing organization or location has a block, and no existing PC has
  roles or known locations.
- No generic "roles" entity: free roles stay strings, as in spec 004.
- No change to CI, `scripts/`, hooks or the convention plugins. If T07 finds that a change there is needed, it
  reports it and does not make it.

## 7. Task breakdown guidance

- **Order:**
  - T01 first, with T02 in parallel from the start;
  - T03 after T01 and T02;
  - T04 after T03;
  - T05 after T04: the web client is typed from `web/src/api/schema.d.ts`, so T05 needs the regenerated routes of
    T03 and T04 (second reading, 2026-12-06: the earlier T04 ∥ T05 split did not hold);
  - T06 after T05;
  - T07 last.

  At most two Gradle-heavy agents at the same time.
- **Shared files:**
  - `core/**`, `6.sqm`, `settings.gradle.kts` and the module build files only in T01;
  - `Composition.kt`, the routes and the contract: T03, then T04;
  - `es.json`, `web/src/components/` and the PC sheet: T05, then T06.
- **Briefs:** from `docs/templates/agent-brief.md`, with the Bash-write rule and the known failures (the Vitest
  timeouts of review 007 F3: rerun once before reporting a failure).
- **The orchestrator does itself:**
  - contract regeneration and merge conflicts;
  - leftover `@pending` scenarios;
  - status updates and fixes of up to ~50 lines (regression test first);
  - the glossary and `modules.md` updates of spec §2 (Docs).
- **After each merge:** `scripts/test.sh` and the task's level. `acceptance` after every backend merge; `e2e`
  after each web merge and before `build-done`.
- **Before the review:** the owner's manual test of every FR (NFR-010). The orchestrator writes the script of
  steps per FR after T06, and records the result in the spec.
- **Checkpoints:**
  - `plan-approved` before T01;
  - `build-done` after T07, the manual test and the `@pending` check;
  - `review-passed` after the reviewer's verdict;
  - `merged` after the owner merges.
- **Size:** 7 tasks, spec of size L.

## 8. Agent-introduced assumptions

- `features/knowledge` holds only blocks and copies in this spec; revelations and the journal come in M1b.
- Blocks are read and written through one cross-type route, `/common-knowledge/blocks/{sourceId}`, instead of
  three routes, as `/entities/{id}/mentioned-in` did in spec 007.
- The block text is indexed in its source's search document (fields `commonKnowledge` and
  `commonKnowledgeEmphasis`), not as a document of its own.
- "Outdated" compares texts with mention tokens reduced to their ids, so renaming a mentioned entity does not
  mark copies outdated.
- **New:** deleting an entity mentioned in a block turns the token into text and marks the copies of that block as
  outdated.
- **New:** the free-role suggestions of PCs and NPCs both come from the roles of PCs and NPCs together.
- **New:** the PC's search document also includes its roles (`tags`), as the NPC's.
- **New:** copying from a source with no block answers 409 `no-common-knowledge`; the web never offers it.
- The impact keeps one shape for all types, now with `links.roles` and `commonKnowledgeCopies`.
- The weak-field rule replaces the information-only rule of spec 007 FR-016 without changing its behaviour.
