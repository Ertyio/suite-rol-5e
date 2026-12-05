---
spec: "006"
task: all
reviewer_model: claude-opus-5-5
branch_reviewed: spec/006-information (cp/006-information/plan-approved..cp/006-information/build-done)
verdict: approved
date: 2026-12-05
---

# Review — Spec 006 / all

> Written by the reviewer agent (read-only); saved and committed by the orchestrator, who added section 6.

## 1. Spec conformance

| Requirement | Covered by scenario | Implemented | Notes |
|-------------|---------------------|-------------|-------|
| FR-001, FR-008 | yes | yes | A blank text gets 400. A new item has no marks. |
| FR-002 | yes | yes | The excerpt is plain text (commonmark), cut at a word boundary and followed by "…". |
| FR-003, FR-004 | yes (`@ui`) | yes | An empty text is never sent. Created from a sheet, the item is linked and the DM stays on the sheet. Created from the section, the item opens. |
| FR-005-FR-007 | yes | yes | Linking twice does not duplicate (unique index plus `insertIfAbsent`). The PC tab "Información (n)" comes after "Organizaciones". |
| FR-009-FR-011 | yes | yes | Linking and unlinking change `updatedAt` only when the link really changes. Marks are kept. |
| FR-012, FR-013 | yes | yes | `canon` and `rumor` filter in SQL; `linked` and `entityId` filter in memory (plan §8). |
| FR-014, FR-015 | yes (`@ui` + Vitest) | yes | See F1. |
| FR-016-FR-019 | yes | yes | `ResultSummaries` is asked only for INFORMATION hits and reads by primary key. It never looks up `search_entry` by its UNINDEXED columns. |
| FR-020 | yes | yes | Since aad03e3 the delete dialog always shows the five counts. |
| FR-021 | yes | yes | The links, the row and the search document are deleted in one transaction. Nested transactions join the outer one. |
| NFR-001, NFR-002 | architecture tests | yes | Konsist scans every module folder. The `LinkedAbout` and `InfoItemIndexer` adapters live in `apps/api`. |
| NFR-003 | `Migration4Test` | yes | `1.sqm`-`3.sqm` untouched. `Migration3Test` now starts at the literal version 3, which keeps its meaning. |
| NFR-004 | performance test | yes | T04 medians: at most 87 ms for search and 55 ms for the view. |
| NFR-005, NFR-008 | drift check, licence check | yes | commonmark is BSD-2-Clause; the npm packages are MIT. |
| NFR-006 | partial | yes | Vitest covers the toolbar with the keyboard. The manual keyboard check is in M5. |
| NFR-007 | Vitest + e2e | yes | `<script>`, `img onerror`, `javascript:`, `data:` and relative links are tested. No `dangerouslySetInnerHTML` in `web/src`. |
| NFR-009 | — | local only | The reviewer ran `scripts/test.sh` (fast), `acceptance` and `e2e`: all exit 0. |

## 2. Test quality

- [x] Every scenario fails if the behaviour is removed: the assertions are concrete (order, fields, status codes).
- [x] The spec's edge cases are tested:
  - limits;
  - linking twice;
  - an unknown entity;
  - deleting an unknown item;
  - combined filters.

  Literal block markers were missing (F1).
- [ ] Coverage thresholds: not checked (`scripts/test.sh` has no `coverage` level).
- [x] No test was weakened.
  - T05 moved two autosave tests to "Motivaciones" and added a rich-text twin for "Descripción".
  - The e2e changes (`toHaveText`, "Información (0)", the five counts) follow FR-006 and FR-020.

## 3. Scope discipline

- [ ] Only "Allowed files" were modified: see F2. bb956b9, the four domain `toSearchDocument` files, is the cleaner fix
  that T04's own report proposed.
- [x] Nothing from "Out of scope" was implemented: no `@` mentions, no deletion of other entities, no bulk reindex.
- [x] No new dependency beyond plan §1.

## 4. Findings

