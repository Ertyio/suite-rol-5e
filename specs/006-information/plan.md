---
spec: "006"
status: draft            # draft | approved | superseded
---

# Plan — Spec 006 Information

> The HOW. The spec is the WHAT. If writing this plan reveals a gap in the spec,
> fix the spec first.

## 1. Approach

Same layering as specs 004 and 005, with few, large tasks. Small fixes, contract regeneration after merges and
documentation touches are done by the orchestrator.

1. **T01 Foundation:**
   - the `core/entity-graph` changes (§2.2);
   - the new modules `features/information` and `adapters/markdown`, registered in the build;
   - **one** migration `4.sqm`;
   - the plain-text converter of §2.4.
2. **T02 Scenarios** (test-writer), in parallel from the start, tagged `@pending`.
3. **T03 Information backend:**
   - items, marks, `ABOUT` links, the view's filters and deletion;
   - the campaign counts, and the summaries with marks.
4. **T04 Search backend:**
   - long texts indexed without Markdown;
   - information results, with their name and marks;
   - the type filter;
   - the performance test grown with items and the view.
5. **T05 Web rich editor:** the shared editor, which replaces the text areas of the four sheets, and its safety
   tests. It needs no backend change, so it runs in parallel with T03.
6. **T06 Web information:**
   - the section and its view, the sheet, the creation dialog, linking and deletion;
   - the blocks on the four sheets;
   - search badges and the type button, the campaign count and the journey.

**New dependencies** (NFR-008). All their licences are already allowed by `config/licences` and
`web/licences.config.json`, and every one ships with the app:

| Dependency | Version | Licence | Where | Task |
|------------|---------|---------|-------|------|
| `org.commonmark:commonmark` | 0.24.0 | BSD-2-Clause | `adapters/markdown` (runtime) | T01 |
| `@mantine/tiptap` | 9.8.3 (same as `@mantine/core`) | MIT | `web` | T05 |
| `@tiptap/react`, `@tiptap/pm`, `@tiptap/starter-kit`, `@tiptap/extension-link`, `@tiptap/markdown` | 3.35.1 | MIT | `web` | T05 |

The transitive dependencies are ProseMirror and `marked`, under MIT. The licence checks confirm them in their
task. A task that needs any other dependency stops and reports it.

## 2. Components and contracts

### 2.1 Gradle modules

| Module | Plugin | Depends on | Packages |
|--------|--------|------------|----------|
| `features/information` | `suite.kotlin-domain` | `core/*` | `features.information.domain`, `….application` |
| `adapters/markdown` | the plugin of `adapters/rest` and `adapters/persistence-sqlite` | `features/information`, `features/search`, commonmark | `adapters.markdown` |

T01 adds both modules to `settings.gradle.kts`, and adds `features/information` to the build files of
`adapters/persistence-sqlite`, `adapters/rest` and `apps/api`. It also adds `adapters/markdown` to `apps/api`. No
later task edits build files.

### 2.2 `core/entity-graph` (T01, NFR-002)

| Declaration | Change |
|-------------|--------|
| `EntityType` | adds `INFORMATION` |
| `LinkKind` | `targetType: EntityType` becomes `targetTypes: Set<EntityType>`, and every existing kind gets one target. `ABOUT(setOf(INFORMATION), setOf(PC, NPC, LOCATION, ORGANIZATION))`. `admits` checks both sets. |
| `SearchField` | adds `markdown: Boolean = false`: the text is Markdown, and is indexed as plain text (FR-018) |
| `EntitySummary` | adds `draft: Boolean = false` and `rumor: Boolean = false`, which only information items set (FR-011, FR-016), like `inactive` in spec 005 |

`MODULE.md` and the `.api` dump are updated. `core/**` is allowed only in T01.

### 2.3 Features

