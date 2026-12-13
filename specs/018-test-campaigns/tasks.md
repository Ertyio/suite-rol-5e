---
spec: "018"
status: done                # draft | approved | in-progress | done
---

# Tasks — Spec 018 Test campaigns

> Each task is a self-contained brief: a sub-agent receives ONLY this block plus the files it links.

## T01 — Guide and minimal package in FORMATO.md

- **Branch / worktree:** session branch
- **Agent / model tier:** orchestrator
- **Depends on:** plan approved
- **Read first:** spec FR-010 to FR-012; `FormatDocuments.kt`; `KnowledgePorting.kt` line 65
- **Scope:**
  - Section "Cómo elegir el tipo" (FR-010), short, after "Estructura del paquete"; section "Un paquete mínimo" (FR-011)
    at the end. Each file of the package is a heading with its path and a fenced block.
  - Help of `sabe.origen`: "Fichero de la ubicación, organización, clase o concepto del que se copió." (FR-012).
  - `MinimalPackageTest`: reads `format/v2/FORMATO.md`, builds the zip, checks (no error, no warning), imports.
  - `./gradlew formatUpdate`. The assertion of one example per type is limited to the per-type sections (plan §4).
- **Out of scope:** new keys or sections of the format; `format/v1/`.
- **Allowed files:**
  - `features/portability/src/main/kotlin/io/github/ertyio/suiterol/features/portability/domain/{FormatDocuments,FormatGuide}.kt`
  - `features/portability/src/test/kotlin/io/github/ertyio/suiterol/features/portability/FormatDocumentsTest.kt`
  - `features/knowledge/src/main/kotlin/io/github/ertyio/suiterol/features/knowledge/application/KnowledgePorting.kt`
  - `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/{MinimalPackageTest,FormatDocumentsTest}.kt`
  - `format/v2/**`
- **Done when:**
  - [ ] `scripts/test.sh features/portability`, `scripts/test.sh apps/api` and `scripts/test.sh` exit 0
  - [ ] The owner has reviewed the guide
