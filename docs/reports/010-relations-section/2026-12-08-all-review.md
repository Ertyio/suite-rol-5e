---
spec: "010"
task: all
reviewer_model: claude-opus-5-5
branch_reviewed: spec/010-relations-section
verdict: changes-requested   # approved | changes-requested | rejected
date: 2026-12-08
---

# Review — Spec 010 / all (cp/010-relations-section/plan-approved..build-done)

> Written by the reviewer agent (read-only); saved by the orchestrator. Resolution of each finding at the end.

## 1. Spec conformance

| Requirement | Covered by scenario | Implemented | Notes |
|-------------|---------------------|-------------|-------|
| FR-001, FR-002 | yes | yes | seven kinds, no mentions or "Sobre"; filled chip with icon; attitude value on the chip |
| FR-003 | yes | yes | typed link grouped by its pair (unordered) in `RelationRowUseCases.kt`; whole line read from the filtered entity |
| FR-004 | yes | yes | "Clase" in the URL; category options follow "Clase"; a typed-kind filter gives own rows (plan §9 **New**) |
| FR-005, FR-006 | yes | yes | typed-only rows count as "Sin indicar", dated by their newest link; "dentro de" dated by the location |
| FR-007, FR-008, FR-009 | yes (`@ui` + Vitest) | yes | the "dentro de" rule is checked by Vitest only (F4) |
| FR-010 | yes | yes | needs at least one word in a reading |
| FR-011 | yes | partly | met for new campaigns; not for campaigns indexed under spec 009 (F1) |
| FR-012 | yes | yes | 12 typed writers, 3 free writers, rename/disambiguator, location create-inside/move/MOVE_UP, deletion |
| NFR-001 | arch tests | yes | no cross-feature imports; `core/**` untouched; SQL only in `persistence-sqlite` |
| NFR-002 | yes | partly | `8.sqm` new; `1.sqm`-`7.sqm` unchanged; the rebuild after migration is fragile (F2) |
| NFR-003 | perf test | yes | 300 ms limits; 3× via `CI=true`; the split into three blocks changes no limit |
| NFR-004 | drift check | yes | contract regenerated |
| NFR-005 | yes | yes | keyboard scenarios for the section and the dialog |
| NFR-006 | — | yes | no new dependency |
| NFR-007, NFR-008 | CI / owner | — | CI green on 19dbe72; manual test recorded as passed |

## 2. Test quality

- [x] Every scenario fails if the behaviour is removed (exception: F4)
- [x] Edge cases from the spec are tested
- [ ] Coverage thresholds met: not checked (no `coverage` level)
- [x] No test was weakened, skipped or deleted; the spec 009 FR-018 tests were rewritten for FR-011

## 3. Scope discipline

- [x] Only "Allowed files" were modified in the T01-T05 commits (orchestrator commits: F5)
- [x] Nothing from "Out of scope" was implemented
- [x] No new dependencies

## 4. Findings

| # | Severity (blocker/major/minor) | File:line | Finding | Suggested fix |
|---|--------------------------------|-----------|---------|---------------|
| F1 | major | `features/search/src/test/kotlin/io/github/ertyio/suiterol/features/search/SearchEntitiesTest.kt:360`; `specs/010-relations-section/plan.md:315` | Campaigns indexed under spec 009 keep the `relations` field in `search_entry`, searchable until each entity is reindexed: FR-011 not met for them; the owner never decided it | Drop the field when the relation index is built for an old campaign; check it in the migrated-campaign test |
| F2 | major | `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Composition.kt:272-284` | The rebuild depends on the in-memory connection: a migration through `OpenCampaign` or `GetCampaign`, a campaign switch, a stop or a failing `rebuild()` (marker set first) leaves the relation index empty for good | Make the rebuild durable (data-based or a stored marker set only after success); tests for those paths |
| F3 | minor | `specs/010-relations-section/plan.md:91,156` | §2.1 and §2.7 still describe the superseded behaviour | Annotate the superseded text, point to §9 |
| F4 | minor | `tests/acceptance/features/relations/relations-section.feature:474` | "No se ofrece dentro de a una ubicación con padre" is tagged `@FR-007` but tests the hierarchy, not the offer (Vitest only) | Retag, or record in plan §8 that Vitest covers the offer |
| F5 | minor | `CLAUDE.md`, `docs/templates/spec.md`, `scripts/check-docs.sh` (01e3518) | A process change outside spec 010 merges inside its PR | Mention it in the PR body |
| F6 | minor | `specs/010-relations-section/tasks.md` | Tasks `done` with no "Done when" box ticked | Tick the verified boxes |

