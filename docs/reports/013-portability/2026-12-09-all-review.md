---
spec: "013"
task: all
reviewer_model: claude-opus-5-5
branch_reviewed: spec/013-portability (cp/013-portability/plan-approved..cp/013-portability/build-done = 0ed74c0)
verdict: changes-requested
date: 2026-12-09
---

# Review: Spec 013 / all (portability)

> Written by the reviewer (read-only); saved by the orchestrator, who added section 6 (resolution).

## 1. Spec conformance

| Requirement | Scenario | Implemented | Notes |
|---|---|---|---|
| FR-001-FR-012 | yes (EXP, 35) | yes | ExportButton busy/disabled; layout, names, header, sections, escape, Vínculos, mentions, knowledge and determinism covered by the engine and the `ExportTest` golden; `format/v1/` drift-checked (`formatCheck` in `check`) |
| FR-007 + G04 | yes (`@T06`) | yes | Every list entry and every `relaciones` entry has `id` first (`LinksPortingKeys.kt`); import keeps it (`LinksPorting.kt:122,139,167`); a repeated id is an error (`LinksChecks.kt:54-61`) |
| FR-013-FR-022 | yes (IMP, 43) | yes | All-or-nothing: prepare, one transaction, publish; `discard` in `finally` (`ImportCampaignPackage.kt:52-62`); `(importada N)` in core/campaign; 413 on Content-Length and on the stream |
| NFR-001/002/003/005/006/007 | yes | yes | No migration; portability main code imports only `core.*`, kotlin(x) and itself; no feature→feature import |
| NFR-004 | perf test | yes | T04 times: 2.3 s / 0.3 s / 1.6 s (not rerun) |
| NFR-009 | — | **no record** | Finding 1 |

- [x] Owner answers P01-P10, Q1-Q3, G01-G04 met as written; G02 holds at file level (finding 3).
- [x] The 3 walkthrough cases run as `@ui` in `web/e2e/portability.spec.ts:259,302,339`; no `@pending` left.

## 2. Test quality

- [x] Scenarios fail if their behaviour is removed. Safety tests cover zip slip, absolute paths, symlinks, 20 001
  entries, 2 GiB declared, truncated files, no temp file left and no campaign folder after a late failure
  (`PortabilityRoutesTest:393,420`). YAML is composed into nodes only, with an alias limit, a node budget and a tag check.
- [x] Edge cases tested.
- [ ] Coverage: `scripts/test.sh` has no `coverage` level. Not checked.
- [x] No test weakened. The orchestrator's changes after T02 were judged one by one: the 1 GiB raw request only adds
  `shutdownOutput`; the free-relation filter dropped wrong `JsonNull` rows; "Un fichero borrado" could never pass with
  "lista vacía" (typed rows) and "ninguna fila tiene relación libre" still fails if the relation is imported; the old
  mention assert contradicted `MentionedIn` (ABOUT-linked items left out), and rebuilt mentions are still checked
  (:105 and the FR-022 re-export); the FR-007/FR-014 checks are stricter than before.

## 3. Scope discipline

- [x] Changes inside the Allowed files; core changes limited to `Portable.kt`, `EntityDescriber.porting` and the
  import use cases of core/campaign (named in the plan).
- [x] Nothing out of scope built (no partial export, no merge; `alcance: parcial` only warns).
- [x] Dependencies named: snakeyaml-engine 3.2 (Apache-2.0, runtime, adapters/markdown only); networknt
  json-schema-validator 1.5.9 (Apache-2.0, test only; the plan allowed another compatible validator).

## 4. Findings

