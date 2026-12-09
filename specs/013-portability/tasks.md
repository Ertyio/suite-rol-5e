---
spec: "013"
status: approved         # draft | approved | in-progress | done
---

# Tasks — Spec 013 Portability

> Each task is a self-contained brief: a sub-agent receives ONLY this block plus
> the files it links. It must be executable without the orchestrator's context.
>
> Common rules for every task: work only in your worktree; do not read, list or open anything outside it
> (secrets live in the main checkout); change only your Allowed files, by any means (no `sed -i`, redirections,
> `tee`, `cp` or `mv` into other files); add only the dependencies plan §1 names for your task, after checking their
> licence (stop and report any other); every new source file starts with `SPDX-License-Identifier: AGPL-3.0-or-later`;
> run `scripts/test.sh` levels in the foreground with the output redirected to a log and check `$?`, never poll with
> `pgrep -f`; never run `./gradlew --stop`; Node comes from nvm (`source ~/.bashrc >/dev/null 2>&1` before `npm`).
> Scenario tags and the `@pending` rule: plan §4. Routes changed → regenerate `openapi/openapi.json`
> (`./gradlew openApiUpdate`) and `web/src/api/schema.d.ts` (`npm run api:generate` in `web/`). Test packages and
> images are built in the test code, never committed as binary files. A Vitest timeout ("Cargando la campaña…", 5 s)
> is a known intermittent failure: rerun once before reporting it. Write the report with
> `scripts/new-doc.sh report 013-portability Tnn` (≤ 60 lines, with "Agent-introduced assumptions" and the file of
> each of your `@Tnn` scenarios).
>
> Tasks are few and large on purpose (plan §1). Small fixes found at merge time are the orchestrator's.

## T01 — Portable contract and the contributors of every feature