## 5. Cross-check with implementer report

- T01 lists 15 writers that call `RelationsChanged`; the diff matches; T03 adds rename, move, create-inside and deletion.
- T03 gives the unfiltered list at 253 ms locally (limit 300): a narrow margin, worth watching.
- T03's two blockers were fixed by the orchestrator in 4248fb1 and extended by T04; both assert FR-011, not weakened.
- T05's changed counts in `ListRelationRowsTest` match the owner's FR-003 change.
- No report mentions F1's effect on spec 009 campaigns.
- Reviewer runs: `scripts/test.sh` 0, `scripts/test.sh acceptance` 0 (mostly cached); `e2e` not run.

## Agent-introduced assumptions

- "Migrated campaign" (FR-011) includes spec 009 databases (gives F1 its severity).
- A user can reach `GET /campaigns/{id}` (delete dialog) before any campaign-scoped request (the path behind F2).

## Resolution (orchestrator)

- F1, F2: task T06.
- F3, F4, F5, F6: fixed by the orchestrator.

## Re-review after T06 (cp/010-relations-section/build-done..648f1a8)

> Reviewer agent, read-only; saved by the orchestrator. **Verdict: approved.** F1 and F2 are fixed.

- F2: the first use of each connection checks the data (`wiringOf`, `RelationIndexing.buildIfMissing`); `checkedFor`
  is set only after success; every path (open, details, switch, restart, failed rebuild) builds the index on the next
  use; one `SELECT EXISTS` per connection; `wiringOf` runs under the `withCampaign` lock.
- F1: the rebuild removes the `relations` field in the same transaction; spec 009 wrote it only with a free relation,
  so every campaign that has it also rebuilds.
- Tests: each new test fails without its behaviour; the deleted `Migration8Test` test covered the removed
  `migratedFrom`; the `SearchEntitiesTest` rewrite was required by FR-011.

| # | Severity | File:line | Finding | Suggested fix |
|---|----------|-----------|---------|---------------|
| F7 | minor | `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Composition.kt:299` | In `inCampaignTransaction` the rebuild joins the outer transaction while `checkedFor` is set before `block`: a rollback empties the index for good (test-only path) | Check before the outer transaction |
| F8 | minor | `Composition.kt:283-285` | A rebuild that keeps failing makes every request of the campaign fail; the owner never decided it | Ask the owner |
| F9 | minor | `CompositionTest.kt:470`; `SearchEntitiesTest.kt:364` | The empty-campaign half of the "not rebuilt" test also passes with a rebuild; the `SearchEntitiesTest` rewrite exercises the fake store (the real removal is in `SqliteSearchIndexStoreTest`) | Optional |

Reviewer's assumptions: spec 010 builds before T06 exist only in development, so their campaigns need no old-field
cleanup; `inCampaignTransaction` is test-only; spec 009 removed the field with an entity's last free relation
(inferred).

### Resolution (orchestrator)

- F1, F2: fixed by T06 (a7d0216, merged in 648f1a8); fast, `acceptance` and `e2e` exit 0 after the merge.
- F7: fixed by the orchestrator: the check runs before the outer transaction; new test "a rolled back campaign
  transaction keeps the rebuilt relation index" fails without the fix (1 of 16) and passes with it; `apps/api` and
  fast exit 0.
- F8: owner (2026-12-08): keep failing; the request returns an error and the next one retries. No change.
- F9: accepted as is: the built-index half and `SqliteSearchIndexStoreTest` cover the behaviour.
