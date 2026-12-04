---
spec: "004"
task: all
reviewer_model: claude-opus-5-5
branch_reviewed: spec/004-campaigns-npcs-locations (cp/004-campaigns-npcs-locations/spec-approved..build-done = 8be642a)
verdict: changes-requested
date: 2026-12-04
---

# Review — Spec 004 / all

> Written by the read-only reviewer; saved and committed by the orchestrator (the reviewer writes no files).
> Section 6 is the orchestrator's resolution.

## 1. Spec conformance

| Requirement | Covered by scenario | Implemented | Notes |
|-------------|---------------------|-------------|-------|
| FR-001–FR-005, FR-007–FR-009 | yes (campaigns/npcs/locations `.feature`) | yes | |
| FR-006 | yes (@api) | partly | API 409 + file untouched OK; web text differs from the spec (F1) |
| FR-010–FR-020 | yes (@api + @ui tree/drag/autosave) | yes | |
| FR-021–FR-023 | yes; FR-022 also `CreateNpcAtLocationRollbackTest` (real SQLite) | yes | |
| FR-024–FR-026, FR-029–FR-031 | yes (search.feature, incl. T14 rename/move/remove) | yes | reindex wired in `Composition.kt` |
| FR-027, FR-028 + journey | yes (@ui, Playwright) | yes | |
| NFR-001/002/003/005 | arch tests, unit tests, openApiCheck | yes | no feature→feature import; no SQL outside persistence-sqlite |
| NFR-004 | `SqliteDatabasesTest` migrate v1→v2, newer refused untouched | yes | `1.sqm` unchanged |
| NFR-006/007/008 | @ui keyboard tests; licence checks | yes | no new external dependency |

## 2. Test quality

- [x] Every scenario fails if the behaviour is removed (spot-checked)
- [x] Edge cases from the spec are tested (limits, malformed ids, stop-word-only query, fuzzy thresholds)
- [ ] Coverage thresholds met — not checked: `scripts/test.sh` has no `coverage` level
- [x] No test was weakened, skipped or deleted; no `@pending` tag left

## 3. Scope discipline

- [x] Only "Allowed files" were modified
- [x] Nothing from "Out of scope" was implemented
- [x] No new dependencies

## 4. Findings

| # | Severity | File:line | Finding | Suggested fix |
|---|----------|-----------|---------|---------------|
| F1 | major | web/src/i18n/es.json:19 | Newer-version text differs from FR-006; the test reads the catalog, so it cannot catch it. | Use the spec's string; assert the literal. |
| F2 | minor | LinkUseCases.kt:37,67; LocationUseCases.kt:166 | No-op default reindex ports: a future wiring could silently skip FR-026. | Remove the defaults; pass `FrequentsChanged {}` in the rollback test. |
| F3 | minor | web/src/features/npcs/useInvalidateNpcs.ts:4-9 | NPC writes do not refresh location NPC lists. | Add that path. |
| F4 | minor | apps/api/.../Composition.kt:116-124 | Test-only `withDescribers` differs from the production registry. | Use `CampaignWiring`'s describers. |
| F5 | minor | web/e2e/campaigns.spec.ts:50-51 | T13 e2e flake not reproduced; no ordering race in the code; likely latency under parallel workers (inferred). | Watch in CI; measure before widening timeouts. |

Observations (no action): T09 `internal` helpers stay in `adapters/rest`; T12 copies were confirmed by the owner;
`web/src/components/LocationSelect.tsx` must not become a `shared` bucket; the `location-cycle` text says
"descendientes" while FR-019 says "contained locations".

## 5. Cross-check with implementer report

Reports T09, T12, T13, T14 match the diff. No report mentions F1. Checks run: fast, `acceptance`, `e2e`, exit 0.

## 6. Resolution (orchestrator)

- F1, F3 and the cycle wording fixed in `dee0d0f` (regression tests first: literal FR-006 text, new
  `useInvalidateNpcs.test.tsx`); F2, F4 in `a157663` (`CompositionTest` now checks the NPC `locations` field
  through the production describers). F5: not reproduced in 6 later e2e runs; watched in CI.
- Found while fixing: after clean builds the generated OpenAPI contract lost the request body of
  `POST …/locations/{locationId}/npcs` (the plugin did not always see it through an inline helper of another
  file). The route now receives its body directly; `openApiCheck` passes after two clean builds.
- After the fixes every level exits 0: fast, `adapters/rest`, `apps/api`, `features/links`, `features/locations`,
  `adapters/persistence-sqlite`, `web`, `acceptance`, `e2e`.

## Agent-introduced assumptions

- The "latency" cause of F5 is an inference from the code, not measured.
- Severity of F1 set to major because the spec gives the exact string.
- The cycle message now reads "…ni de una de las ubicaciones que contiene." (orchestrator's wording of FR-019).