- **Branch / worktree:** `task/013-portability/01-contributors` (create with `scripts/branch.sh task 013-portability 01-contributors`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** — (runs in parallel with T02)
- **Read first:** spec 013 §2, §4 (FR-001-FR-010, FR-014, FR-017-FR-020), NFR-001, NFR-002; plan 013 §1, §2.1, §2.2, §3, §4, §5, §9; ADR-0009; `core/entity-graph/src/main/kotlin/io/github/ertyio/suiterol/core/entitygraph/` (all); for each of `features/{npcs,player-characters,locations,organizations,information,character-classes,links,knowledge,images}/src/main/kotlin/`: domain, `Ports.kt`, use cases, describer; `adapters/persistence-sqlite/src/main/sqldelight/` (the `.sq` files) and the repositories under `adapters/persistence-sqlite/src/main/kotlin/`; `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/` (`Composition.kt`, `KnowledgeWiring.kt`, how describers are built); `web/src/i18n/es.json` (the Spanish labels behind the values of plan §3)
- **Scope:**
  - `core/entity-graph`: new `Portable.kt` (plan §2.1) and `EntityDescriber.porting` (no default); KDoc on every type
  - A `PortableContributor` per owner of plan §2.2, in its feature's `application/`, with the keys, values and sections of plan §3 exactly; the describers return theirs; `links` and `knowledge` expose theirs for `apps/api` to register (T04 wires them; only make `apps/api` compile)
  - Repository methods the imports need (insert with given ids and times, links with given times and highlights, blocks and copies, images); statements in the existing `.sq` files (no migration, NFR-002)
  - `features/images`: `ExportedImages` and `ImportImage` (plan §2.2)
  - Unit tests of plan §4 (contributors' row); each contributor's export → import → export gives equal parts
- **Out of scope:** `features/portability` and any layout, path, YAML, zip or mention conversion (T03); routes and wiring (T04); `.feature` files and steps (T02); migrations; any other `core/**` file. If a `MENTION` link can be highlighted by a PC, stop and report (plan §2.2).
- **Allowed files:**
  - `core/entity-graph/src/main/kotlin/io/github/ertyio/suiterol/core/entitygraph/EntityDescriber.kt`, `core/entity-graph/src/main/kotlin/io/github/ertyio/suiterol/core/entitygraph/Portable.kt`, `core/entity-graph/src/test/`
  - `features/npcs/src/`, `features/player-characters/src/`, `features/locations/src/`, `features/organizations/src/`, `features/information/src/`, `features/character-classes/src/`, `features/links/src/`, `features/knowledge/src/`, `features/images/src/`
  - `adapters/persistence-sqlite/src/`
  - `apps/api/src/`
- **Done when:**
  - [ ] `scripts/test.sh` and `scripts/test.sh <module>` for every module changed exit 0
  - [ ] The report lists every key and section each contributor owns, with its kind, and any deviation from plan §3
- **Status:** done   <!-- todo | in-progress | review | done | blocked -->

## T02 — Feature files and Cucumber step definitions

- **Branch / worktree:** `task/013-portability/02-acceptance-scenarios` (create with `scripts/branch.sh task 013-portability 02-acceptance-scenarios`)
- **Agent / model tier:** test-writer · Sonnet
- **Depends on:** — (runs in parallel with T01)
- **Read first:** spec 013 (all); `specs/013-portability/decisions.md` (DM walkthrough); plan 013 §1, §2.6 (routes and shapes), §3 (format), §4, §8 (every row), §9; US-022, US-023 (`docs/discussion/stories/`); `tests/acceptance/features/images/images.feature`, `tests/acceptance/features/journeys/campaign-images.feature`, `tests/acceptance/features/campaigns/` (style); `tests/acceptance/src/test/kotlin/io/github/ertyio/suiterol/acceptance/` (`ServerWorld.kt` and the steps of campaigns, NPCs, PCs, locations, organizations, information, classes, links, free relations, knowledge, mentions, images, search); `tests/acceptance/build.gradle.kts`
- **Scope:**
  - New files `portability/export.feature`, `portability/import.feature` and `journeys/portability.feature`, Spanish Gherkin (`# language: es`): one scenario per row of plan §8 (titles may be refined; give the final titles in the report), the walkthrough's three cases as written in `decisions.md`, and the scenarios plan §9 adds; tags `@spec-013 @FR-nnn @Tnn @pending` plus `@api` or `@ui`
  - `@T04` for every `@api` scenario; `@T05` for every `@ui` scenario
  - Fixed texts: the last column of plan §8 and the UI texts of spec §4 (exact); the format of plan §3
  - Step definitions in English Kotlin for every `@api` scenario, with the routes of plan §2.6: download the export and read its entries (path → text or bytes) with `java.util.zip`; build packages to import from a map of path → content (and from an exported package changed in memory); multipart upload as the image steps do; images built from bytes; reuse `ServerWorld` and the earlier steps
- **Out of scope:** Playwright specs (T05); production code.
- **Allowed files:**
  - `tests/acceptance/features/portability/`, `tests/acceptance/features/journeys/portability.feature`
  - `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh acceptance` exits 0 (new scenarios are pending; the others still run)
  - [ ] Temporarily running without the `@pending` filter compiles every step and fails only on the missing routes (say so in the report)
- **Status:** done

## T03 — Portability engine, YAML and zip adapters

- **Branch / worktree:** `task/013-portability/03-engine` (create with `scripts/branch.sh task 013-portability 03-engine`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01 (the contract of plan §2.1)
- **Read first:** spec 013 (§2-§5); plan 013 §1, §2.1, §2.3-§2.5, §3, §4, §5, §9; the T01 report; `core/entity-graph/src/main/kotlin/io/github/ertyio/suiterol/core/entitygraph/` (`Portable.kt`, `EntityDescriber.kt`, `MentionField.kt`); `features/links/src/main/kotlin/io/github/ertyio/suiterol/features/links/domain/MentionTokens.kt` (the token rules to mirror; do not import it); `features/images/` (a recent module to copy its build file); `adapters/files/` and `adapters/markdown/` (build files, existing code); `config/licences`; `gradle/libs.versions.toml`; `tests/architecture/src/test/kotlin/` (the rules your module must pass)
- **Scope:**
  - New module `features/portability` (plan §2.3) in `settings.gradle.kts`: layout, file names, paths, body sections and escape, inline links ↔ tokens, `Vínculos` section, `Campaña.md`, shape checks from the declarations, reference resolution, the issue list with Spanish messages, `FormatDocuments` (`esquema.json` and `FORMATO.md` in Spanish, with one example per type from a fixed sample), and the use cases `ExportCampaignPackage`, `CheckCampaignPackage`, `ImportCampaignPackage` with the order of plan §2.3; unit tests with fake contributors (plan §4)
  - `adapters/files`: `ZipPackageArchives` (plan §2.4) with integration tests
  - `adapters/markdown`: `YamlFrontMatter` (plan §2.5) over snakeyaml-engine (check the licence; add it to the catalog) with round-trip tests
- **Out of scope:** `core/**`; `core/campaign` import use cases, routes, wiring, the repository copies of the format documents, performance test (T04); contributors (T01; report any gap in them, do not edit).
- **Allowed files:**
  - `settings.gradle.kts`, `gradle/libs.versions.toml`
  - `features/portability/`
  - `adapters/files/`, `adapters/markdown/`
- **Done when:**
  - [ ] `scripts/test.sh features/portability`, `scripts/test.sh adapters/files`, `scripts/test.sh adapters/markdown` and `scripts/test.sh` exit 0
  - [ ] The report names the library, version and licence added, and shows a generated `Campaña.md` and one entity file of the sample
- **Status:** done

## T04 — Campaign import, routes, wiring, format documents, performance

- **Branch / worktree:** `task/013-portability/04-routes` (create with `scripts/branch.sh task 013-portability 04-routes`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T02 (the scenarios), T03 (the engine)
- **Read first:** spec 013 (all but the walkthrough); plan 013 §1, §2.3, §2.6, §2.7, §3, §4, §5, §8, §9; the T01 and T03 reports; `core/campaign/src/main/kotlin/` (all); `adapters/rest/src/main/kotlin/io/github/ertyio/suiterol/rest/` (`CampaignGateway.kt`, `CampaignRoutes.kt`, `ImageRoutes.kt` (multipart and size cap), `ProblemDetail.kt`); `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/` (all); `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/ImagesPerformanceTest.kt` (pattern and the CI 3× rule); `apps/api/build.gradle.kts`, `adapters/rest/build.gradle.kts`; the `@T04` scenarios of `tests/acceptance/features/portability/`
- **Scope:**
  - `core/campaign`: `ImportedCampaignName`, `PrepareImportedCampaign`, `PublishImportedCampaign`, `DiscardImportedCampaign` (plan §2.6) with unit tests
  - REST routes and DTOs of plan §2.6 with `testApplication` tests (plan §4); problem slug `package-rejected`; 1 GiB cap by `Content-Length` and by stream
  - Wiring of plan §2.7 (`PortabilityWiring`, the contributors of `links` and `knowledge`, `MentionLinks`, `CampaignIndex`, `PackageImages`, `NewCampaigns`, temporary folder); the registry test
  - `format/v1/FORMATO.md` and `format/v1/esquema.json` generated from the real contributors, the drift test and the `formatUpdate` task; the examples test (FR-012) with a JSON Schema validator as a test-only dependency (check the licence; add it to the catalog)
  - The round-trip test (FR-022) and the failed-import cleanup test (NFR-003) in `apps/api`
  - `PortabilityPerformanceTest` (NFR-004): local times in the report; 3× on CI
  - Regenerate `openapi/openapi.json` and `web/src/api/schema.d.ts`; say in the report how the download and the multipart body appear
  - Remove `@pending` from every `@T04` scenario once it passes
- **Out of scope:** web components (T05; only `web/src/api/schema.d.ts` is regenerated); engine and contributor changes beyond a fix the scenarios need (list each one in the report, with why).
- **Allowed files:**
  - `settings.gradle.kts`, `gradle/libs.versions.toml`
  - `core/campaign/src/`, `core/campaign/api/`
  - `adapters/rest/src/`, `adapters/rest/build.gradle.kts`
  - `apps/api/src/`, `apps/api/build.gradle.kts`
  - `features/portability/src/`, `features/portability/api/`
  - `format/`
  - `openapi/openapi.json`, `web/src/api/schema.d.ts`
  - `tests/acceptance/features/portability/`
- **Done when:**
  - [ ] `scripts/test.sh core`, `scripts/test.sh apps/api`, `scripts/test.sh adapters/rest`, `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0; no `@T04` scenario is `@pending`
  - [ ] The report gives the local times of NFR-004
- **Status:** done

## T05 — Web: export button, import dialog, warnings

- **Branch / worktree:** `task/013-portability/05-web` (create with `scripts/branch.sh task 013-portability 05-web`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T04 (the web client of the routes)
- **Read first:** spec 013 §2, FR-001, FR-013, FR-016, FR-017, FR-019, NFR-006, §8; plan 013 §2.6 (routes), §2.8, §4, §8, §9; the T04 report; `web/src/app/` (`CampaignShell.tsx`, `router.tsx`); `web/src/features/campaigns/` (`CampaignListPage.tsx`, `CampaignFormModal.tsx`, `useCampaignMutations.ts`); `web/src/components/` (`UploadArea.tsx`, `useImages.ts`: the multipart upload); `web/src/i18n/es.json`; `web/e2e/` (`campaigns.spec.ts`, `images.spec.ts`, `imageFixtures.ts`, `keyboard.ts`); the `@T05` scenarios of `tests/acceptance/features/portability/` and `tests/acceptance/features/journeys/portability.feature`
- **Scope:**
  - `ExportButton`, `ImportDialog`, `ImportWarningsDialog`, `usePortability` (plan §2.8) with the texts of plan §8; the button in the campaign header and "Importar campaña" next to "Nueva campaña"
  - Everything usable with the keyboard only (NFR-006)
  - Vitest tests, one per fixed text; Playwright specs for every `@T05` scenario, walkthrough cases 1-3 included (packages built in the test, the download read from the `download` event); remove their `@pending`
- **Out of scope:** backend changes (report any gap); changes to `UploadArea` (reuse its pattern only).
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/portability/`, `tests/acceptance/features/journeys/portability.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0; no `@T05` scenario is `@pending`
  - [ ] `grep -rn "@pending" tests/acceptance/features` finds no `@spec-013` scenario
- **Status:** done

## T06 — Link ids in the format (owner's answer G04)

- **Branch / worktree:** `task/013-portability/06-link-ids` (create with `scripts/branch.sh task 013-portability 06-link-ids`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T04 (merged); before T05
- **Read first:** spec 013 FR-007, FR-014, FR-017, FR-022 and §8 (the G04 items); plan 013 §1 ("Ids, times and order"), §3 (the "Reference lists" and "Link ids (G04)" bullets); the T01, T03 and T04 reports; `features/links/src/main/kotlin/` (`LinksPorting.kt`, `LinksPortingKeys.kt`, `LinksChecks.kt`, `LinksEntries.kt`, `Ports.kt`); `features/portability/src/main/kotlin/` (reference resolution, checks, `FormatDocuments`); `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/` (`PortabilityRoundTripTest.kt`, `FormatDocumentsTest.kt`); the `@T06` scenarios in `tests/acceptance/features/portability/`
- **Scope:**
  - Every entry of `conoce`, `frecuenta`, `miembro_de`, `opera_en`, `clases`, `sobre`, `actitudes` and `relaciones` is exported with the link's `id` as its first key (always the entry form, never a bare path)
  - Import keeps that `id`; a missing `id` or a bare path gets a new UUIDv7; a link id repeated in the package is an error of the files that hold it (FR-017)
  - `FormatDocuments` keys and examples, and the regenerated `format/v1/FORMATO.md` and `esquema.json` (`formatUpdate`)
  - Unit tests per list (export → import keeps the id, the `ABOUT` links of `sobre` included; bare path; repeated id); the round-trip test (FR-022) compares link ids
  - Remove `@pending` from the two `@T06` scenarios once they pass
- **Out of scope:** web (T05); the step definitions (the orchestrator's; report a wrong one with the exact fix); `core/**`; migrations.
- **Allowed files:**
  - `features/links/src/`, `features/knowledge/src/`, `features/portability/src/`
  - `adapters/persistence-sqlite/src/`
  - `apps/api/src/test/`
  - `format/`
  - `tests/acceptance/features/portability/`
- **Done when:**
  - [ ] `scripts/test.sh features/links`, `scripts/test.sh features/portability`, `scripts/test.sh apps/api`, `scripts/test.sh` and `scripts/test.sh acceptance` exit 0; no `@T06` scenario is `@pending`
- **Status:** done
