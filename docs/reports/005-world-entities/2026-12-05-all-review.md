---
spec: "005"
task: all
reviewer_model: claude-opus-5-5
branch_reviewed: spec/005-world-entities (cp/005-world-entities/plan-approved..cp/005-world-entities/build-done = b393518)
verdict: approved
date: 2026-12-05
---

# Review — Spec 005 / all

> Written by the read-only reviewer; saved and committed by the orchestrator (the reviewer writes no files).
> Section 6 is the orchestrator's resolution.

## 1. Spec conformance

| Requirement | Covered by scenario | Implemented | Notes |
|-------------|---------------------|-------------|-------|
| FR-001-FR-005 | yes (@api + @ui) | yes | PCs, folded "Inactivos", attitudes on the PC sheet; `EntitySummary.inactive` marks inactive PCs in members, selectors and search |
| FR-024, FR-025 | yes | yes | Highlights in `link_highlight`, deleted with their link in the same transaction (`SqliteLinkRepository.delete`) |
| FR-006-FR-009 | yes | yes | `DimensionFilter` any / `NONE` / value; a bad value answers 400 |
| FR-010, FR-011 (+ amended confirmation) | yes | yes | Confirmation dialog in `AttitudeBlock.tsx`; see F1 |
| FR-012-FR-016 | yes | yes | Members ordered NPCs, active PCs, inactive PCs; `relativePaths` reused for "opera en" |
| FR-027 (amendment) | yes (4 @ui) | yes | Dialogs injected through `CreateEntityContext`; `components/` does not import `features/` |
| FR-017, FR-018 | yes | yes | `SecretPart` last on all three sheets; remounted per id (`key={data.id}`), folded on every open |
| FR-019-FR-021 | yes | yes | Type filter in SQL, exact and approximate step, before the limit; secret matches never in `NAME_GROUP` |
| FR-022, FR-023 | yes | yes | `MembershipChanged` / `OrganizationRenamed` reindex inside the write transaction; atomicity not tested (F3) |
| FR-026 (amendment) | yes | yes | `count()` wired in `apps/api`; `core/campaign` untouched |
| NFR-001 | arch tests | yes | No feature→feature import; consumer ports wired in `Composition.kt`; SQL only in `adapters/persistence-sqlite`; no common/shared/utils |
| NFR-002 | unit | yes | `core/**` changes only from T01; `Visibility` gone from code, OpenAPI and `schema.d.ts` |
| NFR-003 | Migration3Test | yes | `1.sqm`/`2.sqm` unchanged; `link` recreated keeping every row; schema transaction (1a5c05b) has rollback tests |
| NFR-004 | perf test | yes | Medians 114-197 ms of 300 ms; see F2 |
| NFR-005, NFR-007 | drift check | yes | No new dependency (only project modules added to build files) |
| NFR-006 | @ui + keyboard | partial | e2e drives the search filter, selectors and tabs by keyboard; manual check moved to M5 (owner) |
| NFR-008 | — | local | `scripts/test.sh` re-run exit 0; CI not checked by the reviewer |

## 2. Test quality

- [x] Scenarios fail if the behaviour is removed (odd assertion `SearchEntitiesTest.kt:145`, F5)
- [x] Spec edge cases tested (limits, 404s, highlight ownership, note without value, NONE filters)
- [ ] Coverage: `scripts/test.sh coverage` not run by the reviewer
- [x] Nothing weakened or deleted: removed tests are the `Visibility` ones (ADR-0015); "secret fields are not indexed"
  replaced by its opposite as FR-020 requires; the spec 004 delete-dialog text changed by FR-026; "Incluir…" locators
  scoped to their region
- [x] No `@pending`, `.skip`, `.only` or `@Disabled`; every spec 005 `@ui` scenario is cited by a Playwright spec

## 3. Scope discipline

- [x] Allowed files enforced by the hook; orchestrator-only files (spec, plan, tasks, US-033, roadmap) changed in docs commits
- [x] Nothing out of scope (no PC/organization deletion, no `@` mentions, no "who knows it", no portrait)
- [x] No new dependencies

## 4. Findings

| # | Severity | File:line | Finding | Suggested fix |
|---|----------|-----------|---------|---------------|
| F1 | minor | `web/src/features/npcs/AttitudeBlock.tsx:108-111,141` | Sibling of 51cfa87: rows copy the cached attitude once; if the PUT ends after the sheet is closed, the reopened sheet is seeded from the stale cache and a new value would PUT the old note. Same "copy once" pattern in `NpcSheet.tsx:79`, `PcSheet.tsx:85`, `OrgSheet.tsx:78` (pre-existing since spec 004) | Update both caches or refetch all; or render only fresh data; add a close-before-save test |
| F2 | minor | `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/SearchPerformanceTest.kt:136` | NFR-004 seeds 2,000 entities in one transaction (one compact FTS5 index); real use commits per write; may understate latency with the secret query at ~197 ms | Seed in batches, or measure after per-write commits; watch CI time |
| F3 | minor | `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/CompositionTest.kt:79` | Named "in the same transaction" but only checks the final state; no test that a failing reindex rolls back the membership or rename (FR-023, ADR-0010) | Test with a throwing reindexer |
| F4 | nit | `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Composition.kt:157` | `inCampaignTransaction` is production code used only by the performance test | Leave, or move seeding to a fixture |
| F5 | nit | `features/search/src/test/kotlin/io/github/ertyio/suiterol/features/search/SearchEntitiesTest.kt:145` | `assertEquals(2, … .size - 1)` hides the intended count of 3 | Assert 3 or the refs |
| F6 | nit | `web/src/features/npcs/FrequentedLocations.tsx:22-25` | KDoc says "A location is never created from here", untrue after FR-027 | Update the comment |

## 5. Cross-check with implementer report

- T05 medians (125/161/114/123/167/197 ms) match the test's design (3 warm-ups, median of 10, real routes); seeding without
  one transaction took 155 s, which is why F2 matters.
- T01-T08: no claim contradicted by the diff; T05 constructor changes and the spec 004 test edits (T03, T07) follow the new
  behaviour; nothing weakened.
- `scripts/test.sh all`, `acceptance` and `e2e` not re-run; relies on the orchestrator's green run at build-done.

## Agent-introduced assumptions

- F1's failure needs the save to finish after the sheet closes; inferred from TanStack Query's default
  `refetchType: "active"`, not reproduced by the reviewer.
- F2 assumes per-write commits give slower FTS5 queries; not measured by the reviewer.

## 6. Orchestrator's resolution

| # | Resolution |
|---|------------|
| F1 | Fixed. Reproduced first with failing Vitest tests (`AttitudeBlock.test.tsx`, new `NpcSheet.test.tsx`: close the sheet while the save is pending, reopen, expect the saved text). The attitude rows and the four sheets (NPC, PC, organization, location) now wait for a read made after opening (`isFetchedAfterMount`) before seeding their state. |
| F2 | Fixed in the test: seeding in batches of 10 iterations per transaction (~100 commits). Medians unchanged: 124/159/114/123/164/195 ms. CI time still to watch (plan §5). |
| F3 | Fixed: `ReindexRollbackTest` (real SQLite) — a failing reindex leaves no membership, keeps a membership being removed, and keeps the old organization name. |
| F4 | Kept: the performance test needs batched transactions; it is a small, documented method. |
| F5 | Fixed: asserts 3. |
| F6 | Fixed: the KDoc mentions FR-027. |

Verification after the fixes: `scripts/test.sh all` and `scripts/test.sh e2e` (results in the commit of this report).
