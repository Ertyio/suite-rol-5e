---
spec: "011"
task: all
reviewer_model: claude-opus-5-5
branch_reviewed: spec/011-contextual-navigation (cp/011-contextual-navigation/plan-approved..build-done, dc7a94c)
verdict: approved   # pass with fixes: no blocker or major finding; the minor findings below should be fixed or accepted by the owner
date: 2026-12-08
---
# Review: Spec 011 / all (contextual navigation)

## 1. Spec conformance
| Requirement | Scenario | Implemented | Notes |
|---|---|---|---|
| FR-001..004 | yes | yes | SheetGroup on every sheet; existing titles kept (owner); F1, F6 |
| FR-005..008 | yes | yes | FreeRelationsGroup, row readings, PC tab and "Destacadas"; `new=true` removed with replace |
| FR-009 | yes | yes | Attitude rows now link to the PC |
| FR-010, FR-011 | yes (@api + Vitest + @ui) | yes | LocationPeople: one checkbox above both groups (owner); excludes, ×, confirmation |
| FR-012 | yes | yes | See F6 (order) |
| FR-013..015 | yes | yes | `tab` parameter, header ← →, useEntryState, useScrollFollow; F3, F4 |
| NFR-001/002/004/006 | yes | yes | no diff in `core/**`, migrations or manifests; no new dependency; SPDX and OpenAPI drift pass |
| NFR-003 | perf test | yes | F7 |
| NFR-005 | yes | partly | F1, F5 |
| NFR-008 | owner | passed | recorded in spec §5/§10 |
- [x] Every owner answer in decisions.md is fulfilled · [x] All 4 walkthrough cases are `@ui` (F2, F3)
## 2. Test quality
- [~] Some tests check less than their scenario text: F2-F5 · [x] No `@pending` left for spec 011
- [x] Earlier tests changed by T03/T04/the orchestrator follow new required behaviour (FR-004 empty rules, the new tab,
  the checkbox position, the shared keyboard pick); none was weakened. · [ ] Coverage not run
## 3. Scope discipline
- [x] Only Allowed files changed (CLAUDE.md is a separate orchestrator commit, F11) · [x] Nothing out of scope · [x] No new dependency
## 4. Findings
| # | Sev | File:line | Finding | Suggested fix |
|---|---|---|---|---|
| F1 | minor | PcSheet.tsx:264-300; contextual-navigation.spec.ts:189-193 | FR-002/NFR-005: PC tabs set `aria-label` = text and a tab's children are presentational, so the icon's name never reaches assistive tech; with `focusable={false}` the tooltip shows only on hover; the test checks `data-kind`, not the name | `aria-describedby` (or hidden text) with the kind; assert `toHaveAccessibleDescription` |
| F2 | minor | spec.ts:1045-1087 vs journeys:45-53 | Walkthrough 1 does not check the icons or their three tooltips, and scrolls to "Rumores del puerto" instead of Elira | Add the icon/tooltip assertions |
| F3 | minor | spec.ts:633 vs journeys:87 | Walkthrough 2 says "pulso Atrás en la cabecera"; the test uses `page.goBack()` | Use the header button |
| F4 | minor | spec.ts:951-954, 1039-1042 vs navigation feature:482, 566-568 | FR-014: Alt+←/→ steps run as `goBack`/`goForward` | Reword the step; leave Alt+←/→ to the manual test |
| F5 | minor | spec.ts:722-726, 763 vs feature:524-553 | NFR-005: focus by `locator.focus()` and `page.goto` proves activation, not Tab reachability | Reach icon, "Ver todos", "Añadir…", "×", ← → with Tab |
| F6 | minor | InformationSheet.tsx:317-318; CharacterClassSheet.tsx:127-128 | FR-005 vs FR-012: "Relaciones" sits between "Vinculada a"/"La tienen" and "Mencionada en" (T03 assumption) | Ask the owner; record the answer |
| F7 | minor | SheetReadsPerformanceTest.kt:52-91 | NFR-003: no mentions or information in the seed; those reads are timed on empty data | Seed both inside the 200 links |
| F8 | nit | useEntryState.ts:31-37; useScrollFollow.ts:77,89 | `entry-state:*` keys and `positions` grow for the tab's life; following does not stop on a scrollbar drag; no listener leak | Prune old keys; optionally stop on `scroll` far from the target |
| F9 | nit | RelationItem.tsx:39 | Default `stateId` `${testId}:${name}` collides for same-name rows (callers pass ids today) | Make `stateId` required |
| F10 | nit | LocationPeople.tsx:162, 269-272 | A failed PC write shows its error in the NPC group; the modal title reads "¿Quitar a  de …?" while closing | Keep the last name; place the message neutrally |
| F11 | nit | CLAUDE.md (dc7a94c) | Process rule in the spec PR; US-020 still `in-spec`, spec still `approved` | Mention in the PR; update statuses after the review |
| F12 | nit | navigation feature:469-520 | T04 added steps to two scenarios beyond plan §7; `FreeRelationsGroup` imports `features/relations` (existing web pattern) | Owner acknowledges |
## 5. Cross-check with the implementer reports
Reports match the diff: T03 states the tab `aria-label` (cause of F1); T04 states the Alt deviation (F4) and the scenario
text changes (F12); T01's medians are within budget (slowest 151 ms).
## Checks run / not performed
- Ran: `scripts/test.sh`, `scripts/test.sh web`, `scripts/test.sh acceptance` → PASS (Gradle from build cache).
- Not performed: `e2e` (run by the orchestrator at build-done), coverage, mutation, CI, a manual browser check.
## Agent-introduced assumptions
- F1 relies on the ARIA rule that a `tab`'s children are presentational, as screen readers apply it.
- F6 reads FR-005 "after its other groups" as including "Mencionada en"; another reading is possible.
- Severities are the reviewer's judgement; "pass with fixes" recorded as `verdict: approved` plus fixes.
- The cached Gradle results were assumed to correspond to HEAD dc7a94c.
