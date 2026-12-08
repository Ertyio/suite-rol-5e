---
spec: "012"
task: all
reviewer_model: claude-opus-5-5
branch_reviewed: spec/012-campaign-images (cp/012-campaign-images/plan-approved..cp/012-campaign-images/build-done)
verdict: approved
date: 2026-12-08
---

# Review: Spec 012 / all (campaign images)

> Written by the reviewer (read-only); saved by the orchestrator, who added section 7 (resolution).

## 1. Spec conformance

| Requirement | Covered by scenario | Implemented | Notes |
|---|---|---|---|
| FR-001/004 | yes | yes | Magic bytes; name from the last path segment, extension dropped, cut to 120, empty becomes "Imagen"; stored at `<folder>/images/<id>.<ext>` |
| FR-002 | yes | yes | 415 and 413; folder count 0 checked with a positive control (1 after upload). Exactly 10 MiB gives 200, +1 byte gives 413 (ImageRoutesTest:196) |
| FR-003 | yes | yes | SHA-256 with a unique column; the dialog path makes the duplicate the portrait (walkthrough 3 e2e) |
| FR-005/010 | yes | yes | Sizes 96/28/20 asserted by bounding box; images decode (naturalWidth > 0); in-app navigation, no reload |
| FR-006-009 | yes | yes | Dialog, filter (NFD), viewer with "Cambiar"/"Cerrar"/Esc/outside click, "Quitar retrato" only on one entity |
| FR-011-013 | yes | yes | Nav entry after "Relaciones"; multiple upload, one file at a time; rename in place; delete in one `TransactionRunner` call (DeleteImage), file deleted after commit |
| FR-014 | yes (@api) | yes | `DeleteEntityDialog` untouched by the diff; no new scenario asserts the dialog text |
| FR-015/016 | yes | yes | 404 across campaigns (content, delete, portrait); the campaign folder is removed; no describer and no search document |
| NFR-001 | arch tests | yes* | `core/**`: only `EntitySummary` plus the `.api` dump. No feature imports another. *See F1/F2 |
| NFR-002/003/005/007 | tests | yes | Only `9.sqm` added; nosniff, ETag/304, `../` name stays a label; slugs `unsupported-media-type`/`payload-too-large`; no change to package.json, lockfile or libs.versions.toml |
| NFR-004 | perf test | yes | Medians in T01 report: 94/10/5 ms. `loading="lazy"`; `Cache-Control: private, max-age=31536000, immutable` |
| NFR-006 | yes | yes | Portrait controls, grid, menu, rename and delete are reached with Tab (`tabTo`) and Enter/arrows (F5) |
| NFR-009 | n/a | recorded | Spec §5 holds the owner's result |

- [x] Every owner answer in `decisions.md` (I01-I09, US-016) is fulfilled as the owner meant it
- [x] Walkthrough cases 1-4 run as `@ui` tests (portraits.spec.ts, images.spec.ts) and follow the cases screen by screen

## 2. Test quality

- [x] The scenarios would fail without the behaviour: folder counts have positive controls, images actually decode, src checks the id
- [x] Edge cases tested: 10 MiB / +1, duplicate in the dialog, an image in use cleared everywhere, cross-campaign 404, port failure in DeleteImage
- [ ] Coverage: `scripts/test.sh` has no `coverage` level, so this was not checked
- [x] No test was weakened. Orchestrator change in contextual-navigation.spec.ts: two assertions became one `expect.poll`, the same check made robust; the only step-text change in portraits.feature is a step fix

## 3. Scope discipline

- [x] Only Allowed files changed (T04 touched T03 files inside `web/`, as its report says). Orchestrator edits: entity-graph.api, @pending removal, one step text, tooltip test
- [x] Nothing from spec §3 was implemented (no portraits in search, selector or create forms)
- [x] No new dependencies. All commits are signed

## 4. Findings

