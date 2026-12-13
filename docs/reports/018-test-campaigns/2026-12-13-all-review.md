---
spec: "018"
task: all
reviewer_model: claude-opus-5-5
branch_reviewed: spec/018-test-campaigns (cp/018-test-campaigns/plan-approved..cp/018-test-campaigns/build-done, 33260d7)
verdict: changes-requested
date: 2026-12-13
---

# Review — Spec 018 / all

> Written by the reviewer agent (read-only); saved by the orchestrator unchanged. The last section is the
> orchestrator's.

## 1. Spec conformance

| Requirement | Covered by | Implemented | Notes |
|---|---|---|---|
| FR-001-FR-003 | `TestCampaignFilesTest` | yes | 425 entities + `Campaña.md`; my own script and the packer give the same counts |
| FR-004, FR-005 | same + README | yes | README link counts equal the packer's output (218/167/156…) |
| FR-006 | owner's review | pending | — |
| FR-007 | 14 `@api` + 2 `@ui` | yes | See F1, F6 |
| FR-008, FR-009 | scenario, `CampaignPackerTest` | yes | "No warning" does not see F1 |
| FR-010 | section present; owner | partly | Three statements do not match the importer: F1, F2 |
| FR-011, FR-012 | `MinimalPackageTest`, drift check | yes | The test reads the committed file, checks and imports it; see F9 |
| FR-013 | `CampaignGeneratorTest`, scenarios | yes | — |
| FR-014 | hash + equality | yes | Only `java.util.Random`, fixed instants, `TreeMap`, root locale. "Another seed": F4 |
| FR-015 | `missingCoverage`, scenarios | partly | `destacada_por` of a free relation is not guaranteed: F3 |
| FR-016 | `PackageWriterTest` | partly | A sibling `.tmp` file is overwritten: F5 |
| NFR-001-004 | `ToolsIndependenceTest`, round trip | yes | No new dependency; nothing shipped names `tools/` |

- [ ] Every owner answer is fulfilled: FR-010 is not yet (F1, F2). The guide and the content still await the owner (T01 `review`, T04 `in-progress`)
- [x] Both walkthrough cases run as `@ui`

## 2. Test quality

- [x] Cases 7 and 9 are **not weaker**. The old lines expected an item in "Mencionada en" that spec 007 FR-007 puts in "Información". Case 7 still asserts two mentions, the links and the relation after the move. Case 9 is stronger: each Maren must include her own source and exclude the others'
- [ ] Some checks can pass with the behaviour removed: F3, F4, F6
- [x] Edge cases: bounds, missing folder, unknown parent folder, overwrite, NFC
- [ ] Coverage thresholds: not run
- [x] No test skipped or deleted. Limiting the "one example per type" check to the per-type sections follows from FR-011

## 3. Scope discipline

- [x] Nothing from "Out of scope"; `format/v1/`, `core/**`, OpenAPI and dependency files untouched; SPDX on new Kotlin files; commits signed
- [x] Changed files match the tasks' "Allowed files" (checked by path, not per task branch)

## 4. Findings

