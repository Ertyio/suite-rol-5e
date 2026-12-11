---
spec: "014"
task: all
reviewer_model: claude-opus-5-5
branch_reviewed: spec/014-world-concepts (cp/014-world-concepts/plan-approved..cp/014-world-concepts/build-done = 20d920a)
verdict: approved
date: 2026-12-11
---

# Review — Spec 014 / all

> Written by the reviewer (read-only); saved by the orchestrator, who adds section 6 (resolution).

## 1. Spec conformance

| Requirement | Covered by scenario | Implemented | Notes |
|-------------|---------------------|-------------|-------|
| FR-001-FR-004 | yes (WC @api + @ui) | yes | Sheet order matches FR-004 (`ConceptSheet.tsx:198-218`); the ten starting types come first (`ConceptTypes.kt`) |
| FR-005-FR-008 | yes (WC) | yes | Free relations only; badge and filter "Concepto"; `worldConcepts` count; flat impact; the delete runs in one transaction (`Deletion.kt`) |
| FR-009-FR-012 | yes (CK) | yes | `BLOCK_TEXT_MAX = 20_000` is in `knowledge`; the PC's button acts only on classes; the 4-source outlines cover 20 000 and 20 001 |
| FR-013-FR-014 | yes (AB) | yes | Core `ABOUT` targets as in plan §2.1; impact counts; items stay after a delete |
| FR-015-FR-016 | yes (SP) | yes | `UpdateCharacterClass` patch; groups, "Añadir…", "×" with confirmation, create from the selector |
| FR-017 | yes | partly | Server check and class-sheet selectors are correct. The relation dialog hides the category; it does not show the class disabled with its reason (finding 1) |
| FR-018-FR-020 | yes (SP) | yes | Eighth kind, both readings, filter; nothing inherited; deleting a class removes its specializations |
| FR-021-FR-025 | yes (F2) | yes | `formato: 2`, v1 still imports, cycle and self errors, round trips. The `format/v1/` diff is empty |
| NFR-001-NFR-003 | arch/unit/migration | yes | No feature-to-feature imports; `core/**` changes are only plan §2.1; only new migration `10.sqm`; 409 `cycle` extension |
| NFR-004 | perf test | yes | `SpecializationPerformanceTest` 200 ms, 3× on CI; T03 measured 41 ms locally |
| NFR-005-NFR-007 | @ui keyboard, licences | yes | No new dependency |
| NFR-008 | owner's test | yes | Result recorded in spec.md §5 |

- [x] Every owner answer in `decisions.md` is fulfilled by its FRs and the code, as the owner meant it
- [x] Every case of the DM walkthrough runs as a `@ui` scenario (`concepts.spec.ts:507`, `:599`; `specializations.spec.ts:378`)

## 2. Test quality

- [x] Every scenario fails if the behaviour is removed. Spot-checked: the cycle path order, the "offered" vs "pressed" check of the relation dialog, and the cycle-option `aria-disabled` check with no PUT sent.
- [x] Edge cases from the spec are tested: diamond, indirect cycle, self, 20 000 / 20 001, v1 import, a reference to an absent file.
- [ ] Coverage thresholds (`scripts/test.sh coverage`): not run by me.
- [x] No test was weakened, skipped or deleted. Changed expectations follow FR-021 (`formato: 2`/`3`) and the new counts (7→8 kinds, content lines). 3ca3bc2 and 3cd5325 make tests stricter.

## 3. Scope discipline

- [x] Task commits stayed in their Allowed files (T01-T05 checked by commit). Orchestrator commits were outside them, see 3b8e354 and 920a82b.
- [x] Nothing from "Out of scope" was implemented: no list filter, aliases, objects or "Añadir relación" on sheets.
- [x] No new dependencies. Every new source file has an SPDX header.

## 4. Findings

