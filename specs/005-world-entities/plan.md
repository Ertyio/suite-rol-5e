---
spec: "005"
status: approved         # draft | approved | superseded
---

# Plan — Spec 005 World entities

> The HOW. The spec is the WHAT. If writing this plan reveals a gap in the spec,
> fix the spec first.

## 1. Approach

Same layering as spec 004 (plan 004 §1-§2), with **fewer, larger tasks**: sub-agents start cold and read
several documents, so each task is a whole vertical piece. Small fixes, contract regeneration after merges
and documentation touches are done by the orchestrator (owner's guidance, 2026-12-05).

1. **T01 Foundation:**
   - `core/entity-graph` changes, with `Visibility` withdrawn;
   - the two new modules registered;
   - **one** migration `3.sqm` with every schema change of this spec;
   - `links` adapted to links without visibility.
2. **T02 Scenarios** (test-writer), in parallel from the start, tagged `@pending` as in spec 004.
3. Two backend tasks in parallel:
   - **T03** player characters and organizations;
   - **T04** NPC dimensions, secret parts and search.
4. **T05 Relations backend:**
   - attitudes, memberships, "opera en" and highlights;
   - NPCs and PCs found by their organizations;
   - the search performance test.
5. **T06 Web**: NPC dimensions, attitude block, secret part, search overlay.
6. **T07 Web**: PCs and organizations sections, the PC sheet with tabs and highlights, membership and "opera
   en" selectors on every sheet, and the journey.

No new dependency is expected. The backend uses what spec 004 uses. The web uses Mantine `Tabs`,
`Accordion`, `SegmentedControl`/`Chip`, `Checkbox`, `TagsInput` and `Combobox`. A task that still needs a
dependency stops and reports it (ADR-0008).

## 2. Components and contracts

### 2.1 Gradle modules

| Module | Plugin | Depends on | Packages |
|--------|--------|------------|----------|
| `features/player-characters` | `suite.kotlin-domain` | `core/*` | `features.playercharacters.domain`, `….application` |
| `features/organizations` | `suite.kotlin-domain` | `core/*` | `features.organizations.domain`, `….application` |

T01 adds both to `settings.gradle.kts` and adds them as project dependencies to the build files of
`adapters/persistence-sqlite`, `adapters/rest` and `apps/api`. No later task edits build files.

### 2.2 `core/entity-graph` (T01, NFR-002)

| Declaration | Change |
|-------------|--------|
| `EntityType` | adds `PC`, `ORGANIZATION` |
| `LinkKind` | `sourceTypes: Set<EntityType>`, `targetType: EntityType`: `FREQUENTS` ({NPC} → LOCATION), `MEMBER_OF` ({NPC, PC} → ORGANIZATION), `OPERATES_IN` ({ORGANIZATION} → LOCATION), `ATTITUDE_TOWARDS` ({NPC} → PC); `admits(source, target)` |
| `Visibility` | removed (ADR-0015) |
| `EntitySummary` | adds `inactive: Boolean = false`, set only for inactive PCs (FR-005) |
| `SearchDocument`, `SearchField` | unchanged; `secret = true` fields are now indexed (T04) |

`MODULE.md` and the `.api` dump are updated. `core/**` is allowed only in T01.

### 2.3 Features

| Feature | Owns | Ports and use cases |
|---------|------|---------------------|
| `player-characters` (T03) | PC: name, disambiguator, player, description, bonds, active | `PcRepository`, `PcSearchIndexer` (→ `search`). Create (active), get, list (alphabetical; the web groups by `active`), update (merge semantics, incl. `active`), duplicate-name rule. `PcDescriber`: summary with `inactive`; search fields `name`, `disambiguator`, `player`, `description`, `bonds`, plus `organizations` from T05. |
| `organizations` (T03) | organization: name, disambiguator, description, type tags, secret | `OrganizationRepository`, `OrganizationSearchIndexer`. Create, get, list, update, type suggestions (≤ 20, as roles), duplicate-name rule. `OrganizationDescriber`: `name`, `disambiguator`, `description`, `tags`, `secret` (secret). T05 adds the port `OrganizationRenamed`, which reindexes the members on a rename or disambiguator change. |
| `npcs` (T04) | adds party stance, narrative status, secret | List filters `partyStance` / `narrativeStatus` (a value or `NONE`). `NpcDescriber` adds `secret`; T05 adds `organizations`, through the port `MemberOrganizationNames` (→ `links` + `organizations`). |
| `locations` (T04) | adds secret | `LocationDescriber` adds `secret`. |
| `search` (T04) | indexes secret fields | `IndexDocument` keeps blank-field skipping, but indexes `secret` fields (field key `secret`). `SearchEntities(query, types: Set<EntityType>, limit = 50)` filters by type before the limit, also for approximate matches. A `secret` row is never a name-group row. |
| `links` (T01, T05) | every link and its highlights | T01: `Link` without visibility, with `attitude?` and `note?`. T05: the use cases of §2.5 through `EntityDirectory`, `LocationTree`, the new `OrganizationDetails` (→ `organizations`: types and short description) and the new `MembershipChanged` (→ reindex the member, like `FrequentsChanged`). |

**Highlights live in `links`** (`link_highlight`, §3): a highlight is a relation marked from one of its ends,
so deleting a link deletes its highlights in the same transaction, and no other feature has to follow link
deletions. Only a PC can hold a highlight in this spec.

### 2.4 Composition root and REST

As in spec 004 (plan 004 §2.5):
- each feature has its own routes file and a `CampaignServices` accessor;
- `apps/api` builds repositories and use cases per request;
- errors use the existing problem types; `duplicate-name` covers PCs and organizations.

Every task that changes routes regenerates `openapi/openapi.json` and `web/src/api/schema.d.ts`. When two
tasks merge with conflicting regenerated files, the orchestrator regenerates them.

### 2.5 HTTP contracts (JSON, camelCase; all under `/api/campaigns/{campaignId}`)

| Resource | Shape |
|----------|-------|
| `PlayerCharacter` | `{id, name, disambiguator?, player?, description?, bonds?, active}`; list `GET /player-characters` → `[{id, name, disambiguator?, player?, active}]` sorted by name |
| PC create / update | `POST {name, disambiguator?, player?, description?, bonds?}` → 201 (`active: true`); `PATCH` same fields plus `active`, absent = unchanged, `null` = clear |
| `Organization` | `{id, name, disambiguator?, description?, types: [string], secret?}`; list → `[EntityRef]` sorted; `POST` / `PATCH` as NPCs; `GET organization-types?prefix=` → `[string]` |
| `Npc` (changed) | adds `partyStance?` (`UNKNOWN`, `ALLY`, `COMPANION`, `FORMER_COMPANION`, `ENEMY`), `narrativeStatus?` (`ALIVE`, `WOUNDED`, `MISSING`, `DEAD`), `secret?`; `GET /npcs?partyStance=&narrativeStatus=` (each a value or `NONE`, absent = all) → `[{id, name, disambiguator?, partyStance?, narrativeStatus?}]` |
| `Location` (changed) | adds `secret?` |
| Attitudes | `PUT /npcs/{npcId}/attitudes/{pcId}` `{value: TRUSTS\|NEUTRAL\|DISTRUSTS\|HOSTILE, note?}` → 200 `{linkId, pc: EntityRef+inactive, value, note?}`; `DELETE` → 204; `GET /npcs/{npcId}/attitudes` → `[{linkId, pc, value, note?}]`; `GET /player-characters/{pcId}/attitudes` → `[{linkId, npc: EntityRef, value, note?, highlighted}]` by NPC name. `note` without `value` → 400. |
| Members | `PUT` / `DELETE /organizations/{organizationId}/members/{memberId}` → 204 (the member's type is resolved: NPC or PC; another type or unknown id → 404); `GET /organizations/{organizationId}/members` → `[{linkId, member: {type, id, name, disambiguator?, inactive}}]` NPCs first, then active PCs, then inactive PCs, each by name; `GET /npcs/{npcId}/organizations` → `[{linkId, organization: EntityRef}]`; `GET /player-characters/{pcId}/organizations` → `[{linkId, organization: EntityRef, types, description?, highlighted}]` |
| Operates in | `PUT` / `DELETE /organizations/{organizationId}/locations/{locationId}` → 204; `GET /organizations/{organizationId}/locations` → `[{linkId, location: EntityRef, path: [EntityRef]}]`; `GET /locations/{locationId}/organizations?includeContained=false` → `[{linkId, organization: EntityRef, location: EntityRef, relativePath: [EntityRef]}]` |
| Highlights | `PUT` / `DELETE /player-characters/{pcId}/highlights/{linkId}` → 204; a link that does not have the PC as an end → 404. The "Destacadas" tab is built from the `highlighted` flags of the PC's attitudes and organizations. |
| Search (changed) | `GET search?q=&type=NPC&type=PC…` (repeated, absent = all); result `type` adds `PC`, `ORGANIZATION`; `matchedField` adds `player`, `bonds`, `secret`, `organizations` |

Removing a link that does not exist answers 204, as in spec 004.

Campaign counts (FR-026): `GET /api/campaigns/{campaignId}` → `contents` gains `pcs` and `organizations`
(integers, next to `npcs` and `locations`). `CampaignContents.counts` in `apps/api` adds `EntityType.PC` and
`EntityType.ORGANIZATION` from the new repositories' `count()`; `core/campaign` does not change (T03).

### 2.6 Web

| Area | Contract |
|------|----------|
| Routes and shell | `/campaigns/$campaignId/player-characters/$pcId?`, `/campaigns/$campaignId/organizations/$organizationId?`; side bar "PJs", "PNJs", "Ubicaciones", "Organizaciones" |
| Shared components (`web/src/components/`, where `LocationSelect` already lives) | `SecretPart` (folded block, lock, own colours; FR-018); `EntitySelect` (generalizes `LocationSelect`: searchable, omits linked refs, marks inactive PCs); `RelationItem` (collapsible with a header, a star toggle and a body; FR-024, FR-025); `InactiveMark` |
| `npcs` (T06) | stance and status selectors, list badges and filters, the attitude block (rows from the PC list plus the NPC's attitudes), `SecretPart`; in T07 the "Organizaciones" block |
| `locations` (T06, T07) | `SecretPart` (T06); organizations block with "Incluir las ubicaciones contenidas" (T07) |
| `search` (T06) | type filter buttons, kept while the overlay is open; badges "PJ" and "Organización"; secret fragments in the `SecretPart` style; inactive PCs marked from the PC list query |
| `player-characters` (T07) | section with actives and a folded "Inactivos" group; sheet header always visible; tabs "Destacadas" (default, opens on "Ficha" right after creation), "Ficha", "PNJs (n)", "Organizaciones (n)" |
| `organizations` (T07) | section, sheet with type tags, members, "opera en" and `SecretPart` |
| i18n | one key group per feature in `web/src/i18n/es.json` |

## 3. Data model

`adapters/persistence-sqlite`, new `src/main/sqldelight/migrations/3.sqm` (T01). `1.sqm` and `2.sqm` are
unchanged (NFR-003).

| Change | Detail |
|--------|--------|
| `npc` | `ALTER TABLE ADD COLUMN` `party_stance`, `narrative_status`, `secret` (all nullable `TEXT`) |
| `location` | `ADD COLUMN secret` |
| `player_character` | `id` PK, `name`, `name_key`, `disambiguator?`, `disambiguator_key?`, `player?`, `description?`, `bonds?`, `active` INTEGER NOT NULL DEFAULT 1, `created_at`, `updated_at`; index `name_key` |
| `organization` | `id` PK, `name`, `name_key`, `disambiguator?`, `disambiguator_key?`, `description?`, `secret?`, `created_at`, `updated_at`; index `name_key` |
| `organization_type` | `organization_id` → `organization`, `type`, `type_key`; PK (`organization_id`, `type_key`) |
| `link` | **recreated** without `visibility` and `visibility_characters`, with `attitude?` and `note?`. The steps: create `link_new`, copy the rows, drop `link`, rename, recreate the indexes. The default SQLDelight dialect does not parse `DROP COLUMN`; recreating the table needs no dialect change and no dependency. Indexes: unique (`source_id`, `target_id`) per kind for `FREQUENTS`, `MEMBER_OF`, `OPERATES_IN` and `ATTITUDE_TOWARDS`; `target_id`; `source_id`. |
| `link_highlight` | `link_id`, `holder_id`, `created_at` INTEGER; PK (`link_id`, `holder_id`); index `holder_id`. The repository deletes the highlights of a link in the same transaction as the link. |

Search: the query adds `entity_type IN (…)` when a type filter is given, in the exact and in the approximate
step, before the limit. Secret rows use the field key `secret`.

## 4. Test strategy

As in plan 004 §4, with tag `@spec-005`:
- T02 writes every scenario of spec §6 with tags `@spec-005 @FR-nnn @Tnn @pending` plus `@api` or `@ui`;
- an implementation task removes `@pending` only from its own scenarios, once they pass;
- at `build-done` no `@pending` remains.

| Level | Additions in this spec |
|-------|------------------------|
| Unit | `LinkKind.admits`; PC and organization rules; attitude and membership rules; highlight ownership; search type filter and secret rows |
| Persistence integration | migration 2 → 3 keeps NPCs, locations and `FREQUENTS` links (NFR-003); link recreation; highlight deletion with its link; repositories of the new tables |
| Performance (NFR-004) | `apps/api` test through the real composition: seeds 500 entities of each type with links, warms up, then checks the median of 10 runs of each fixed query < 300 ms (T05) |
| Acceptance `@api`, E2E `@ui` | the scenarios of spec §6; Playwright tests cite their scenario; every e2e test creates its own campaign |
| Architecture | NFR-001 over the two new modules (existing rules already scan `features/*`) |

## 5. Risks and mitigations

| Risk | Mitigation |
|------|------------|
| Changing `LinkKind` to `sourceTypes` breaks the `FREQUENTS` code of spec 004 | T01 updates every use and keeps the spec 004 scenarios green |
| The link table recreation loses rows or indexes | The NFR-003 migration test checks rows, columns and the unique `FREQUENTS` index |
| T03 and T04 both change `apps/api` wiring, `CampaignServices` and the regenerated contract | Each adds only its own accessors; the orchestrator resolves conflicts and regenerates the contract after the second merge |
| The performance test is slow or unstable in CI | Seeding in one transaction, warm-up, median of 10; if CI still misses the target, the orchestrator reports it to the owner instead of relaxing the test |
| The PC sheet tabs and collapsibles grow complex | Built from Mantine `Tabs` and `Accordion` with the shared `RelationItem`; behaviour pinned by FR-024 and FR-025 scenarios |
| Web features importing each other | Shared presentational pieces live only in `web/src/components/` (existing pattern); feature logic stays in its feature |

## 6. Out of scope (technical)

- No search index rebuild, no export/import members on `EntityDescriber`, no deletion of PCs or
  organizations, no new runtime or development dependency, no SQLDelight dialect change.
- No change to CI, `scripts/`, hooks or the convention plugins.

## 7. Task breakdown guidance

- **Order:**
  - T01 first; T02 from the start, in parallel;
  - T03 ∥ T04 after T01 and T02 (they remove `@pending` from their scenarios);
  - T05 after T03 and T04;
  - T06 after T04 and T05 (the attitude block needs T05);
  - T07 after T05 and T06.

  At most two Gradle-heavy agents at the same time.
- **Shared files:**
  - `settings.gradle.kts`, the build files, `core/**` and `3.sqm` only in T01;
  - `CampaignServices` gains one accessor per feature (T03 two, T05 the link ones);
  - `es.json`, the router and `web/src/components/` are edited by T06, then T07, in sequence.
- **The orchestrator does itself:**
  - contract regeneration and wiring conflicts after merges;
  - enabling a few leftover `@pending` scenarios;
  - story and spec status updates, the changelog and any fix of up to ~50 lines (regression test first).
- **After each merge:** `scripts/test.sh` and the task's level. `acceptance` after every backend merge;
  `e2e` after each web merge and before `build-done`.
- **Checkpoints:**
  - `plan-approved` before T01;
  - `build-done` after T07 and the `@pending` check;
  - `review-passed` after the reviewer's verdict;
  - `merged` after the owner merges the pull request.
- **Size:** 7 tasks for an L spec (spec 004 had 14). This is input for the recalibration after this spec.

## 8. Agent-introduced assumptions

- Highlights are stored by `links` (`link_highlight`), not by `player-characters`, so they disappear with
  their link without extra ports (FR-025).
- `EntitySummary` gains `inactive` in `core/entity-graph`, so every list built from summaries can mark
  inactive PCs (FR-005).
- `LinkKind` admits several source types (`MEMBER_OF` from an NPC or a PC).
- The link table is recreated instead of using `DROP COLUMN`, to keep SQLDelight's default dialect.
- The "Destacadas" tab is built from `highlighted` flags in the PC's attitude and organization lists, so the
  spec's `GET …/highlights` route is not needed (spec §2 table updated).
- The search marks inactive PCs from the web's PC list, without an index change.
- `OrganizationDetails` lets `links` return an organization's types and short description for the PC
  sheet's collapsibles.
- The performance test lives in `apps/api` and runs in the normal test suite.
- Shared web components go to the existing `web/src/components/` folder.
- FR-026 (added 2026-12-05): the counts come from `count()` queries in the new `.sq` files, wired in
  `apps/api`; no `core/campaign` change.
