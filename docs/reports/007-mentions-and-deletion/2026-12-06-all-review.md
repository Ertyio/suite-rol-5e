---
spec: "007"
task: all
reviewer_model: claude-opus-5-5
branch_reviewed: spec/007-mentions-and-deletion (cp/007-mentions-and-deletion/plan-approved..cp/007-mentions-and-deletion/build-done, HEAD 8978602)
verdict: changes-requested
date: 2026-12-06
---

# Review — Spec 007 / all

> Written by the reviewer agent (read-only); saved and committed by the orchestrator, who added section 6.

## 1. Spec conformance

| Requirement | Covered by scenario | Implemented | Notes |
|-------------|---------------------|-------------|-------|
| FR-001 | yes (mentions.feature + `@ui`) | yes | `match=names`, `exclude`, `limit` (1-50, 400 otherwise); an untitled item has no name row, so it is never suggested |
| FR-002 | yes | yes | Arrows, Enter and Escape in `MentionList`; Escape leaves the typed text as plain text |
| FR-003 | yes | yes | Canonical tokens in `SyncMentions`; a click resolves the entity through `GET /entities/{id}` |
| FR-004 | yes | yes | `replaceMentions` per source and field; the unique index is in `5.sqm` |
| FR-005 | yes | yes | `RewriteInfoText` cascades, with the visited set of `MentionsRenamed` |
| FR-006, FR-007 | yes | yes | `MentionedIn` leaves out ABOUT-linked items; the PC tab shows "(0)"; "Vincular" calls `PUT …/about` |
| FR-008 (amended) | yes (3 scenarios) | yes | `ListInfoItems` uses only `itemsAbout`; `InformationPage.tsx:101,115-117` sets "Vinculadas" and disables it |
| FR-009, FR-010 | yes | yes | Plain-text tokens; each owner calls `EntityRenamed` inside its transaction |
| FR-011 | yes | yes | One impact shape for every type; confirmation is always asked |
| FR-012 | yes | yes | `Delete<Entity>` runs one `inTransaction`: `RemoveEntityLinks`, then the delete, then removing the search document. Highlights are removed by holder or by link; frequents and members are reindexed |
| FR-013 | yes | yes | `Rewrite*Text` keeps `updatedAt`; "Reescribir menciones no cambia el orden" covers the view and "Mencionada en" |
| FR-014 | yes | yes | DELETE removes the subtree deepest first; MOVE_UP uses `reparentChildren` and reindexes NPCs; 400 when `contained` is missing and the location has children |
| FR-015 | yes | yes | `DeleteInfoItem` goes through `InfoDeletionLinks`. See F1 and F2 |
| FR-016 | yes (3 scenarios) | yes | The store sorts weak INFORMATION hits last before `take(limit)`; `SearchEntities` keeps a stable partition; `namesOnly` is not affected |
| NFR-001 | arch tests | yes | No feature imports another; `links` is reached only through ports wired in `Composition.kt`; SQL only in persistence-sqlite |
| NFR-002 | unit | yes | `LinkKind.MENTION`, `MentionField`, `EntitySummary.updatedAt`; `.api` dump and MODULE.md updated |
| NFR-003 | Migration5Test | yes | Only the new `5.sqm` appears in the diff of `migrations/` |
| NFR-004 | perf test | yes | Limits 300 ms and 1000 ms; reported medians: rename 312 ms, delete 438 ms (not rerun by the reviewer) |
| NFR-005 | drift check | yes | Contract regenerated in T03, T04 and 8a0cb65 |
| NFR-006 | `@ui` + review | partial | Enter on a selected mention opens it; the owner's keyboard check is in M5 |
| NFR-007 | yes | yes | The label is a text child (`mentionExtension.tsx`); no `innerHTML` in `web/src`; HTML names covered by Vitest; other campaign: `mentions.feature:204` |
| NFR-008 | licence check | yes | `@tiptap/extension-mention` and `@tiptap/suggestion` 3.35.1, both MIT; `web-licences` PASS |
| NFR-009 | — | partial | Local runs pass; CI not checked |

## 2. Test quality