| # | Severity | File:line | Finding | Suggested fix |
|---|----------|-----------|---------|---------------|
| 1 | minor | `web/src/features/relations/typedPair.ts:146-156` | FR-017 says that in the selectors of FR-018 a cycle-closing class "is shown disabled with «Crearía un ciclo…»". The dialog instead leaves "es especialización de" out of the categories and gives no reason. The approved scenario "Categoría básica…" says "no se ofrece", so the spec and the feature file disagree. | Ask the owner: change the FR-017 wording to match the feature, or show the reason in the dialog |
| 2 | minor | `scripts/test.sh:79-100`, `CLAUDE.md:131` | 920a82b (the `web-deps` step) changes tooling and CLAUDE.md on the spec branch. Plan §6 says "No CI, `scripts/` … changes". The change itself looks sound: it fails clearly when the Node version is wrong. | Get owner approval or record it in the plan. Mention it in the PR |
| 3 | minor | `docs/discussion/stories/US-035…md:4`, `US-037…md:4` | Stories are still `in-spec`. Roadmap row 11 and owner note L02 (spec §2, plan §7) are not done in the range. | Orchestrator: do them before `merged` |
| 4 | minor | `tests/acceptance/features/character-classes/specializations.feature:166` | The title says "desde Es especialización de", but the steps create the class from "Especializaciones". No `@ui` test creates a class from "Es especialización de". It is the same component, so the risk is low. | Rename the scenario, or add that path to the e2e |
| 5 | minor | `features/concepts/.../domain/ConceptTypes.kt:22` | When two spellings differ only in case or accents, `variants.min()` keeps the lexicographically smallest. Plan §2.2 says "first spelling kept". | Keep it and note it, or keep the first one seen |
| 6 | info | `decisions.md` walkthrough 3 | The reason text there has no «» quotes; FR-017 and the code use «». The code follows the FR. | None |

Orchestrator merge commits judged:

- **3b8e354** (the org/location porting no longer checks the block against 10 000): correct and has tests. It changes `features/organizations` and `features/locations` main code, which no task was allowed to touch. It was reported by T02.
- **3ca3bc2**: valid under FR-021.
- **859acc7**: makes an existing locator stricter, no weakening.
- **3cd5325**: fixes the step and restores the filtered check.
- **7b9cbfc**: compile fix after T03 added two counts.

## 5. Cross-check with implementer report

- The reports match the diff: T02's flat concept impact, T03's 41 ms and its edit of the class "Trata de" scenario (the T01 version could not pass), and T05's dialog test of "offered" vs "pressed".
- T01 and T03 found that the "Entidad" filter splits on the first space. The orchestrator fixed this in 3cd5325.
- T02's out-of-scope note became 3b8e354.
- T04 notes that the "×" on a type pill is `aria-hidden`, so types are removed by keyboard with Backspace. NFR-005 is still met.

Checks run by the reviewer: `scripts/test.sh` (fast): OK; `scripts/test.sh acceptance`: OK, but up to date from a cached run, so it did not run again; `git diff … -- format/v1/`: empty. Not performed: `e2e`, `coverage`, `all`; the CI run of 20d920a.

## 6. Resolution (orchestrator, 2026-12-11)

| # | Resolution |
|---|---|
| 1 | Owner (AskUserQuestion, 2026-12-11): "Ajustar la spec (Recomendado)". FR-017 now says the relation dialog does not offer the category for a cycle-closing pair; the reason is shown in the class-sheet selectors only. No code change. |
| 2 | Owner-approved: the owner asked for the `scripts/test.sh` web-dependencies fix in chat (2026-12-10) and confirmed it before it was made (2026-12-11), as its own `fix(scripts)` commit on this branch. Recorded here and in the PR. |
| 3 | Done: US-035 and US-037 `done`, roadmap row 11 marked done; owner note L02 closed (end-of-M1a notes, outside the repository). |
| 4 | Fixed: the scenario is renamed "Crear un oficio desde Especializaciones", as its steps do, in the feature file, spec §6, plan §8 and the e2e comment. |
| 5 | Owner (AskUserQuestion, 2026-12-11): keep the first spelling used, and note it for the end-of-M1a review. Fixed: `distinctTypes` returns the types in order of first use (oldest concept first) and suggestions and new writes keep the first of the variants; regression tests in `WorldConceptUseCasesTest` and `SqliteWorldConceptRepositoryTest`. |
| 6 | No change: the code and FR-017 use «»; the walkthrough is the owner's prose. |

## Agent-introduced assumptions

- (Reviewer) Finding 1 is counted as minor, not major, because the approved `.feature` file already encodes the behaviour that was built.
- (Reviewer) "Task commits" means the commits identified by their `Refs` and author model; 2dfa560 (merging the session branch into a task branch) is treated as neutral.