| Feature | Owns | Ports and use cases |
|---------|------|---------------------|
| `information` (T03) | `InfoItem`: id, title?, text, draft, rumor, createdAt, updatedAt | **Ports:** `InfoItemRepository`; `InfoSearchIndexer` (→ `search`); `PlainText` (→ `adapters/markdown`); `AboutLinks` (→ `links`: add, remove, the targets of some items, the items about an entity, remove every link of an item). **Use cases:** `CreateInfoItem` (optionally linked to one entity, FR-004); `GetInfoItem`; `UpdateInfoItem` (merge semantics); `LinkAbout` and `UnlinkAbout`, which also touch `updatedAt` (FR-012); `ListInfoItems(canon?, rumor?, linked?, entityId?)`; `DeleteInfoItem`. The use cases that write in several features run inside `TransactionRunner`. **Domain:** `InfoItem.displayName(plain)`, the title or the FR-002 excerpt (60 characters, cut at a word boundary, "…"). **`InfoItemDescriber`:** the summary has the display name, `draft` and `rumor`. The search fields are `name` (title, only when there is one) and `text` (`markdown = true`). |
| `links` (T03) | `ABOUT` links | Add (idempotent), remove, list targets by source ids, list sources about one target, and delete every link of one source. Targets are resolved through `EntityDirectory`, as for the other kinds; only the four entity types are admitted. |
| `search` (T01, T04) | the plain index | T01 adds the port `PlainText` (the same contract as `information`'s, declared separately). T04: `IndexDocument` stores `markdown` fields as plain text. A new port, `ResultSummaries` (→ the describers registry in `apps/api`), returns the summary of every hit. A hit without a `name` row takes the summary's name. Each result gains `draft` and `rumor`. |
| `npcs`, `locations`, `organizations`, `player-characters` (T04) | — | Their describers mark the long-text fields as `markdown = true`: `description`, `secret`, `bonds`. |

**Why two `PlainText` ports:** a feature never imports another, so `information` and `search` each declare the
port they consume. `adapters/markdown` implements both with one converter:

- parse with commonmark, raw HTML kept as text;
- render the text content, with headings, paragraphs, list items and line breaks as newlines.

### 2.4 Plain-text converter (T01, `adapters/markdown`)

- `MarkdownPlainText.convert(markdown): String` drops the emphasis, heading and list markers. It keeps a link's
  text, keeps every line break, and outputs HTML tags as their literal text.
- T01 tests: emphasis, headings, nested lists, links, a `<script>` tag, a single line break and an empty string.

### 2.5 Composition root and REST

As in spec 005:
- `information` has its own routes file and a `CampaignServices` accessor;
- errors use the existing problem types, with `validation-failed` for an empty text (FR-001);
- every task that changes routes regenerates `openapi/openapi.json` and `web/src/api/schema.d.ts`.

`apps/api` wires:
- `ResultSummaries` to the registry of `EntityDescriber`s;
- `PlainText` and `AboutLinks`;
- the `INFORMATION` count in `CampaignContents`.

### 2.6 HTTP contracts (JSON, camelCase; all under `/api/campaigns/{campaignId}`)

| Resource | Shape |
|----------|-------|
| `InfoItem` | `{id, title?, text, displayName, draft, rumor, updatedAt, about: [{id, type, name, disambiguator?}]}` |
| Create | `POST /information {title?, text, aboutEntityId?}` → 201 `InfoItem`. A blank text → 400. An unknown `aboutEntityId` → 404. |
| Update | `PATCH /information/{infoId} {title?, text?, draft?, rumor?}`: an absent field is unchanged, and `title: null` clears it. A blank text → 400, and the stored text is kept. |
| List | `GET /information?canon=CANON\|DRAFT&rumor=true\|false&linked=true\|false&entityId=`: absent = all. Answers `[{id, displayName, draft, rumor, updatedAt, about: [...]}]`, newest `updatedAt` first. |
| Link | `PUT` / `DELETE /information/{infoId}/about/{entityId}` → 204. An entity that is not a PC, NPC, location or organization → 404. Removing a link that does not exist → 204. |
| Delete | `DELETE /information/{infoId}` → 204. Unknown → 404. |
| Search (changed) | The result `type` adds `INFORMATION`. Results gain `draft` and `rumor`. `matchedField` adds `text`. `type=INFORMATION` is accepted. |
| Campaign | `contents` gains `information` |

### 2.7 Web

| Area | Contract |
|------|----------|
| `web/src/components/RichTextEditor.tsx` (T05) | `@mantine/tiptap` with StarterKit (headings 2 and 3 only; no code block, quote or horizontal rule), Link and Markdown. **Input and output are Markdown:** single line breaks are parsed as breaks, and a break is written as `\n`. Raw HTML stays text. Link `protocols`/`isAllowedUri` allow `http`, `https` and `mailto` only; links open with `target="_blank" rel="noopener noreferrer"`. A toolbar with H2, H3, bold, italic, bulleted list, numbered list and link. It plugs into `useAutosaveField` as the current `Textarea` does. |
| Sheets (T05) | NPC, location and organization: `description` and `SecretPart` content; PC: `description` and `bonds`. Each swaps its `Textarea` for `RichTextEditor`. |
| `web/src/components/InformationBlock.tsx` (T06) | The list of FR-006 for one entity, with "Añadir información" (the creation dialog with `aboutEntityId`) and "Vincular información existente" (an `EntitySelect` over items). It sits in the three sheets before `SecretPart`, and in a PC tab "Información (n)" after "Organizaciones". |
| `features/information` (T06) | Route `/campaigns/$campaignId/information/$infoId?`; side bar entry after "Organizaciones". The view has 4 filters (`SegmentedControl` ×3 plus `EntitySelect`), "Quitar filtros" and an empty state. The sheet has the title, two `Switch`es, the editor and "Vinculada a" with "Vincular a…" (an `EntitySelect` over the four types, without creation). The sheet menu has "Eliminar", with a confirmation that counts the links. The creation dialog has title and text. |
| `search` (T06) | Badge "Información", the button "Información" and the mark badges |
| `campaigns` (T06) | The delete dialog shows the information count |
| i18n | one key group per feature in `web/src/i18n/es.json` |

## 3. Data model

New file `adapters/persistence-sqlite/src/main/sqldelight/migrations/4.sqm` (T01); `1.sqm`-`3.sqm` are unchanged
(NFR-003).

| Change | Detail |
|--------|--------|
| `info_item` | `id` PK, `title?`, `text` NOT NULL, `draft` INTEGER NOT NULL DEFAULT 0, `rumor` INTEGER NOT NULL DEFAULT 0, `created_at`, `updated_at`; index `updated_at` |
| `link` | `CREATE UNIQUE INDEX link_about_unique ON link(source_id, target_id) WHERE kind = 'ABOUT'` |

The view filters run in SQL on `info_item` (`draft`, `rumor`). `linked` and `entityId` filter with the ids that
`AboutLinks` returns (an `IN` list, or `NOT IN` for "Sin vincular").

## 4. Test strategy

As in plan 005 §4, with tag `@spec-006`:
- T02 writes every scenario of spec §6 with tags `@spec-006 @FR-nnn @Tnn @pending` plus `@api` or `@ui`;
- an implementation task removes `@pending` only from its own scenarios, once they pass;
- at `build-done` no `@pending` remains.

| Level | Additions in this spec |
|-------|------------------------|
| Unit | `LinkKind.admits` with target sets; `InfoItem` rules and `displayName`; use cases with fake ports (marks kept on edit and link, FR-010); `IndexDocument` plain text; `MarkdownPlainText` |
| Persistence integration | Migration 3 → 4 keeps every entity type and link kind (NFR-003); the `info_item` repository and the filters; the unique `ABOUT` index |
| Web unit (Vitest) | `RichTextEditor`: Markdown round trip (headings, lists, emphasis, links, single line breaks), toolbar, shortcuts, a `<script>` text shown as text, a `javascript:` link not rendered as a link (NFR-007). Information view filters and the deletion confirmation. The form convention: close the sheet while a save is pending and reopen it. |
| Performance (NFR-004) | `SearchPerformanceTest` seeds 500 items (half linked, a quarter drafts, a quarter rumours), adds the query "information text" and measures the view: unfiltered and with each filter (T04). The test prints the medians, so the margin on CI is visible in the logs. |
| Acceptance `@api`, E2E `@ui` | The scenarios of spec §6. Every e2e test creates its own campaign. |
| Architecture | NFR-001 over `features/information` and `adapters/markdown`. Existing rules already scan `features/*`; T01 checks that they also scan the new adapter. |

Rules from the plan template: T01 runs `scripts/test.sh e2e`, because it changes persistence. NFR-004 stays on
the per-push gate, as in spec 005 (§8 of the spec). The performance test prints its medians.

## 5. Risks and mitigations

| Risk | Mitigation |
|------|------------|
| The editor's Markdown round trip changes existing texts (lost single line breaks, escaped characters) | T05 starts with round-trip tests on texts like those already saved. The editor writes only when the user edits, never on open. |
| `@tiptap/markdown` parses raw HTML into nodes | It is configured so that HTML stays text, and the safety tests of NFR-007 run in Vitest and in an `@ui` scenario. |
| Changing `targetType` to `targetTypes` breaks existing link code | T01 updates every use and keeps the spec 004 and 005 scenarios green |
| Search hits without a title need a summary per hit | Only hits without a `name` row use `ResultSummaries`, at most 50 primary-key reads. NFR-004 measures it. |
| T03 and T04 both touch `apps/api` wiring and the contract | They run in sequence. The orchestrator regenerates the contract after each merge. |
| T05 and T06 both edit the four sheets | They run in sequence (T06 after T05); T05 touches only the text fields, and T06 adds blocks. |
| Bundle size grows with the editor | Accepted: the app runs locally. The build size is noted in T05's report. |

## 6. Out of scope (technical)

- No `@` mentions, no mention extension, and no deletion of other entities (spec 007).
- No search index rebuild for existing texts: they are reindexed when next saved. Existing Markdown-free texts
  index the same as before.
- No change to CI, `scripts/`, hooks or the convention plugins, and no SQLDelight dialect change.

## 7. Task breakdown guidance

- **Order:**
  - T01 first; T02 from the start, in parallel;
  - T03 ∥ T05 after T01 and T02;
  - T04 after T03;
  - T06 after T04 and T05.

  At most two Gradle-heavy agents at the same time. T05 is web only.
- **Shared files:**
  - `settings.gradle.kts`, the build files, `core/**` and `4.sqm` only in T01;
  - `CampaignServices` gains the `information` accessor in T03;
  - `es.json`, the router and `web/src/components/` are edited by T05, then T06;
  - `web/package.json` and its lock file only in T05.
- **Briefs:** from `docs/templates/agent-brief.md`.
- **The orchestrator does itself:**
  - contract regeneration and merge conflicts;
  - leftover `@pending` scenarios;
  - status updates and fixes of up to ~50 lines (regression test first).
- **After each merge:** `scripts/test.sh` and the task's level. `acceptance` after every backend merge; `e2e`
  after each web merge and before `build-done`.
- **Before `build-done`:** offer the owner the manual test, as in spec 005.
- **Checkpoints:**
  - `plan-approved` before T01;
  - `build-done` after T06, the manual test and the `@pending` check;
  - `review-passed` after the reviewer's verdict;
  - `merged` after the owner merges.
- **Size:** 6 tasks for an M spec.

## 8. Agent-introduced assumptions

- A new adapter module, `adapters/markdown`, holds commonmark behind two `PlainText` ports (ADR-0002: one port per
  external dependency). It is the first adapter that is neither REST nor persistence.
- `SearchField` gains `markdown`, and `EntitySummary` gains `draft` and `rumor` (a core change, like `inactive` in
  spec 005).
- `LinkKind` gets `targetTypes`, because `ABOUT` has four target types.
- Search names an untitled item through a `ResultSummaries` port backed by the describers, instead of indexing an
  extra field.
- Linking and unlinking go through `information`'s use cases, which touch `updatedAt` and call `links` in one
  transaction.
- The view filters by link in memory from the ids `links` returns. This is enough for M1a sizes; NFR-004
  measures it.
- The editor is `@mantine/tiptap` on TipTap 3 with `@tiptap/markdown`. Headings are limited to levels 2 and 3, and
  code blocks, quotes and rules are disabled to match FR-014.
- Existing texts are not reindexed in bulk; each is reindexed as plain text the next time it is saved.
- `InformationBlock` lives in `web/src/components/`, like `EntitySelect`, because four features show it.
