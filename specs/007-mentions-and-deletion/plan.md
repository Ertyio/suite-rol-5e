---
spec: "007"
status: approved         # draft | approved | superseded
---

# Plan — Spec 007 Mentions and deletion

> The HOW. The spec is the WHAT. If writing this plan reveals a gap in the spec,
> fix the spec first.

## 1. Approach

Same layering as specs 005 and 006, with few, large tasks. Small fixes, contract regeneration after merges and
documentation touches are done by the orchestrator.

**Key idea: the backend keeps every stored token canonical.** Saving a long text goes through one use case of
`links` (`SyncMentions`). It parses the tokens, resolves each id in the campaign, and rewrites the token with the
entity's current name. A token whose entity is missing becomes its name as plain text (FR-003, NFR-007). It
stores one `MENTION` link per target and field (FR-004) and returns the canonical text, which the owner feature
stores and indexes. Renaming an entity rewrites the tokens that point to it, and deleting it turns them into
plain text (FR-010, FR-012). Both go through `links` and a port back to the owners of the texts. So:

- the stored text always holds the current name: the web shows the token's name without a lookup (FR-003);
- the plain-text index contains the current name (FR-009);
- the "last name" of FR-012 is simply the token's name at deletion time.

1. **T01 Foundation:**
   - the `core/entity-graph` changes (§2.2) and migration `5.sqm` (§3);
   - in `features/links`, the token codec, `SyncMentions`, the rewriting of mentions on rename and on removal, and
     the removal of every link of an entity, all behind ports that nobody wires yet;
   - the plain-text converter learns tokens (§2.4).
2. **T02 Scenarios** (test-writer), in parallel from the start, tagged `@pending`.
3. **T03 Mentions backend:**
   - the five owners of long texts sync their mentions on save, report renames, and rewrite a text on request;
   - the "Mencionada en" read, the view's entity filter with mentions, and the name-only search mode for
     suggestions;
   - the performance test grows with mentions and renames.
4. **T04 Deletion backend:**
   - deleting NPCs, PCs, locations (both modes for contained ones) and organizations;
   - the deletion impact of the five types; information deletion through the same path;
   - the reindexing of dependent documents, and the performance test of deletion.
5. **T05 Web mentions:**
   - the mention extension in the rich editor (suggestions, Markdown round trip of the token, opening a sheet);
   - the "Mencionada en" block and tab with "Vincular".
6. **T06 Web deletion:**
   - "Eliminar" on the four sheets, with the impact dialog and the location choice;
   - the information dialog uses the impact; the journey.

**New dependencies** (NFR-008). Both ship with the app, and both licences are already allowed by
`web/licences.config.json`:

| Dependency | Version | Licence | Where | Task |
|------------|---------|---------|-------|------|
| `@tiptap/extension-mention` | 3.35.1 (same as the other TipTap packages) | MIT | `web` | T05 |
| `@tiptap/suggestion` | 3.35.1 | MIT | `web` (peer of the mention extension; its peer `@floating-ui/dom` is MIT) | T05 |

A task that needs any other dependency stops and reports it.

## 2. Components and contracts

### 2.1 Gradle modules

No new modules. No task edits a build file, except the module dependencies that §2.5 requires in `apps/api`,
if any.

### 2.2 `core/entity-graph` (T01, NFR-002)

| Declaration | Change |
|-------------|--------|
| `LinkKind` | adds `MENTION(all five types, all five types)` |
| `EntitySummary` | adds `updatedAt: Instant? = null`; the five describers fill it in T03 (the order of "Mencionada en", FR-006) |
| `MentionField` (new enum) | `DESCRIPTION`, `SECRET`, `BONDS`, `TEXT`: the long texts that can hold mentions, with their stored value (`description`, `secret`, `bonds`, `text`) |

`MODULE.md` and the `.api` dump are updated. `core/**` is allowed only in T01.

### 2.3 Features

