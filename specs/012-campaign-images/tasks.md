---
spec: "012"
status: approved         # draft | approved | in-progress | done
---

# Tasks — Spec 012 Campaign images

> Each task is a self-contained brief: a sub-agent receives ONLY this block plus
> the files it links. It must be executable without the orchestrator's context.
>
> Common rules for every task: work only in your worktree; do not read, list or open anything outside it
> (secrets live in the main checkout); change only your Allowed files, by any means (no `sed -i`, redirections,
> `tee`, `cp` or `mv` into other files); add no dependencies (plan §1: none; stop and report if one seems
> needed); every new source file starts with `SPDX-License-Identifier: AGPL-3.0-or-later`; run `scripts/test.sh`
> levels in the foreground with the output redirected to a log and check `$?`, never poll with `pgrep -f`; Node comes
> from nvm (`source ~/.bashrc >/dev/null 2>&1` before `npm`). Scenario tags and the `@pending` rule: plan §4. Routes
> changed → regenerate `openapi/openapi.json` (`./gradlew openApiUpdate`) and `web/src/api/schema.d.ts`
> (`npm run api:generate` in `web/`). Test images are built from bytes in the test code, never committed as binary
> files (plan §4). A Vitest timeout ("Cargando la campaña…", 5 s) is a known intermittent failure: rerun once before
> reporting it. In Playwright, a keyboard pick in a Mantine selector waits as `pickWithKeys` in
> `web/e2e/relations.spec.ts` does. Write the report with `scripts/new-doc.sh report 012-campaign-images Tnn`
> (≤ 60 lines, with "Agent-introduced assumptions" and the file of each of your `@Tnn` scenarios).
>
> Tasks are few and large on purpose (plan §1). Small fixes found at merge time are the orchestrator's.

## T01 — Backend: images, files, portraits of NPCs and PCs, routes, performance