| # | Sev | File:line | Finding | Suggested fix |
|---|---|---|---|---|
| 1 | major | specs/013-portability/spec.md:124 | NFR-009: the owner's manual test is not recorded in the spec | Record it before `review-passed` |
| 2 | minor | features/portability/build.gradle.kts:14-15 | Test dependency of a feature on adapters/markdown and adapters/files (ADR-0002 direction); no cycle, test only | Accept and record, or move those tests to apps/api |
| 3 | minor | features/knowledge/.../KnowledgePorting.kt:42,194 | A copy of a deleted source is stored as ORGANIZATION after import (no source type in the format); agent assumption not seen by the owner | Ask the owner |
| 4 | minor | adapters/files/.../ZipPackageArchives.kt:58-64 | `receive` deletes the temp file only on `PackageTooLarge`/`IOException` | Delete on any failure, then rethrow |
| 5 | minor | ZipPackageArchives.kt:104,191-208 | Size -1 counts as 0 toward 2 GiB; symlink detection skips Zip64 directories; per-entry read limits still bound memory | Count bytes read or treat -1 as suspicious; read Zip64 EOCD |
| 6 | minor | apps/api/.../PortabilityWiring.kt:160-168 | `emptiedFolder` deletes files from apps/api (NFR-001: only adapters/files touches files) | Move it into `ZipPackageArchives` |
| 7 | minor | web/e2e/portability.spec.ts:367,320-321 | Walkthrough 3 does not check the line number; walkthrough 2 checks the text "Puerto Gris", not a mention | Assert the line and the mention |

## 5. Cross-check with implementer reports (read after sections 1-3)

- T04's 4 failing scenarios and causes match §2 and the orchestrator's commits aec29dd and 2e83e34.
- T01 records the ORGANIZATION fallback (finding 3) and the MENTION-highlight gap; T03 the test dependency (finding 2).
- Reviewer ran `scripts/test.sh` (fast) at build-done: exit 0 (gradle-check cached). Not run by the reviewer:
  acceptance, e2e, mutation, the performance test, CI.

## 6. Resolution (orchestrator, 2026-12-09)

| # | Resolution |
|---|---|
| 1 | Closed (2026-12-10). The Playwright MCP agent ran the whole script and the English Valdris package was checked, imported and re-exported with identical bodies; F1-F4 fixed in 420bc95, F5-F6 noted for the end-of-M1a review. The owner accepts the test (spec NFR-009 result). |
| 2 | Accepted: test-only, no cycle; the engine tests check the real YAML and zip together. Recorded as a deviation (T03 report). |
| 3 | Owner (AskUserQuestion, 2026-12-09): "Dejarlo así (Recommended)". Recorded in spec §8. |
| 4 | Fixed: `receive` deletes the file on any failure; regression test `receive leaves nothing behind when the upload fails in any way`. |
| 5 | Accepted: `ZipFile` reads sizes from the central directory (-1 only for broken archives), each read is bounded (10 MiB for texts, the image limit for images), and the Zip64 symlink gap needs a 4 GiB archive, above the 1 GiB upload cap. |
| 6 | Fixed: `ZipPackageArchives` empties its folder when built; `emptiedFolder` removed from apps/api; regression test `a new archives empties the temporary folder left by an earlier run`. |
| 7 | Fixed: walkthrough 3 asserts `pnjs/Elira.md, línea <n>:`; walkthrough 2 asserts a mention node (`[data-mention-id]`) "Puerto Gris". |

Intermittent failures (reviewer §5): the web-check one (T03) was an OOM kill of the machine (dmesg), not the test; the
e2e keyboard test of portability was fixed (file chooser waited for earlier); `contextual-navigation` "Atrás conserva…"
failed once in T05 and passed in every later run (8 e2e runs) — watched, not fixed.

## Agent-introduced assumptions

- Reviewer: "before the review" in NFR-009 means the record must exist at `build-done`, hence finding 1 is major.
- Reviewer: findings 2-7 minor, since none breaks a tested FR.
- Reviewer: took `MentionedIn` leaving out ABOUT-linked items by design (spec 007 FR-006) from the code.
- Orchestrator: findings 2 and 5 accepted without asking the owner (technical, with the reasons above).