| # | Severity | File:line | Finding | Suggested fix |
|---|---|---|---|---|
| F1 | major | `la-costa-rota/pnjs/`: Aldara Vallmar:32, Brannoch:35, Corvin Ledrán:38, Elira:47, Livia Ledrán:27, Odalys Brea:24, Ramón Tejo:32, Sabela Moritz:28, Vesna Luz:27; `FormatDocuments.kt:328`; `FormatGuide.kt:55` | Nine NPCs have a link inside `## Motivaciones`. That section is plain text (`NpcPorting.kt:236`, field `null`; spec 007 excludes it), so `PackageReader.convert` keeps the link raw and gives no warning. Opening Elira shows `[Corvin Ledrán](<Corvin Ledrán.md>)` in a textarea. FORMATO.md says any such link becomes a mention, so an external AI will repeat this | Write plain names in the nine files; add a `FileChecks` rule; say in FORMATO.md that `## Motivaciones` takes no mentions |
| F2 | major | `FormatGuide.kt:43-46` | (a) "Lo que solo debe saber quien dirige, en su `## Secreto (solo DM)`" is false for `pj`, `clase` and `informacion`. `MarkdownBody.parse` treats an undeclared heading as text: in a `clase`, a secret written after `## Conocimiento común` **becomes common knowledge**, with no warning. (b) "Dos del mismo tipo se separan con `distintivo`" is false for `clase` and `informacion`: the key is ignored with a warning, and two equal classes are rejected. (c) A `pj` has `## Descripción corta`; text under `## Descripción` at the start is dropped with a warning | Name the types that have each section or key, and say where a secret of a PC or class goes (an information item). Optional, other spec: warn on unknown `##` headings |
| F3 | minor | `GeneratedCoverage.kt:58`, `:115`; `PackageContent.kt:127`; `RelationPlanner.kt:22` | (a) `destacada_por` is searched in any key, so a typed link satisfies it. I generated packages: `small` seeds 3 and 4, and minimum counts with seeds 1, 2 and 4, have no free relation with it. (b) "A mention that follows the name" is also satisfied by the `### [Nombre](…)` headings of "Lo que sabe" | Fix one highlighted relation for the first PC; check inside `relaciones`; leave the copy headings out of `links`. The hash changes |
| F4 | minor | `CampaignGeneratorTest.kt:101-104` | `assertNotEquals(first, other)` always holds, because `Campaña.md` contains the seed. With a constant `Random` the test still passes | Compare without `Campaña.md`, ids and dates, e.g. the link targets |
| F5 | minor | `PackageWriter.kt:44-49`; `Cli.kt:21` | `save` writes `<target>.tmp` without checking. Reproduced: an existing `x.zip.tmp` was lost with `overwrite=false` (FR-016). With `overwrite=true`, an empty folder is replaced by the zip; a non-empty one gives a stack trace and leaves the `.tmp` | `Files.createTempFile` in the folder, delete on failure, refuse a directory, catch `IOException` |
| F6 | minor | `test-campaign.feature:183`; `test-campaign.spec.ts:83` | "la Compañía" is also part of the entity's name, so that search passes without aliases ("Tintados" does prove them). Walkthrough 1 opens the Orden from "Relaciones" without checking "reclama", which the walkthrough states | State that only "Tintados" proves the alias, or assert it on a unique one; assert "reclamada por" in the e2e |
| F7 | minor | `la-costa-rota/`: `informacion/El embargo empieza con la luna nueva.md`; `informacion/La deuda cambió de manos.md`; `pnjs/Maren (herrera).md:31` | Contradictions for the owner: (a) the title says the embargo starts at the new moon, but Elira, her key and her anvil are already under it; (b) Elira "no lo sabía" (the debt is Casa Ledrán's), but her motivation is to owe Corvin nothing; (c) the inverse label says Elira "enseñó a" Maren, the text says Maren learned in Elira's father's forge | Owner decides; e.g. "La subasta empieza…" |
| F8 | minor | `ToolsIndependenceTest.kt:74` | Only `core`, `features`, `adapters` and `apps` are read. A convention plugin in `build-logic/` that adds `:tools:` to every module would not be seen. None does today | Add `build-logic` and the root build file |
| F9 | minor | `FormatGuide.kt:152` | The minimal package uses the category `familia`; the app suggests `parentesco`, which the same document uses in its NPC example, and the owner prefers the app's categories | Use `parentesco` |
| F10 | minor | `tasks.md:127`; `spec.md:4` | T05 asks for one `large` run with check **and import** and its times. Only generation is recorded (T03: 599 ms), yet T05 is `done` | Run and record it; update the statuses at closing |

I read the header, description, common knowledge and secret of nearly all the files. Every link resolves, the 21 mentions with own text point to the right entity, and no secret appears in "Conocimiento común". "Escape de gas" against the collapse reads as a deliberate cover story.

## 5. Cross-check with implementer report

- T02 says FR-015 coverage "also asks `destacada_por`": true only for any link, not for free relations (F3). T02 already noted that case 8 proves the alias only for "Tintados" (F6).
- T03: package counts and "file untouched" are right for the target; the `.tmp` case is not mentioned (F5). Its locale and time-zone run was not repeated.
- Commit af61ae8 says the new mentions come "from entities that are not linked". In case 7 both sources are linked (Iriel `conoce`, Ysolt by a free relation); the assertions are still valid.

## Not checked / Agent-introduced assumptions

- No Gradle, acceptance, e2e or `large` import was run. I ran the already compiled command line, writing only to my scratchpad. F1 and F2 come from reading the importer and the web sheet, not from an import.
- I opened the T02 and T03 reports after the analysis but before writing this text, not strictly after sections 1-3.
- I graded F1 and F2 major because they fail silently and FORMATO.md is the contract this spec closes.

## Orchestrator's follow-up (2026-12-13)

| # | Outcome |
|---|---------|
| F1 | Fixed: plain names in the nine files, a file check with its own test, and `FORMATO.md` marks the sections without mentions |
| F2 | Fixed in the guide: which types have a secret, `## Descripción corta`, no `distintivo` in a class, unknown headings. A warning for unknown headings is left for another spec |
| F3 | Fixed: the first PC highlights a free relation; the coverage reads `relaciones` and leaves out the copy headings; seeds 1-10 at `small` and at the minimum |
| F4 | Fixed: compared without `Campaña.md`, ids and dates |
| F5 | Fixed: temporary file of its own, a folder is refused, `IOException` gives one `Error:` line |
| F6 | Fixed: comment in case 8; the e2e asserts "reclamada por" |
| F7 | (b) and (c): texts corrected. (a): the title is in the list the owner approved, so it waited for the owner, who keeps it as it is (2026-12-13) |
| F8 | Fixed: `build-logic/src` and the root build files are read too |
| F9 | Fixed |
| F10 | `large` (seed 42, 8,000 entities) on a new local server: check 1.0 s with no error or warning, import 47.6 s (201). "La Costa Rota": 0.4 s and 1.0 s |

After the fixes: fast level, `acceptance --tags '@spec-018'` and `e2e e2e/test-campaign.spec.ts` exit 0.
