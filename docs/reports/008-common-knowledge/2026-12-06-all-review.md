---
spec: "008"
task: all
reviewer_model: claude-opus-5-5
branch_reviewed: spec/008-common-knowledge (cp/008-common-knowledge/plan-approved..cp/008-common-knowledge/build-done)
verdict: changes-requested   # approved | changes-requested | rejected
date: 2026-12-06
---

# Review — Spec 008 / all

> Sections 1-3 were written from the spec, plan, tasks, the `.feature` files and the diff, before reading the task
> reports.

## 1. Spec conformance

| Requirement | Covered by scenario | Implemented | Notes |
|-------------|---------------------|-------------|-------|
| FR-001 | yes | yes | Name unique by `NameKey` on create and rename (409 `duplicate-name`). |
| FR-002 | yes | yes | `ClassHolders` drives "La tienen". |
| FR-003 | yes | yes | Search type, badge and filter, mention target, `contents.characterClasses`. |
| FR-004 | yes | yes | `DeleteCharacterClass`: `sourceRemoved`, then `removeAll` (HAS_CLASS + mentions), one transaction. |
| FR-005, FR-006 | yes | yes | `pc_role`; shared roles input. Creating from roles takes two requests (F4). |
| FR-007 | yes | yes | PC `FREQUENTS`; search document with known locations and ancestors; rename or move reindexes PCs. |
| FR-008 | yes | yes | `SaveBlock`: mention sync, save or delete, reindex, one transaction. Blank deletes. |
| FR-009 | yes | yes (web text: F2) | "Asignado a 1 PJs". |
| FR-010, FR-016 | yes | yes | No FK from copies to source; `SourceRemoved` only freezes `source_name`. |
| FR-011 | yes | yes | `copyIfNeeded` skips up-to-date copies. |
| FR-012, FR-013 | yes (@api + @ui) | yes | States from `PcKnowledgeSources` (`KnowledgeSourcesOf`). |
| FR-014 | yes | yes | Unknown PC → 404, nothing changes; no block → 409. |
| FR-015 | yes | yes | `KnowledgeText.reduced`; computed on read; rename checked at the API; no block or deleted source → not marked. |
| FR-017 | yes (@ui) | yes (confirmation text: F3) | Folded section, one tab per source, frozen name for a deleted source. |
| FR-018 | yes | yes | Fixed in d48c31b: `withCurrentNames` on read; unit test and @api scenario. Copies never indexed or linked. |
| FR-019 | yes | yes | Weak = every matched field weak (info `text`, `commonKnowledge`); `commonKnowledgeEmphasis` strong. Spec 007 FR-016 equivalent for info items; its tests unchanged. |
| FR-020 | yes (@api) | **partly** | Backend counts and deletes copies and role links. **Web dialog shows the wrong line for a PC (F1).** |
| NFR-001 | arch tests | yes | No feature imports another; no SQL outside persistence-sqlite; cross-feature deletions in `inTransaction`; new Konsist rules. |
| NFR-002 | unit | yes | EntityType, HAS_CLASS, FREQUENTS from PC, MENTION with classes, `MentionField.COMMON_KNOWLEDGE`. |
| NFR-003 | Migration6Test | yes | Only `6.sqm` added; `1.sqm`-`5.sqm` unchanged. |
| NFR-004 | perf test | yes | 35 ms (copy to 50 PCs), 30 ms (PC with 30 copies), per T03. |
| NFR-005 | drift check | yes | Contract files regenerated. |
| NFR-006 | @ui + manual | not verified by the reviewer | Focusable class chip "×" and Tabs present. |
| NFR-007 | T07 report | yes | 7 runs passed under load. |
| NFR-008 | — | yes | No new dependencies. |
| NFR-009, NFR-010 | — | per orchestrator / owner | Levels not run by the reviewer; manual test recorded in the spec. |

## 2. Test quality

- [x] Every scenario fails if the behaviour is removed; weak spot: the FR-019 bold-ordering scenario relies on bm25 (F7).
- [~] Edge cases tested at the API; no Vitest or e2e test covers the PC deletion dialog line (F1).
- [ ] Coverage thresholds (`scripts/test.sh coverage`): not run by the reviewer.
- [x] No test weakened, skipped or deleted. Earlier tests changed only for new rows, labels and constructor calls.
  T07's `hidden: true` drops the accessibility check on menu items, not the behaviour under test (F5).

## 3. Scope discipline

- [x] Each task commit stays inside its Allowed files (T03, T04 touched `web/` only for `schema.d.ts`); orchestrator
  commits (d48c31b, 01e86a3, docs) are allowed by plan §7.
- [x] Nothing from "Out of scope": no pending state or delivery, no ABOUT or highlights for classes, no PCs on the
  location sheet.
- [x] No new dependencies.

## 4. Findings

