---
spec: "015"
task: all
reviewer_model: claude-opus-5-5
branch_reviewed: spec/015-entity-type-registry
verdict: approved
date: 2026-12-12
---

# Review — Spec 015 / all (cp/015-entity-type-registry/plan-approved..build-done, 0d225c8)

## 1. Spec conformance

| Requirement | Covered by scenario | Implemented | Notes |
|-------------|---------------------|-------------|-------|
| FR-001 | n/a (unit) | yes | 7 `*Type.kt` and `*Packaging.kt`, each with a `*TypeTest`; search traits and file naming in the definitions |
| FR-002, NFR-005 | n/a (unit) | yes | `requireOneOfEach`; start-up check on the wirings' declared types, tied to the definitions by a test (T01 deviation, acceptable); warm timing 10 ms, 3x on CI |
| FR-003 | n/a | yes | `api/types/*Wiring.kt`; `Composition.kt:479-485` keeps one `override val` per type, counted as REST routes (plan §10) |
| FR-004, FR-005 | n/a (arch) | yes | Each exempt file maps to a closed category (checked line by line); see F1, F2 |
| FR-006 | 14 renamed steps | yes | `contents` a map per type; enum in openapi.json; RELATION added by serializer |
| FR-007 | n/a (unit) | yes | `KnowledgeRole` SOURCE/HOLDER/NONE, exhaustive `when`, no silent `else` |
| FR-008, NFR-002 | n/a | yes | `PackageFolder` removed; nothing under `format/` changed; byte comparison not recorded (F5) |
| FR-009-FR-011 | n/a (web unit) | yes | `Record<EntityType, …>`; removing an entry fails `tsc` (T04); see F2, F6 |
| FR-012 | review | yes | `CLAUDE.md` Entities section; `modules.md` «Añadir un tipo de entidad» |
| NFR-001 | existing suites | yes | The three orders match the previous code (filters; selector; deletion sentence, whose text is unchanged). Only reordering (`sabe.origen` error) approved by the owner |
| NFR-003 (amended) | probe (T06) | yes | `modules.md` steps 1-8 match T06's list; step 6 falls under "its REST routes" (plan §10) |
| NFR-004 | n/a | yes | No change to `*.gradle.kts`, `*.toml`, `build-logic`, `config` or `web/package*.json` |

- [x] Every owner answer in `decisions.md` is fulfilled (exempt additions, warm NFR-005, NFR-003 amendment, error order)
- [x] DM walkthrough: not applicable (owner: "sin recorrido @ui")

## 2. Test quality

- [x] The rule has a violating fixture (Beta, BetaImported, GammaType, each asserted) and a compliant one; a stale-exempt test
- [x] Edge cases: missing and duplicated type; role NONE; a type without an entry fails `tsc`
- [ ] Coverage: `scripts/test.sh` has no `coverage` level; skipped
- [x] No test weakened: removed asserts reappear on the new API; web tests changed only `contents` keys, `as const` and one
  moved i18n key; nothing under `web/e2e` or `tests/acceptance` beyond the 14 approved steps. 137028d and cd2feac only add
  `workers`/`maxWorkers` when `CI` is unset; no timeout or expectation changed

## 3. Scope discipline

- [x] Only Allowed files; the two orchestrator config commits are outside the tasks, justified as fixes for intermittent failures
- [x] Nothing from Out of scope (`LinkKind`, links rules and acceptance `Kind` untouched)
- [x] No new dependencies

## 4. Findings

| # | Severity | File:line | Finding | Suggested fix |
|---|----------|-----------|---------|---------------|
| F1 | minor | `tests/architecture/.../EntityTypeRule.kt:105-110` | In an owning feature or a wiring file the rule accepts any single type, not only its own (a file of `features/npcs` naming only `LOCATION` passes). FR-004 says "the definitions"; the rule allows every file of the feature (`Npc.kt:38`, `NpcPorting.kt:58`), which name the type itself, within the intent | Check the named type equals the feature's definition type; word FR-004 as "the owning feature's code, naming only its own type" |
| F2 | minor | `web/src/components/DeleteEntityDialog.tsx:108`; `MentionedInBlock.tsx:93,99` | `INFORMATION` + `about` → `aboutEntities` is not literally in FR-004's list; closest is "ends of each typed link". The bind button of `MentionedInBlock` is the same case. No behaviour at risk | Move both into the registry entry (optional field like `deletionImpact`), or have the owner add "ends of the about link" to FR-004 |
| F3 | minor | `rest/FreeRelationBody.kt:17`, `InformationBody.kt:24`, `LinkRoutes.kt:46`, `KnowledgeBody.kt:22`, `SearchRoutes.kt:61,211`; `MentionList.tsx:12` | Doc comments list the types by hand and go stale. They do not reach openapi.json (0 matches): T06's "OpenAPI text goes stale" is wrong | Reword as "the name of an `EntityType`" (plus `RELATION` where it applies) |
| F4 | minor | `features/search/.../SearchRules.kt:7`; `SqliteSearchIndexStore.kt:140` | Comments cite "spec 015 FR-009" (web registry); search traits are FR-001 | Change the reference to FR-001 |
| F5 | minor | `plan.md:137` (no artefact) | No report, commit or task status records the NFR-002 byte comparison (`cmp` of the export) | Record the result in the PR or the handoff |
| F6 | minor | `MentionList.tsx:13`; `useEntityIndex` `IndexedEntity.type` | `type: string` instead of `EntityType`: runtime fallback (grey badge) but no route default; FR-010 holds, FR-011 weakened | Type them as `EntityType` when the tests allow it |

## 5. Cross-check with implementer report

- T04: its list of places outside the registry matches a grep of `web/src`; the `tsc` probe is confirmed by T06 (TS2741).
- T06: no main-code extras confirmed; steps 7 and 8 now in `modules.md`; item 4 overstates the OpenAPI impact (F3).
- T01/T02: deviations (start-up check on declared types; `sabe.origen` order) reported and decided by the owner.
- `scripts/test.sh tests/architecture`: exit 0.

Not performed: coverage level (does not exist); NFR-002 byte comparison (no record, F5); CI on 0d225c8 (running);
NFR-005 timing (not rerun); full suite (not rerun, as briefed).

## Agent-introduced assumptions

- The about link's information end counts under "ends of each typed link" (F2); the per-type service lines of
  `Composition.kt` count as REST routes (the plan's assumption, accepted).
- The severities and the fixes suggested in F1-F6.