- **Status:** done (the owner merged PR #29)

## T02 — Module skeleton, feature files, steps and tests

- **Branch / worktree:** `task/018-test-campaigns/02-tests` (create with `scripts/branch.sh task 018-test-campaigns 02-tests`)
- **Agent / model tier:** test-writer · default
- **Depends on:** the owner's approval of the list of names
- **Read first:** spec §4 to §6; plan §2 and §4; `decisions.md`, "DM walkthrough"; the list of names that the brief
  links; `tests/acceptance/CLAUDE.md`; `web/CLAUDE.md`; `PackageImportSteps.kt`, `PackageFiles.kt`; `web/e2e/zip.ts`
- **Scope:**
  - Module `:tools:campaign-packages` (`suite.kotlin-base`), with the types of plan §2 whose functions are `TODO()`.
  - Unit tests of plan §8: `TestCampaignFilesTest`, `CampaignPackerTest`, `CampaignGeneratorTest`, `PackageWriterTest`.
    Those that cannot pass yet are `@Disabled("T03")` or `@Disabled("T04")`, so that the branch stays green.
    `TestCampaignFilesTest` also asserts that names are in NFC and that two files of a folder do not differ only in case.
  - `test-campaign.feature`: the import scenario, the 14 cases (titles "Caso N: …") and the 2 `@ui` walkthroughs.
    `generated-campaigns.feature`: the outline for `small` and `medium`, and the round trip. All `@pending`; the generated
    ones `@T03`, the rest `@T05`. Reuse existing steps; new ones in `CampaignPackageSteps.kt`.
  - The acceptance module depends on the new module (test) and declares `la-costa-rota/` as an input of its tests, as
    `features/` is.
  - `web/e2e/test-campaign.spec.ts`: the two walkthroughs. It zips the folder with `web/e2e/zip.ts` and imports it
    through the API; skipped until T05.
  - The architecture test of NFR-001, with its violating fixture.
- **Out of scope:** the generator, the packer, the content, any production code of the application. No new dependency.
- **Allowed files:**
  - `settings.gradle.kts`
  - `tools/campaign-packages/build.gradle.kts`
  - `tools/campaign-packages/src/**`
  - `tests/acceptance/build.gradle.kts`
  - `tests/acceptance/features/portability/{test-campaign,generated-campaigns}.feature`
  - `tests/acceptance/src/test/kotlin/io/github/ertyio/suiterol/acceptance/CampaignPackageSteps.kt`
  - `tests/architecture/**`
  - `web/e2e/test-campaign.spec.ts`
- **Done when:**
  - [ ] `scripts/test.sh tools/campaign-packages` and `scripts/test.sh` exit 0
  - [ ] `scripts/test.sh acceptance --tags '@spec-018'` exits 0 (everything pending, every step defined)
  - [ ] Report written with `scripts/new-doc.sh report 018-test-campaigns T02`, with the list of disabled tests
- **Status:** done

## T03 — Packer and generator

- **Branch / worktree:** `task/018-test-campaigns/03-generator` (create with `scripts/branch.sh task 018-test-campaigns 03-generator`)
- **Agent / model tier:** implementer · default
- **Depends on:** T02
- **Read first:** spec FR-008 and FR-013 to FR-016, §5; plan §2; `format/v2/FORMATO.md` (sections "Cabecera", "Cuerpo",
  "Qué hace la importación" and the key table of each type); the tests of T02 marked T03
- **Scope:**
  - `PackageWriter`, `CampaignPacker`, `CampaignGenerator`, the command line and the two Gradle tasks of plan §2.
    `packTestCampaign` always rewrites its own file and prints the count per entity type, per typed link kind and of free
    relations.
  - Spanish names and texts made from word lists written for this module: original, schematic, readable.
  - Names are unique per type, or have a `distintivo`; a few repeat on purpose.
  - Enable the tests and scenarios marked T03; commit the hash of the determinism test.
- **Out of scope:** `la-costa-rota/` and the module's `README.md` (T04); any other module. No new dependency. If an
  import gives a warning you think is wrong, report it: do not change the importer.
- **Allowed files:**
  - `tools/campaign-packages/build.gradle.kts`
  - `tools/campaign-packages/src/**`
  - `tests/acceptance/features/portability/generated-campaigns.feature`
  - `tests/acceptance/src/test/kotlin/io/github/ertyio/suiterol/acceptance/CampaignPackageSteps.kt`
- **Done when:**
  - [ ] `scripts/test.sh tools/campaign-packages` and `scripts/test.sh` exit 0
  - [ ] `scripts/test.sh acceptance --tags '@T03'` exits 0 and no `@T03` scenario is `@pending`
  - [ ] `generateCampaign` run by hand with `small`, `medium` and `large`; sizes and times in the report
  - [ ] Report written with `scripts/new-doc.sh report 018-test-campaigns T03`
- **Status:** done

## T04 — Content of "La Costa Rota"

- **Branch / worktree:** session branch
- **Agent / model tier:** orchestrator
- **Depends on:** the owner's approval of the list of names
- **Read first:** the approved list; `docs/initial-drafts/57-spec-018-campaign-outline.md` §7
- **Scope:**
  - The 425 files and `Campaña.md`, with the headers built from the approved list. About 100 entities are developed; the
    rest have one to three sentences.
  - `README.md`: commands, licence, counts (FR-004) and where each of the 14 cases is.
  - The owner reviews the texts with the campaign imported in the application.
- **Allowed files:**
  - `tools/campaign-packages/la-costa-rota/**`
  - `tools/campaign-packages/README.md`
  - `tools/campaign-packages/src/test/**`
- **Done when:**
  - [ ] `TestCampaignFilesTest` enabled and green; "Comprobar" gives no error and no warning
  - [ ] The owner has reviewed the content
- **Status:** done (the owner merged PR #29; more testing of the content in the end-of-M1a review)

## T05 — Campaign scenarios and closing

- **Branch / worktree:** session branch
- **Agent / model tier:** orchestrator
- **Depends on:** T03, T04
- **Read first:** plan §4; `test-campaign.feature`
- **Scope:**
  - Remove `@pending` from the campaign scenarios and the skip of the e2e file; fix what they reveal.
  - `docs/discussion/modules.md` §5 and the "Layout" of the root `CLAUDE.md`: the new module.
  - One run of `large`: generate, check, import; times in the review notes.
- **Allowed files:**
  - `tests/acceptance/features/portability/test-campaign.feature`
  - `tests/acceptance/src/test/kotlin/io/github/ertyio/suiterol/acceptance/CampaignPackageSteps.kt`
  - `web/e2e/test-campaign.spec.ts`
  - `docs/discussion/modules.md`
  - `CLAUDE.md`
- **Done when:**
  - [x] Fast level, `acceptance`, `e2e` and `web` exit 0; no `@spec-018` scenario is `@pending`
- **Status:** done