| # | Severity | File:line | Finding | Suggested fix |
|---|----------|-----------|---------|---------------|
| F1 | minor | `web/src/components/richTextExtensions.ts:169` | `toStoredMarkdown` turns `&gt;` back into `>`, so "> nota" typed at the start of a paragraph is read back as a quote and loses its ">". `&` is stored as `&amp;`, so a text with "&" changes on its first edit. Traced in the library source, not run. | Keep `>` escaped at the start of a line, and decode `&amp;`. Add round-trip tests for "> x", "# x" and "A & B". |
| F2 | minor | `tests/acceptance/features/texts/rich-texts.feature`; `campaigns/campaigns.feature:312` | T03 removed `@pending` with `sed`, which the guard hook did not block. T06 edited `campaigns.feature`, outside its Allowed files, and did not report it. The content is correct. | List the feature files of each task's `@Tnn` scenarios in its Allowed files. Forbid file writes through Bash in briefs. |
| F3 | minor | `web/e2e/` | T01 (10 timeouts) and T06 (11 tests stuck on "Cargando la campaña…") saw e2e failures that passed on rerun. The cause was not investigated. | Investigate before CI depends on it. |
| F4 | nit | `web/src/i18n/es.json` `information.delete.message` | With 0 links the dialog says "…y sus 0 vínculos". | Add `message_zero`: "Se eliminará la información". |
| F5 | nit | `richTextExtensions.ts:146` | The HTML-off setting changes the global `marked` singleton through a throwaway `MarkdownManager`. It works only because `@tiptap/markdown` uses that same singleton. | Keep the tests; state the dependency in a comment. |
| F6 | nit | `es.json` `richText.h2` / `information.fields.title` | Two controls are both labelled "Título". The owner kept this. | Use "Encabezado" for the toolbar button later. |
| F7 | nit | `web/src/components/InformationBlock.tsx:84` | It uses a searchable Mantine `Select` where plan §2.7 says `EntitySelect`. The behaviour is the same. | None. |
| F8 | nit | `infoItem.sq:19` | Items changed in the same millisecond are ordered by id, which is random within that millisecond. | Accept, or use a test clock. |
| F9 | nit | bundle | The JS grew from 737 kB to 1,290 kB (gzip: 217 to 389 kB). Accepted in plan §5 and by the owner. | Code-split the editor later. |

Not checked by the reviewer: mutation, coverage, the CI run of the branch, the Gradle build-cache/OpenAPI item
(outside this diff), and running F1.

## 5. Cross-check with implementer report

- T04 reported that the describers were not marked as Markdown; the orchestrator fixed it in bb956b9.
- T06 kept the old delete-dialog wording when there is no information; aad03e3 replaced it, following FR-020.
- T03's `sed` deviation is confirmed. T06's edit to `campaigns.feature` was not reported.
- T05's "nothing weakened" is confirmed. The bundle figures come from T05's report.

## 6. Orchestrator's resolution

| # | Resolution |
|---|------------|
| F1 | **Fixed** (56c4ac6), and it was worse than reported. Round-trip tests through a headless editor first showed that "# x", "- x" and "1. x" typed as text came back as a heading or a list, and that "> x" lost its marker. The fix: paragraphs escape a block marker at the start of each line, and `&` is stored as itself unless it would read back as an entity. `richTextRoundTrip.test.ts` covers these, an entity-like text, and a marker on a later line of a paragraph. `@tiptap/extension-paragraph` 3.35.1 (MIT) became a direct dependency; it was already shipped through the starter kit. |
| F2 | **Kept**: the content is correct. The process fix (feature files in Allowed files; no file writes through Bash in briefs) is scheduled with the process improvements for the start of spec 007. |
| F3 | **Kept, to watch.** Both failures happened under parallel agent load (load average 14-27). They did not repeat in the orchestrator's runs, in the reviewer's run, or in CI. If one happens without load, it is investigated. |
| F4 | **Fixed** (68dba67): `message_zero`, with a Vitest test. |
| F5 | **Fixed** (56c4ac6): a comment states the dependency on the shared `marked` singleton. |
| F6-F9 | **Kept**: accepted by the owner or harmless. F9 (code-splitting the editor) is a possible later improvement. |

Verification after the fixes: `scripts/test.sh` (fast), `scripts/test.sh web` and `scripts/test.sh e2e` exit 0.
