---
spec: "009"
task: all
reviewer_model: claude-opus-5-5
branch_reviewed: spec/009-free-relations
verdict: approved   # approved | changes-requested | rejected
date: 2026-12-07
---

# Review — Spec 009 / all

Range: `cp/009-free-relations/plan-approved..cp/009-free-relations/build-done` (92ecb67).

## 1. Spec conformance

| Requirement | Covered by scenario | Implemented | Notes |
|-------------|---------------------|-------------|-------|
| FR-001 | yes | yes | Six types (`requireAny`), unknown end 404, campaign isolation |
| FR-002 | yes | yes | `same-entity` checked before the transaction; duplicate uses the `NameKey` label key plus a partial unique index; case/accent and opposite-direction scenarios |
| FR-003 | yes | yes | 80 boundary, trim, blank inverse = none; REST rejects line breaks (plan §9 T03) |
| FR-004 | yes | yes | Categories 1-40, deduplicated by key; validity default UNSPECIFIED; draft, description and highlight |
| FR-005 | yes | yes | `updatedAt` on every write; "updatedAt posterior" and order-by-change scenarios |
| FR-006 | yes (@ui) | yes | Nav entry after "Información"; `connected-world.spec.ts` list extended |
| FR-007 | yes (@ui) | yes | `RelationHeader`/`RelationRow`: star, linked ends with badges, chips, marks, body "Desde X: …" |
| FR-008 | yes | yes | Pair in either order (SQL), reading from the filtered entity (`readRelation`), URL params, 400 on a bad validity |
| FR-009 | yes (@ui) | yes | `initialSourceId` |
| FR-010 | yes | yes | `freeRelationOrder`; both empty texts |
| FR-011 | yes (@ui) | yes | `canSave` needs only the two ends and the label; "Enriquecer" folded |
| FR-012 | yes | yes | `fromOtherEnd` swaps the ends and the labels; `no-inverse-label`; duplicate rule applied to the result; ends disabled; auto-open |
| FR-013 | yes | yes | Optimistic star plus PATCH `highlighted` |
| FR-014 | yes | yes | `DeleteRelationDialog` shows the header, then deletes |
| FR-015 | yes | yes | Contains, accents, most used, `pairedWith` hint; a suggestion fills only its own field; max 10 (plan §9) |
| FR-016 | yes | yes | The twelve, then the campaign's own alphabetically; existing spelling reused; an unused category disappears |
| FR-017 | yes | yes | Four rules by direction; "conoce"/"opera en" covered only by Vitest (plan §9); hint shown only when creating (T04 assumption) |
| FR-018 | yes | yes | Decorator on `indexEntity`; labels read from each end; names and description not indexed; " \| "; fuzzy matches ignore `relations` |
| FR-019 | yes | yes | Impact on all six routes; `RemoveEntityLinks` deletes the categories and reindexes the other ends (see F1) |
| FR-020 | yes (@ui) | yes | `similarLabel` reads from "Desde"; skips equal texts and itself; only the first match shown |
| NFR-001 | arch tests | yes | No feature imports another; SQL only in `persistence-sqlite`; ports wired in `apps/api` |
| NFR-002 | unit | yes | Only `LinkKind.FREE_RELATION`, KDoc, `.api` and `MODULE.md` |
| NFR-003 | Migration7Test | yes | `7.sqm` new; 1-6 untouched; the v6 database keeps all types and kinds |
| NFR-004 | perf test | yes | 3× on CI; T03 local medians 174/5/2 ms |
| NFR-005 | drift checks | yes | `Uuid.generateV7` in the use case; Problem Details; OpenAPI and schema regenerated |
| NFR-006 | @ui keyboard | yes | Keyboard e2e (race fixed in ca86419) |
| NFR-007 | licence check | yes | No new dependency (no change to `package.json`, `libs.versions.toml` or build files) |
| NFR-008 | — | not verified | CI run not checked by the reviewer |
| NFR-009 | manual | yes | Recorded as passed in spec §5/§10 |

## 2. Test quality

- [x] Discriminating overall. "Leer … no cambia la búsqueda" would also pass without the reindex on invert, but the
  invert cannot change the indexed labels anyway; the reindex is checked by the unit test "an edit reports both ends,
  also when inverted". The FR-020 e2e self-comparison step cannot fail (the label is equal to itself), but the
  exclusion is covered by `relationText.test.ts:100` and `RelationsPage.test.tsx:572`.
- [x] Edge cases tested: duplicate ignoring case and accents ("Protegé a"/"PROTEGE A"); reading from the other end
  without an inverse (400); other end's name not indexed; description not indexed; deletion reindexes the other
  end; categories deleted with the relation and its ends (repository test, "desaparece de las sugerencias"). Gap:
  the impact count for 4 of the 6 types and for `contained=DELETE` (F1).