| # | Severity | File:line | Finding | Suggested fix |
|---|----------|-----------|---------|---------------|
| F1 | major | `web/src/components/DeleteEntityDialog.tsx:147-151` | Always renders `deletion.copiesKept`; for a PC, `commonKnowledgeCopies` counts its own copies, deleted with it, so it says "2 PJs conservan su copia…". FR-020 wants "N conocimientos comunes" that go with the PC. Untested; the manual test missed it. | Branch on `kind === "pc"` with `deletion.copiesDeleted_one/_other`; Vitest case and a line in the PC e2e. |
| F2 | minor | `web/src/i18n/es.json:708` | `"Asignado a {{count}} PJs"` has no plural: "Asignado a 1 PJs". | `assigned_one` / `assigned_other` and a Vitest assertion with one assignee. |
| F3 | minor | `web/src/features/player-characters/PcCommonKnowledge.tsx:140-143` | The confirmed §8 assumption says "Quitar" names the source and the PC; the text names only the source. | Pass the PC's name. |
| F4 | minor | `web/src/components/RolesInput.tsx:155-173` | "Crear clase u oficio «…»" is POST then PUT: a failed PUT leaves an unlinked class with a generic error; `duplicate-name` silently links the existing class. | Record as an assumption, or create-and-link in one transaction (spec change first); at least name the orphan in the error. |
| F5 | nit | `InformationPage.test.tsx:116-123`, `CharacterClassesPage.test.tsx:176-177` | `hidden: true` no longer catches a truly hidden menu item in Vitest. | Disable Mantine's `hideDetached` / floating-ui `hide` once in `test-setup.ts` instead. |
| F6 | nit | `Organization.kt:30-33`, `Location.kt:33`, `CharacterClass.kt:34` | `toSearchDocument(commonKnowledge: String? = null, …)` defaults could let a future write path drop the block. | Remove the defaults. |
| F7 | nit | `search.feature` ("Un bloque que coincide en negrita…") | Without the bold rule it fails only if bm25 ranks "Culto" first. | Make the competing text such that it fails for certain. |
| F8 | nit | `KnowledgeText.kt:14-142` | Re-implements the `MentionTokens` grammar of `links`; the copies may drift. | Shared fixture cases, or a note in `modules.md`. |
| F9 | nit | commit d48c31b | Orchestrator fix ~75 lines under `Refs: spec-008 T06`, above the ~50-line guideline, test in the same commit. Correct and tested. | Record it in the PR description. |

## 5. Cross-check with implementer report

- T06 lists "N PJ(s) conserva(n) su copia…" but not the PC variant of FR-020; the gap is web-only (F1).
- T06's open point (a mention of a deleted entity in a copy) was settled by d48c31b and is tested.
- T04: `links.roles` is 0 in PC and NPC impacts; the code agrees, and the spec does not ask the PC dialog for it.
- T01's explicit `pc_role` delete is done (`SqlitePcRepository.delete`, `deleteRoles`).
- T05's missing classes row in the campaign delete dialog was added by T06; earlier tests changed only for that row.
- T07's claims match the diff; its 10 idle runs were not repeated after the fix, as it says.
- T03's medians and "spec 007 FR-016 tests unchanged" match the code.

## Checks not performed

- No `scripts/test.sh` level run by the reviewer, including `coverage`; NFR-006 and NFR-009 not checked.

## Agent-introduced assumptions

- F1 is major because the dialog states something false about data about to be destroyed.
- The wording of the suggested keys and texts (F1-F3) is the reviewer's.
- Spec 007 FR-016 taken as unchanged because information items index only `name`, `text` and `emphasis`.

## Resolution (orchestrator, 2026-12-06)

| # | Outcome | Where |
|---|---------|-------|
| F1 | Fixed: a PC's dialog says "N conocimientos comunes, que se eliminan con él"; Vitest case first (red, then green) | 6dd9f1a |
| F2 | Fixed: `assigned_one` / `assigned_other`; Vitest and e2e expect "Asignado a 1 PJ" | 6dd9f1a |
| F3 | Fixed: the confirmation names the source and the PC; Vitest asserts it | 6dd9f1a |
| F4 | Pending the owner: keep the two requests and link the existing class on `duplicate-name` (recorded as an assumption), or a create-and-link route (spec change) | — |
| F5 | Deferred: disabling Mantine's `hideDetached` once in the test setup is a test-infrastructure change; noted for the end-of-M1a review | — |
| F6 | Fixed: no defaults in `toSearchDocument` of organizations and locations | 6dd9f1a |
| F7 | Fixed: the scenario's texts make bm25 rank the competing block first; with the organization's emphasis field dropped, one FR-019 scenario fails, and it passes when restored | 6dd9f1a |
| F8 | Accepted: ADR-0002 forbids importing `links`; the duplication is recorded in T01's report | — |
| F9 | Accepted: recorded in the PR description | — |

After the fixes: `scripts/test.sh` 0, `acceptance` 0 (535 scenarios, 55 `@ui` skipped, 0 failed), `e2e` 0.