| # | Severity | File:line | Finding | Suggested fix |
|---|---|---|---|---|
| F1 | minor | adapters/persistence-sqlite/.../images/SqliteImageStore.kt:22; apps/api/.../ImageWiring.kt:24 | The adapter does not implement `ImageRepository`; a mapper in `apps/api` does. No rule is broken, but it breaks the pattern of every other repository and of plan §2.5. | Add `:features:images` to persistence-sqlite's build file, turn the store into `SqliteImageRepository : ImageRepository`, delete the mapper. |
| F2 | minor | apps/api/.../ImageWiring.kt:36-38 | `PortraitUsesOverRepositories` depends on the concrete `SqliteNpcRepository`/`SqlitePcRepository`, although the methods it calls are on the ports. | Type the parameters as the ports (with F1). |
| F3 | minor | web/src/components/CommonKnowledgeBlock.tsx:134-149 | The list of PCs assigned to common knowledge shows no 20 px portrait (`BlockAssigneeDto` lacks it). | Owner decides whether this list is a group row; if so it needs a DTO field plus the UI. |
| F4 | minor (UI-only) | web/src/features/images/ImageCard.tsx:73-95; DeleteImageDialog.tsx:44 | "Usada por:" and "Es el retrato de:" show names without the disambiguator. | Owner: end-of-M1a review or fix now. |
| F5 | minor | web/e2e/portraits.spec.ts:409 | The keyboard test reaches the NPC list link with `link.focus()`. | Use `tabTo`. |
| F6 | minor | web/e2e/contextual-navigation.spec.ts:109 | A local copy of `tabTo` remains although the helper lives in `keyboard.ts`. | Import it. |
| F7 | minor | docs/discussion/stories/US-016-attach-campaign-images.md:4 | The story is still `in-spec`. | `done` before `merged`. |

## 5. Cross-check with implementer reports

- T01: the DTO list, the contract description, the medians and the F1 deviation match the diff. `BlockAssigneeDto` is the only DTO not covered (F3).
- T03/T04: components and assumptions match the code. Texts invented by the agents and recorded only in the reports: "Ninguna imagen coincide", "No se pudo guardar el retrato", "Ver <name> en grande", "Nombre de la imagen", the "⋮" menu button.

## 6. Checks run (worktree at build-done)

- `scripts/test.sh` exit 0; `scripts/test.sh acceptance` exit 0; `scripts/test.sh e2e` exit 0.
- `scripts/test.sh all`: fast, e2e and gradle-mutation PASS; web-mutation (Stryker, report-only) had not finished at hand-back.
- Not performed: an independent cold run; coverage (no level exists).

## 7. Resolution (orchestrator, 2026-12-08)

- F1, F2: fixed. `SqliteImageRepository` implements `ImageRepository` (persistence-sqlite depends on `:features:images`, as on every other feature); the mapper is gone; `PortraitUsesOverRepositories` takes the `NpcRepository`/`PcRepository` ports (its file is renamed after the class).
- F3, F4: the owner chose to note both for the end-of-M1a review (`owner-notes.md`); not changed here.
- F5, F6: fixed in the e2e specs.
- F7: US-016 is `done`.
- Found while verifying the fixes: `ImagesPage.test.tsx` failed intermittently (about 1 run in 3, also on a quiet machine). Causes: the menu helper picked the last "Eliminar" in the page, which could belong to a menu still fading out; a click on the menu button could land while the page redrew and leave the menu closed; and the menu's name did not always resolve after a redraw. The helper now waits until no older menu is in the page, clicks only while the button is collapsed and uses the only open menu. 8 full Vitest runs in a row pass.
- After the fixes: `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0.

## Agent-introduced assumptions

- The reviewer judged that the common-knowledge assignee list may count as a "sheet group row" (F3) and left the decision to the owner.
- The reviewer rated F1 minor and recommended fixing it now (build file and wiring only).
- The reviewer took the global lock in `CampaignDatabases.withCampaign` as ruling out racing duplicate uploads.