- [ ] Coverage thresholds: `scripts/test.sh coverage` is not run (no such level). Ran `scripts/test.sh` (fast): all
  PASS, exit 0. Ran `acceptance`: PASS, exit 0 (1 s, likely the Gradle up-to-date cache). Not run: `web`, `e2e`
  (dev server on 4815/5173), `mutation`.
- [x] Nothing weakened, skipped or deleted. `Migration6Test` drops a pinned `7L` that repeats the assertion on the
  line above; `Migration3Test` adds the 9 new columns; `connected-world.spec.ts` adds "Relaciones" to the exact
  list. The invert unit and acceptance tests were rewritten to match FR-012 as the owner changed it, and a
  `NoInverseLabel` test was added.

## 3. Scope discipline

- [x] Allowed files respected: T01 e10c389, T02 7489eb7, T03 270ba22, T04 72bcff5 (`deletion.feature` allowed) and
  T05 847d357 stay inside their Allowed files. ca86419 and the spec/plan/tasks/feature commits (2d1e2a8 etc.) are
  the orchestrator's.
- [x] No Out-of-scope work: no relations on the sheets, no typed links in the section, no `@` in the description
  (`RichTextEditor` without `campaignId`), no export.
- [x] No new dependencies. SPDX headers are on every new source file. `core/**` changed only as in plan §2.1. Every
  write and the reindex of both ends run inside one `inTransaction` (create, update, delete, `RemoveEntityLinks`).
  The decorator only reads (`FreeRelationLabels`), so it cannot recurse.

## 4. Findings

| # | Severity (blocker/major/minor) | File:line | Finding | Suggested fix |
|---|--------------------------------|-----------|---------|---------------|
| F1 | minor | `adapters/rest/.../DeletionRoutes.kt:153-341`; `deletion.feature:487` | `links.freeRelations` is tested only for the NPC and organization impact routes. The PC, location, information and class routes, and the `contained=DELETE` descendants branch, have no test. | Add an `@api` outline over the six types, plus one location scenario with `contained=delete` |
| F2 | minor | `DeletionRoutes.kt:71`; `MentionUseCases.kt:246` | Two sources for one count: `LinkImpact.freeRelations` is computed but unused, and REST hard-codes 0 and then overrides it with `CountFreeRelations`. An impact route that forgets `withFreeRelations` would silently report 0. | Use one source (drop `LinkImpact.freeRelations` or map it), or cover it with F1's outline |
| F3 | minor | `specs/009-free-relations/plan.md:117`; `US-018-create-free-relations.md:4` | Plan §2.5 still says "Invertir sentido", and US-018 is still `in-spec` (spec §2: `done` when implemented). | Update plan §2.5, and set US-018 to `done` at the end, as plan §7 says |
| F4 | minor | `web/src/features/search/SearchOverlay.test.tsx:89` | T04 reports an intermittent failure under load, not proven on the base commit and not fixed in the range. CLAUDE.md requires intermittent failures to be fixed at once. | Small task: reproduce it and fix the wait, or confirm it is the known 5 s Vitest timeout |

## 5. Cross-check with implementer report

The reports match the diff: T01 made no exhaustive-`when` fixes and changed only the two migration tests; T03's REST
rejection of line breaks and fuzzy exclusion are recorded in plan §9; T04 added the `any` kind and kept `entity`;
T05 swaps the dialog labels with "fields override" in the same PATCH. The T03 report counts 7 `@T03` search
scenarios; one became `@T05` in 2d1e2a8, which is consistent. Missing from the reports: none of them notes F1
(untested impact routes).

## 6. Resolution (orchestrator, after the review)

- F1: new `@api` outline "El resumen de cada tipo cuenta sus relaciones libres" (PC, location, organization,
  information, class) and the scenario "El resumen de una ubicación con sus contenidas cuenta también sus relaciones
  libres" in `deletion.feature`; both pass.
- F2: covered by F1's outline, as the finding allows: a route that forgot `withFreeRelations` now fails a scenario.
  `LinkImpact.freeRelations` is kept.
- F3: plan §2.5 updated; US-018 `done`; spec `implemented`; roadmap marks spec 6 as done.
- F4: not reproduced (8 runs of the three files with 40 CPU-bound processes, 0 failures). The likely cause is that
  `vi.waitFor` waits 1 s by default, while Testing Library waits 5 s (`asyncUtilTimeout`). The 24 `vi.waitFor` calls
  of `SearchOverlay`, `AttitudeBlock` and `NpcSheet` tests now use Testing Library's `waitFor`. No assertion
  changed; `scripts/test.sh web` and the fast level pass.

## Agent-introduced assumptions

- The severities are the reviewer's.
- The reviewer assumed, without tracing it end to end, that deleting a location with its descendants runs
  `RemoveEntityLinks` for each descendant (the spec 007 path).
- The reviewer assumed that the 1 s acceptance PASS reflects a Gradle cache of the same inputs.
- The F4 cause is an inference of the orchestrator, not a reproduction.