| Feature | Owns / changes | Ports and use cases |
|---------|----------------|---------------------|
| `links` (T01) | `MENTION` links with their `field` | **Domain:** `MentionTokens`: it parses `@[Name](entity:<uuid>)` (a name with escaped `[`, `]` and `\`), and it renders and rewrites tokens; pure functions, unit-tested. **Use cases:** `SyncMentions(source: EntityRef, field: MentionField, markdown: String?): String?` (canonicalises the tokens through `EntityDirectory`, turns a token that points to `source` itself into plain text, replaces the source's links for that field, and returns the text); `MentionsRenamed(target)` (rewrites the token names in every text that mentions it); `RemoveEntityLinks(target)` (turns its mentions into text, then deletes every link from or to it, with their highlights, and the `MENTION` links of its own texts; it calls `FrequentsChanged` and `MembershipChanged` for the other ends); `MentionedIn(target)` (the sources and fields that mention it, without the items that also have an `ABOUT` link to it); `LinkCounts(target)` (counts by kind, plus the texts that mention it, for the impact). **New port** `MentionedTexts` (→ `apps/api`): `read(source, field): String?` and `write(source, field, markdown)`. |
| `npcs`, `locations`, `organizations`, `player-characters`, `information` (T03) | — | **Each declares its own** `TextMentions` port (`sync(source, field, markdown): String?` → `SyncMentions`) and calls it in create and update, inside the transaction and before indexing. They store the returned text. Each declares an `EntityRenamed` port (→ `MentionsRenamed`), called when the name or the disambiguator changes. For information, the call happens when the display name changes. `locations` and `organizations` add this call to their existing rename callbacks. Each adds `RewriteText(id, field, markdown)`: it stores the text without touching `updatedAt` (FR-013) and reindexes. In `information`, when the rewrite changes an untitled item's display name, `RewriteText` calls `EntityRenamed` too, so the change cascades; `MentionsRenamed` keeps a set of visited targets per operation and stops when a name does not change. Each describer fills `updatedAt`. |
| the same five (T04) | — | `Delete<Entity>` use cases in one transaction: `RemoveEntityLinks` through a port, then the delete itself and the removal of the search document. `locations` gets `DeleteLocation(id, contained: DELETE \| MOVE_UP)`. `MOVE_UP` sets the parent of the direct children and calls `LocationRenamedOrMoved` for each. `DELETE` removes the descendants deepest first, each one as above. Each feature gets an `<Entity>DeletionImpact` read: `LinkCounts`, plus the contained count and the summed counts for locations. `information.DeleteInfoItem` keeps its contract and now calls `RemoveEntityLinks`. |
| `search` (T03) | name-only mode | `Search(query, types, namesOnly = false, exclude: Uuid? = null, limit = 50)`. `namesOnly` matches only the name group (name and disambiguator), with the same prefix, accent and approximate rules (FR-001). An untitled item has no name row, so it is never suggested. |

**Why `MentionedTexts` dispatches in `apps/api`:** `links` must rewrite texts owned by five features and import
none of them. `apps/api` implements the port with a map `EntityType → RewriteText / read`, the same way it
registers describers.

### 2.4 Plain text (T01, `adapters/markdown`)

`MarkdownPlainText` renders a link whose destination starts with `entity:` as its text alone, and drops the `@`
just before it. So `@[Elira](entity:…) prometió` gives `Elira prometió` (FR-009). Unit tests cover a token, a
token with an escaped `]`, and an ordinary link next to a token.

### 2.5 Composition root and REST

`apps/api` wires:

- `TextMentions`, `EntityRenamed` and the removal ports of the five features to the `links` use cases;
- `MentionedTexts` to the five `RewriteText` use cases and repositories;
- `EntityDirectory` as before.

Errors use the existing problem types. Every task that changes routes regenerates `openapi/openapi.json` and
`web/src/api/schema.d.ts`.

### 2.6 HTTP contracts (JSON, camelCase; all under `/api/campaigns/{campaignId}`)

| Resource | Shape |
|----------|-------|
| Long texts (changed, T03) | The `PATCH` and `POST` responses of the five resources return the **canonical** text, which may differ from the text sent (current names, and missing targets turned into text) |
| Suggestions (T03) | `GET /search?q=&match=names&exclude=<id>&limit=8`. `match` is `all` by default, and `limit` is 1-50 (default 50). The results are the existing search results. |
| Mentioned in (T03) | `GET /entities/{entityId}/mentioned-in` → `[{source: {id, type, name, disambiguator?, draft, rumor}, field, updatedAt}]`, newest first; an unknown entity → 404 |
| Entity by id (orchestrator, after T05) | `GET /entities/{entityId}` → `{type, id, name, disambiguator?, draft, rumor}`; unknown → 404. The web opens a mention's sheet with it (FR-003) |
| View filter (T03, changed by T07) | `GET /information?entityId=` returns only the items linked to the entity, as in spec 006 (FR-008 as amended on 2026-12-06) |
| Impact (T04) | `GET /npcs/{id}/deletion-impact`, and the same for `player-characters`, `organizations` and `information`. Also `GET /locations/{id}/deletion-impact?contained=delete\|moveUp`. Each answers `{name, links: {memberships, attitudes, frequents, operatesIn, about, highlights}, mentionedIn, contained}`; `contained` is set only for locations. |
| Delete (T04) | `DELETE /npcs/{id}`, `/player-characters/{id}`, `/organizations/{id}` → 204. `DELETE /locations/{id}?contained=delete\|moveUp` → 204; `contained` is required when it has children (400 otherwise). Unknown → 404. `DELETE /information/{id}` is unchanged. |

### 2.7 Web

| Area | Contract |
|------|----------|
| `web/src/components/richTextExtensions.ts` and `RichTextEditor.tsx` (T05) | A `Mention` node (`@tiptap/extension-mention`) with attributes `id` and `label`. Its Markdown tokenizer parses `@[label](entity:id)` and the serializer writes it back, with `[`, `]` and `\` escaped. It renders as a link with the label as text (never HTML) and opens the sheet with the same navigation as `EntitySelect` results. The suggestion uses `@tiptap/suggestion` with the endpoint of §2.6, `exclude` = the sheet being edited, and debounce. Its list shows type badge, name, disambiguator and marks, and says "Sin resultados" when empty. The editor takes a new prop `entityId` for `exclude`. When a save returns a canonical text that differs, the editor replaces its content only if it is not focused. |
| `web/src/components/MentionedInBlock.tsx` (T05) | FR-006/FR-007: the block (hidden when empty) after `InformationBlock` on three sheets, and the PC tab "Mencionada en (n)" after "Información". Information rows show "Vincular" (the existing `PUT …/about`). |
| Sheets (T06) | A "Eliminar" item in the menu of the NPC, PC, location and organization sheets opens `DeleteEntityDialog`. |
| `web/src/components/DeleteEntityDialog.tsx` (T06) | It loads the impact. It lists the non-zero counts, "mencionada en N textos", the plain-text note and "No se puede deshacer". For a location with children it shows two buttons, "Subirlas un nivel" (primary) and "Eliminar también las N contenidas" (red), and reloads the impact for the chosen mode. On success it closes the sheet and invalidates the world queries. The information sheet reuses it in place of its current confirmation. |
| i18n | Key groups `mentions` and `deletion` in `web/src/i18n/es.json` |

## 3. Data model

New file `adapters/persistence-sqlite/src/main/sqldelight/migrations/5.sqm` (T01); `1.sqm`-`4.sqm` are unchanged
(NFR-003).

| Change | Detail |
|--------|--------|
| `link.field` | `ALTER TABLE link ADD COLUMN field TEXT`: set only for `MENTION` |
| `link_mention_unique` | `CREATE UNIQUE INDEX … ON link(source_id, field, target_id) WHERE kind = 'MENTION'` |

`link_source_id` and `link_target_id` already exist (migration 3). The link repository gains: replace the
`MENTION` links of one source and field; links to or from one entity, of any kind; and delete them all, with
their highlights.

## 4. Test strategy

As in plan 006 §4, with tag `@spec-007`:

- T02 writes every scenario of spec §6 with tags `@spec-007 @FR-nnn @Tnn @pending` plus `@api` or `@ui`;
- an implementation task removes `@pending` only from its own scenarios, once they pass. The feature files of each
  task are in its Allowed files;
- at `build-done` no `@pending` remains.

| Level | Additions in this spec |
|-------|------------------------|
| Unit | `MentionTokens` (parse, escape, rewrite, malformed tokens left as text); `SyncMentions` (canonical names, a missing target becomes text, one link per target and field, removal); `MentionsRenamed`; `RemoveEntityLinks` (all kinds, highlights, callbacks); `LinkCounts`; the plain-text tokens; each owner's sync on save and its rename call, with fake ports; `DeleteLocation` in both modes |
| Persistence integration | Migration 4 → 5 keeps every entity type and link kind (NFR-003); the `MENTION` unique index; replacing the links of one field; deleting every link of an entity |
| Web unit (Vitest) | Token round trip (a label with `]`, `\`, HTML; a token in a list and in bold text); suggestion keyboard (arrows, Enter, Escape) and "Sin resultados"; a label shown as text (NFR-007); `MentionedInBlock` and "Vincular"; `DeleteEntityDialog` counts and the location modes |
| Performance (NFR-004) | `SearchPerformanceTest` adds mentions to the seeded texts and measures a name-only query and the view filtered by an entity (T03). It also renames an entity mentioned in 200 texts (T03) and deletes one with 200 mentions and 50 links (T04). Medians are printed. |
| Acceptance `@api`, E2E `@ui` | The scenarios of spec §6. Every e2e test creates its own campaign. |
| Architecture | NFR-001: the existing rules already scan every feature; T01 checks that no feature imports `links` |

T01 runs `scripts/test.sh e2e`, because it changes persistence.

## 5. Risks and mitigations

| Risk | Mitigation |
|------|------------|
| `@tiptap/markdown` (on `marked`) has no tokenizer for `@[…](entity:…)`, so a token would be parsed as an ordinary link | T05 starts with round-trip tests. It adds a custom inline tokenizer, which takes priority over links, and a serializer for the `Mention` node. A token must never reach the generic `Link` (its `entity:` protocol is not allowed and would be dropped as text). |
| The canonical text returned after a save replaces what the game master is typing | The web replaces the content only when the field is not focused and the text differs. Otherwise the next save sends the stale name, and the backend canonicalises it again. |
| Rewriting texts on rename or deletion is slow with many mentions | One `MENTION` query by target, one read and write per source text, all in one transaction. NFR-004 measures 200 texts. |
| Five features change in T03 and again in T04, and both touch `apps/api` and the contract | T03 and T04 run in sequence. The orchestrator regenerates the contract after each merge. |
| Deleting a location with `DELETE` deep trees | Deepest first, each one through the same removal, inside one transaction. A unit test covers three levels. |
| T05 and T06 both edit sheets and `es.json` | T06 starts after T05 is merged |

### 2.8 Amendment of 2026-12-06 (T07)

| Area | Change |
|------|--------|
| `features/information` | The `entityId` filter goes back to `ABOUT` links only; the mention lookup it used (`MentionSources` port and its wiring) is removed if nothing else uses it. `InfoItem.toSearchDocument` adds a field `emphasis` with the plain text of the strong-emphasis spans of the text (`**…**`, `__…__`), through a new method of the plain-text port. |
| `adapters/markdown` | `MarkdownPlainText` (or a sibling) extracts the strong-emphasis spans of a Markdown text as plain text, tokens rendered as names. |
| `features/search` | `emphasis` is a text field, never in the name group. A hit in `emphasis` is shown as a hit in `text` (field and fragment of the text). After ranking, `SearchEntities` moves every `INFORMATION` result with no hit in the name group and none in `emphasis` after the others, keeping both groups' order (a stable partition). The index store already sorts weak information items last before its limit, so a weak item never takes the place of a later result; approximate hits are looked for while the strong exact hits do not fill the limit. `namesOnly` is not affected. |
| Web | `InformationPage` filters: choosing an entity sets "Vínculos" to "Vinculadas" and disables it while an entity is chosen; removing the entity re-enables it, keeping "Vinculadas". |
| Index of existing items | No reindex job: an item saved before T07 has no `emphasis` field until it is saved again (the app has no release yet). |

## 6. Out of scope (technical)

- No bulk canonicalisation of existing texts: no tokens exist before this spec.
- No soft delete or tombstones; no change to the campaign deletion.
- No change to CI, `scripts/`, hooks or the convention plugins.
  - Exception approved by the owner (2026-12-06): the pre-commit SPDX check read only part of a staged blob and
    failed on large files under `pipefail`; it is fixed in its own `fix(hooks)` commit.

## 7. Task breakdown guidance

- **Order:**
  - T01 first, with T02 from the start in parallel;
  - T03 after T01 and T02;
  - T04 ∥ T05 after T03 (T05 needs the suggestion and "mentioned in" contracts);
  - T06 after T04 and T05.

  At most two Gradle-heavy agents at the same time.
- **Shared files:**
  - `core/**` and `5.sqm` only in T01;
  - `Composition.kt` and the routes: T03, then T04;
  - `es.json` and `web/src/components/`: T05, then T06;
  - `web/package.json` and its lock file only in T05.
- **Briefs:** from `docs/templates/agent-brief.md`, with the Bash-write rule and the known failures (the e2e
  timeouts of spec 006 review F3).
- **The orchestrator does itself:**
  - contract regeneration and merge conflicts;
  - leftover `@pending` scenarios;
  - status updates and fixes of up to ~50 lines (regression test first).
- **After each merge:** `scripts/test.sh` and the task's level. `acceptance` after every backend merge; `e2e`
  after each web merge and before `build-done`.
- **Before `build-done`:** offer the owner the manual test.
- **Checkpoints:**
  - `plan-approved` before T01;
  - `build-done` after T06, the manual test and the `@pending` check;
  - `review-passed` after the reviewer's verdict;
  - `merged` after the owner merges.
- **Size:** 6 tasks for an M spec, plus T07 for the amendment of 2026-12-06.

## 8. Agent-introduced assumptions

- **Canonical tokens:** the backend rewrites token names on every save, on rename and on deletion, so the stored
  text always holds the current name. This reads ADR-0009 ("shows the current name") as "stores and shows it",
  and changes texts without touching `updatedAt` (as FR-013 does for deletion).
- A missing target in a saved text becomes plain text at once (FR-003), instead of staying a dead token.
- **New** (owner, 2026-12-06): a token that points to the text's own entity becomes plain text when saved and creates no `MENTION` link.
- **New** (owner, 2026-12-06): rewriting an untitled information item whose display name changes propagates the rename to the texts that mention it, with a visited set against cycles.
- `MentionField` lives in `core/entity-graph`, beside `LinkKind`, because five features and `links` share it;
  `EntitySummary` gains `updatedAt` for the order of "Mencionada en".
- `link` gains a `field` column (migration 5) instead of a separate mentions table.
- Rename callbacks: each owner calls `EntityRenamed`. `locations` and `organizations` call it next to their
  existing callbacks.
- Suggestions reuse `GET /search` with `match=names`, `exclude` and `limit`, instead of a new endpoint.
- **New** (orchestrator, 2026-12-06): `GET /entities/{entityId}` resolves a mention's type from its id, so a click asks once instead of probing the five sheet routes.
- "Mencionada en" uses one cross-type route, `GET /entities/{entityId}/mentioned-in`, instead of five.
- The impact uses one shape for all types, with zero counts for kinds a type cannot have.
- The deletion dialog is a shared component, and the information sheet switches to it.
- **New** (T07): bold matches are found through a separate `emphasis` field of the information search document; items indexed before T07 lack it until saved again.