- **Branch / worktree:** `task/012-campaign-images/01-backend` (create with `scripts/branch.sh task 012-campaign-images 01-backend`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** — (runs in parallel with T02)
- **Read first:** spec 012 §2 (API shape), §3, FR-001-FR-016, NFR-001-NFR-005, NFR-007; plan 012 §1, §2.1-§2.5, §3, §4, §5, §9; ADR-0010; `core/entity-graph/src/main/kotlin/io/github/ertyio/suiterol/core/entitygraph/EntitySummary.kt`; `features/npcs/src/main/kotlin/` and `features/player-characters/src/main/kotlin/` (domain, `Ports.kt`, use cases, describers, `Deletion.kt`); `adapters/persistence-sqlite/src/main/sqldelight/` (`npc.sq`, `playerCharacter.sq`, `migrations/8.sqm`) and its `npcs/`, `playercharacters/` repositories; `adapters/persistence-sqlite/src/main/kotlin/io/github/ertyio/suiterol/adapters/persistencesqlite/CampaignDatabases.kt`; `adapters/rest/src/main/kotlin/io/github/ertyio/suiterol/rest/` (`CampaignGateway.kt`, `ProblemDetail.kt`, `NpcRoutes.kt`, `PlayerCharacterRoutes.kt`, the DTO files of plan §2.4); `apps/api/src/main/kotlin/io/github/ertyio/suiterol/api/Composition.kt`; `apps/api/src/test/kotlin/io/github/ertyio/suiterol/api/SheetReadsPerformanceTest.kt` (pattern and the CI 3× rule); `settings.gradle.kts`, `features/npcs/build.gradle.kts`, `adapters/rest/build.gradle.kts`, `apps/api/build.gradle.kts`
- **Scope:**
  - Migration `9.sqm` (plan §3), `image.sq`, the portrait statements in `npc.sq` and `playerCharacter.sq`, `SqliteImageRepository`, the portrait methods of the NPC and PC repositories; a test that migrates a version-8 database with NPCs and PCs
  - New module `features/images` (plan §2.1) with unit tests (plan §4); new module `adapters/files` (plan §2.2) with integration tests; both in `settings.gradle.kts` with their build files (copy the convention plugins of `features/npcs` and of an existing adapter)
  - `EntitySummary.portraitImageId` (the only allowed change in `core/**`); portraits in `npcs` and `player-characters` (plan §2.3) with unit tests; the describers fill the summary
  - REST routes and DTOs of plan §2.4, problem slugs `unsupported-media-type` and `payload-too-large`, multipart reading capped at 10 MiB + 1; `portraitImageId` on every DTO that may hold an NPC or a PC (list them in the report); route tests (plan §4, NFR-003 cases included)
  - Wiring in `apps/api` (plan §2.5); a test that deleting a campaign removes its `images` folder (FR-015)
  - `ImagesPerformanceTest` (NFR-004, plan §4): local medians in the report; 3× on CI
  - Regenerate `openapi/openapi.json` and `web/src/api/schema.d.ts`; say in the report how the multipart body and the binary answer appear in the contract (plan §5)
- **Out of scope:** web components (T03, T04; only `web/src/api/schema.d.ts` is regenerated); `.feature` files and steps (T02; the orchestrator enables the `@T01` scenarios after both merges); thumbnails or any image decoding; search documents for images (FR-016); any `core/**` file other than `EntitySummary.kt`; migrations `1.sqm`-`8.sqm`.
- **Allowed files:**
  - `settings.gradle.kts`, `features/images/`, `adapters/files/`
  - `core/entity-graph/src/main/kotlin/io/github/ertyio/suiterol/core/entitygraph/EntitySummary.kt`
  - `features/npcs/src/`, `features/player-characters/src/`
  - `adapters/persistence-sqlite/src/`, `adapters/rest/src/`, `adapters/rest/build.gradle.kts`
  - `apps/api/src/`, `apps/api/build.gradle.kts`
  - `openapi/openapi.json`, `web/src/api/schema.d.ts`
- **Done when:**
  - [ ] `scripts/test.sh features/images`, `scripts/test.sh adapters/files`, `scripts/test.sh adapters/persistence-sqlite`, `scripts/test.sh apps/api`, `scripts/test.sh`, `scripts/test.sh acceptance` and `scripts/test.sh e2e` exit 0
  - [ ] The report lists the DTOs that gained `portraitImageId` and the local medians of NFR-004
- **Status:** todo   <!-- todo | in-progress | review | done | blocked -->

## T02 — Feature files and Cucumber step definitions

- **Branch / worktree:** `task/012-campaign-images/02-acceptance-scenarios` (create with `scripts/branch.sh task 012-campaign-images 02-acceptance-scenarios`)
- **Agent / model tier:** test-writer · Sonnet
- **Depends on:** — (runs in parallel with T01)
- **Read first:** spec 012 (all); `specs/012-campaign-images/decisions.md` (DM walkthrough); plan 012 §1, §2.4 (routes and shapes), §4, §8 (every row), §9; US-016; `tests/acceptance/features/navigation/contextual-navigation.feature`, `tests/acceptance/features/journeys/contextual-navigation.feature`, `tests/acceptance/features/deletion/deletion.feature` (style); `tests/acceptance/src/test/kotlin/io/github/ertyio/suiterol/acceptance/` (`ServerWorld.kt`, the NPC, PC, location, organization, deletion, search and free-relation steps); `tests/acceptance/build.gradle.kts`
- **Scope:**
  - New files `images/images.feature`, `images/portraits.feature` and `journeys/campaign-images.feature`, Spanish Gherkin (`# language: es`): one scenario per row of plan §8 (titles may be refined; give the final titles in the report), the walkthrough's four cases as written in `decisions.md`, and the scenarios plan §9 adds; tags `@spec-012 @FR-nnn @Tnn @pending` plus `@api` or `@ui`
  - `@Tnn` as plan §8 says: `@T01` for every `@api` scenario; `@T03` or `@T04` for each `@ui` scenario (walkthrough 1 `@T03`; 2, 3, 4 `@T04`)
  - Fixed texts: the last column of plan §8 and the UI texts of spec §4 (exact)
  - Step definitions in English Kotlin for every `@api` scenario, with the routes of plan §2.4 (multipart upload with the HTTP client the steps already use); test files built from bytes (a valid 1×1 PNG, JPEG and WebP, a `%PDF` file named `.png`, a file of 10 MiB + 1); reuse `ServerWorld` and the earlier steps
- **Out of scope:** Playwright specs (written by T03 and T04); production code.
- **Allowed files:**
  - `tests/acceptance/features/images/`, `tests/acceptance/features/journeys/campaign-images.feature`
  - `tests/acceptance/src/test/kotlin/`
- **Done when:**
  - [ ] `scripts/test.sh acceptance` exits 0 (new scenarios are pending; the others still run)
  - [ ] Temporarily running without the `@pending` filter compiles every step and fails only on the missing routes (say so in the report)
- **Status:** todo

## T03 — Web: portraits on sheets, lists and groups; the portrait dialog; the enlarged view

- **Branch / worktree:** `task/012-campaign-images/03-web-portraits` (create with `scripts/branch.sh task 012-campaign-images 03-web-portraits`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01 (the web client of the routes), T02 (the scenarios)
- **Read first:** spec 012 §2-§4, NFR-004, NFR-006, §8; plan 012 §1, §2.4 (routes), §2.6, §4, §5, §8, §9; the T01 report; `web/src/components/` (`PortraitSlot.tsx`, `SheetGroup.tsx`, `RelationItem.tsx`, `FreeRelationsGroup.tsx`, `MentionedInBlock.tsx`, `InformationBlock.tsx`, `useInvalidateWorld.ts`, `DeleteEntityDialog.tsx`); the sheets and lists of `web/src/features/{npcs,player-characters,locations,organizations,information,character-classes}/`; `web/src/api/`; `web/src/i18n/es.json`; `web/e2e/` (`npcs.spec.ts`, `contextual-navigation.spec.ts`, `keyboard.ts`); the `@T03` scenarios of the three feature files of plan §8
- **Scope:**
  - `Portrait`, `SheetPortrait`, `PortraitDialog`, `ImageViewer`, `ImageGrid` with `filterImages`, `UploadArea` (with `multiple` for T04), `useImages` (plan §2.6); `PortraitSlot` replaced
  - The portrait on the NPC and PC sheets (96), the NPC and PC lists (28) and every group row whose item is an NPC or a PC (20), in the places of plan §2.6 (list every component changed in the report) (FR-005, FR-010)
  - Dialog: upload (button and drop), grid newest first, filter, pick, current portrait and "Quitar retrato", upload errors in the open dialog, the existing-image message (FR-002, FR-003, FR-006, FR-008, FR-009); enlarged view with "Cambiar" (FR-007)
  - Everything usable with the keyboard only (NFR-006); lazy images (NFR-004)
  - Vitest tests (plan §4), one per fixed text; Playwright specs for every `@T03` scenario, walkthrough case 1 included; remove their `@pending`. Earlier tests changed by a new required behaviour are adapted and listed in the report
- **Out of scope:** the "Imágenes" section, its route and navigation entry, rename and delete of images (T04); portraits in search results, the entity selector, the "Relaciones" section's rows and the create forms (spec §3); backend changes (report any gap).
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/images/`, `tests/acceptance/features/journeys/campaign-images.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0; no `@T03` scenario is `@pending`
- **Status:** todo

## T04 — Web: the "Imágenes" section

- **Branch / worktree:** `task/012-campaign-images/04-web-gallery` (create with `scripts/branch.sh task 012-campaign-images 04-web-gallery`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T03
- **Read first:** spec 012 FR-002, FR-003, FR-007-FR-013, NFR-006, §8; plan 012 §1, §2.4 (routes), §2.6, §2.7, §4, §5, §8, §9; the T03 report; `web/src/app/` (`router.tsx`, `CampaignShell.tsx`); `web/src/components/` (`UploadArea.tsx`, `ImageGrid.tsx`, `ImageViewer.tsx`, `useImages.ts`, `PortraitDialog.tsx`, `DeleteEntityDialog.tsx`); `web/src/features/relations/RelationsPage.tsx` (a section page); `web/src/i18n/es.json`; `web/e2e/` (`relations-section.spec.ts`, `keyboard.ts`, T03's specs); the `@T04` scenarios of the three feature files of plan §8
- **Scope:**
  - Route `/campaigns/$campaignId/images` and "Imágenes" after "Relaciones" in the campaign navigation (FR-011)
  - `ImagesPage` (plan §2.7): multiple upload with drop, filter, grid with "Usada por:" links or "Sin usar", enlarged view without "Cambiar", empty text (FR-011); menu with "Renombrar" in place and "Eliminar" with its confirmation (FR-012, FR-013)
  - Everything usable with the keyboard only (NFR-006)
  - Vitest tests (plan §4), one per fixed text; Playwright specs for every `@T04` scenario, walkthrough cases 2, 3 and 4 included; remove their `@pending`
- **Out of scope:** changes to the portrait dialog beyond what a `@T04` scenario needs (report them); backend changes (report any gap).
- **Allowed files:**
  - `web/src/`, `web/e2e/`
  - `tests/acceptance/features/images/`, `tests/acceptance/features/journeys/campaign-images.feature`
- **Done when:**
  - [ ] `scripts/test.sh web`, `scripts/test.sh` and `scripts/test.sh e2e` exit 0; no `@T04` scenario is `@pending`
  - [ ] `grep -rn "@pending" tests/acceptance/features` finds no `@spec-012` scenario
- **Status:** todo