- [x] Scenarios assert observable behaviour (steps and unit tests spot-checked; nothing tautological)
- [x] Edge cases tested: escaped `[`, `]` and `\`; self tokens; cascade cycles; a 3-level tree; a root moved up; deleting twice
- [ ] Coverage thresholds: not checked (`scripts/test.sh` has no `coverage` level); mutation not run
- [x] No test weakened beyond the amendment: the FR-008 scenarios were rewritten to the amended FR-008; "Al quitar la mención la información sale del filtro" lost its premise; the unit test of the entity filter now asserts the opposite; the `MentionSources` test went with its code (plan §2.8). No skip, only or `@Disabled`; no `@spec-007 @pending` left
- Runs: fast 0; `acceptance` 0 (Gradle up to date); `e2e` 0; `web` failed on the first run with 2 tests (F3) and passed on the rerun

## 3. Scope discipline

- [x] Every task commit stays within its Allowed files; orchestrator commits 8a0cb65 and 8978602; the hook fix 0c50ada is an approved exception
- [x] Nothing out of scope: no undo, no delete from list rows, no "Quitar mención", no creation from `@`
- [x] No dependencies beyond the two of plan §1

## 4. Findings

| # | Severity | File:line | Finding | Suggested fix |
|---|----------|-----------|---------|---------------|
| F1 | major | `tests/acceptance/features/information/information.feature:235` | The spec-006 `@ui` scenario still expects "Se eliminará la información y sus 2 vínculos"; T06 changed the UI and `web/e2e/information.spec.ts:75-76` but not the `.feature` | Update the step to the new dialog wording |
| F2 | minor | `web/src/i18n/es.json:613-614` | For an information item, `about` counts the entities it is linked to, but the dialog says "informaciones vinculadas" | A label of its own for information |
| F3 | minor | `web/src/features/player-characters/PlayerCharactersPage.test.tsx:123` (+1 other file) | Reproduced the known Vitest flake: 2 failures stuck on "Cargando la campaña…", rerun passed; the PC sheet now makes one more query (mentioned-in) | Track it with the earlier timeout issue |
| F4 | minor | `features/information/.../application/InfoItemUseCases.kt:248-249` | Stale KDoc: the entity filter "also takes mentioning items" (reverted by T07) | Fix the comment |
| F5 | minor | `features/information/.../application/Ports.kt:78`; `features/links/.../AboutUseCases.kt:82` | `AboutLinks.removeAll` and `RemoveAllAbout` have no callers since T04 | Remove them |

## 5. Cross-check with implementer report

- T04: a text that mentions two deleted locations counts twice under `contained=delete`; matches §8.
- T05 assumption 1 (probing five routes) was superseded by `GET /entities/{id}` (8a0cb65); the code uses it (`useOpenEntity.ts:46`).
- T06: "adapted, none removed" is true for Vitest and Playwright, but the `.feature` step was left behind (F1).
- T07: matches the diff (`MentionSources` removed, `emphasis` added, partition, contract unchanged).
- T01's "Cargando la campaña…" timeouts reproduced in Vitest (F3).
- Not performed: coverage and mutation; the CI run; the NFR-004 perf test; the owner's keyboard check (M5).

Reviewer's assumptions: the cached `acceptance` result is a valid pass; F2's wording; F1 is major because `.feature`
files are the source of truth also for spec-006 scenarios that spec 007 changes.

## 6. Orchestrator's resolution

| # | Resolution |
|---|------------|
| F1 | Fixed: the step expects the new dialog text, "vinculada a 2 entidades" (with F2) |
| F2 | Fixed: an information item's `about` count reads "vinculada a N entidad(es)" (`deletion.links.aboutEntities`); the Vitest test was changed first and failed. The wording is the orchestrator's, reported to the owner |
| F3 | Not fixed: intermittent, passes on rerun; recorded for the owner with the earlier Vitest timeouts. No test timeout was raised |
| F4 | Fixed |
| F5 | Fixed: `AboutLinks.removeAll`, `RemoveAllAbout`, its wiring and its unit test removed (dead code) |

Agent-introduced assumptions: the F2 wording "vinculada a N entidades".
