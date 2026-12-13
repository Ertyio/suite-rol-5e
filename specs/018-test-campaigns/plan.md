---
spec: "018"
status: approved         # draft | approved | superseded
---

# Plan — Spec 018 Test campaigns

> The HOW. The spec is the WHAT. Task detail that only one task needs is in `tasks.md`.

## 1. Approach

Three independent pieces, none of them in the distributed application:

1. **A new Gradle module `tools/campaign-packages`** (`:tools:campaign-packages`) holds the campaign as Markdown files,
   the packer and the generator. Its production code depends on no other module: it writes the format as an outsider
   would, so an import also tests the format from outside. No new dependency: `java.util.zip` and the standard library.
2. **The format document** changes in its generator (`FormatDocuments.kt`): one section to choose the type, one minimal
   package. The help of `sabe.origen` changes in `KnowledgePorting.kt`. `formatUpdate` rewrites `format/v2/`.
3. **The content** is written by the orchestrator in batches, after the owner reviews the list of names, roles and
   links. It is checked by the module's tests and by the import scenarios.

No change to `core/**`, `features/**` (except the two files above), persistence, routes or web production code.

**The folder is not called `campaigns`:** `.gitignore` ignores `campaigns/` at any depth (local third-party material),
so the files would silently stay out of the repository.

## 2. Components and contracts

| Component | Layer | New / changed | Public interface |
|-----------|-------|---------------|------------------|
| `tools/campaign-packages/la-costa-rota/` | content | new | Root of the unpacked package: `Campaña.md`, `pjs/`, `pnjs/`, … |
| `tools/campaign-packages/README.md` | docs (Spanish) | new | Commands, licence, counts, where each case is |
| `CampaignPacker` | tool | new | `fun pack(folder: Path): ByteArray` — every `.md` below the folder, sorted by path |
| `CampaignGenerator` | tool | new | `fun generate(parameters: GeneratorParameters): Map<String, String>` — package path → text, sorted |
| `GeneratorParameters` | tool | new | `data class GeneratorParameters(val seed: Long, val counts: Map<PackageFolder, Int>)`; `Profile.SMALL/MEDIUM/LARGE.counts` |
| `PackageFolder` | tool | new | Enum of the 8 entity folders of the format (`pjs`, `pnjs`, …), each with its `tipo` |
| `PackageWriter` | tool | new | `fun zip(files: Map<String, String>): ByteArray` and `fun save(zip: ByteArray, target: Path, overwrite: Boolean)` |
| `packTestCampaign` | Gradle task | new | `./gradlew :tools:campaign-packages:packTestCampaign` → `build/packages/la-costa-rota.zip` of the module |
| `generateCampaign` | Gradle task | new | `./gradlew :tools:campaign-packages:generateCampaign -Pprofile=small -Pseed=42 [-Pcounts=pnjs=300,objetos=50] [-Pout=<path>] [-Poverwrite=true]` → by default `build/packages/<profile>-<seed>.zip` |
| `FormatDocuments` | portability domain | changed | `FORMATO.md` gains "Cómo elegir el tipo" and "Un paquete mínimo" |

### The generator

- **Profiles** (pjs, pnjs, ubicaciones, organizaciones, informacion, clases, conceptos, objetos):
  `small` 4, 18, 12, 5, 20, 7, 6, 8 = 80 · `medium` 8, 190, 120, 45, 240, 60, 57, 80 = 800 ·
  `large` 20, 1900, 1200, 450, 2580, 500, 550, 800 = 8 000.
- **Minimum 3 per type**, with a clear error below it: FR-015 asks every package to contain every type, nested
  locations and specializations. The maximum is 20 000 per type.
- **Coverage first, distribution after:** the first entities of each type carry a fixed set of cases (each typed link
  kind, each attribute of a free relation and its values, a draft, a rumour, a secret, an alias, `2.50`, an outdated
  copy…), so that `small` and the minimum counts hold them all. The seed distributes the rest, unevenly: a few
  locations and organizations receive most of the links, as in a real campaign.
- **Determinism (FR-014):** `java.util.Random`, whose algorithm is part of its specification (`kotlin.random` does not
  promise it between versions). Ids are UUIDv7 made from a fixed instant, a counter and the seeded random. No clock, no
  locale, no hash-order iteration. Zip entries carry a fixed local time. A test compares the SHA-256 of the files of one
  `small` package with a committed value, so a change of machine, JDK or code that alters them is seen.
- It writes ids, dates and canonical file names, unlike the test campaign: with ids the round trip can compare links one
  by one (NFR-003).
- It knows no data folder: it only writes the `.zip` at the target path (FR-016).

## 3. Data model

None. No migration, no API change; `openapi/openapi.json` does not change.

## 4. Test strategy

| Level | Location | What it proves |
|-------|----------|----------------|
| Unit | `tools/campaign-packages/src/test/kotlin` | Counts, tree, roles, no ids, no isolated entity (FR-001 to FR-005); generator and writer (FR-013 to FR-016) |
| Unit | `features/portability`, `apps/api` | The new sections exist; the minimal package of `format/v2/FORMATO.md` imports clean (FR-011) |
| Architecture | `tests/architecture` | No build file of `core`, `features`, `adapters` or `apps` names `:tools:` (NFR-001) |
| Acceptance (API) | `features/portability/{test-campaign,generated-campaigns}.feature` | The 14 cases, both imports, the round trip |
| E2E | `web/e2e/test-campaign.spec.ts` | The two walkthroughs of `decisions.md` |

- The module's tests read headers with `:adapters:markdown` (test classpath only).
- `FormatDocumentsTest.kt` (in `features/portability`; the one in `apps/api` counts the examples likewise) asserts one `tipo:` line of each type in the whole document. The
  minimal package adds more by specification (FR-011), so the assertion is limited to the per-type sections; the rest
  of the test stays. It is a consequence of the requirement, not a weakened test.
- Each API scenario of the campaign imports the 425 entities in its own server. If the 14 together add more than 60 s to
  the acceptance level, the read-only cases share one import in one scenario outline; the owner is told.
- `large` runs only by hand (NFR-004): the orchestrator runs it once before `build-done` and notes the times in the
  report, without a limit.

## 5. Risks and mitigations

| Risk | Mitigation |
|------|------------|
| A text mentions something renamed or absent | Absent references are import warnings, and FR-009 admits none |
| Links contradict the texts across 425 files | The reviewed list is the source of the links; texts are written from it, by thread, not by type |
| Hand-written YAML errors | The headers are written from the list with a throwaway script; afterwards the files are the only source |
| `Campaña.md` and names with accents differ in Unicode form on macOS | All names in NFC; a test asserts it |
| The content tests make the owner's edits of the texts fail | They only assert what FR-002 to FR-005 fix; scenarios name only entities of the 14 cases |

## 6. Out of scope (technical)

- Reusing `FormatSample` or the export renderer in the generator. Replacing `PortabilityPerformanceTest`'s seed.
- A step of `scripts/test.sh` or `scripts/dev.sh` for the campaign: importing it is the application's own screen.

## 7. Task breakdown guidance

| Task | Who | Depends on |
|------|-----|-----------|
| T01 Format document (FR-010 to FR-012) | orchestrator | plan approved |
| T02 Module skeleton, feature files, steps and tests | test-writer | list of names approved |
| T03 Packer and generator | implementer | T02 |
| T04 Content of the campaign and README | orchestrator | list of names approved; its checks need T02 |
| T05 Campaign scenarios green, docs, `large` run | orchestrator | T03, T04, owner's review of the content |

T01 runs at any moment. T03 and T04 run in parallel: T03 never touches `la-costa-rota/` nor `README.md`.
T01 and T04 are the orchestrator's because they are texts the owner reviews; the content is not to be invented by a
sub-agent (US-003 notes).

## 8. Traceability (second reading, before launching any task)

| FR (sentence) | Main test level | Scenario(s) or test | Task | File in Allowed files | Notes for the brief |
|---------------|-----------------|---------------------|------|-----------------------|---------------------|
| FR-001 one Markdown file per entity, references by path, no ids | Unit | `TestCampaignFilesTest` | T02 writes, T04 passes | yes | `copiado` of a copy is mandatory and is not an id |
| FR-002 counts per type | Unit | `TestCampaignFilesTest` | T02, T04 | yes | 100/60/20/100/45/55/40/5 |
| FR-003 groups and parents of locations | Unit | `TestCampaignFilesTest` | T02, T04 | yes | The 4 without parent are the regions; the 6 adjacent places are inside the region, with a free relation "está junto a" to their town (owner, 2026-12-13) |
| FR-004 no isolated entity | Unit | `TestCampaignFilesTest` | T02, T04 | yes | Links, relations and mentions, in both directions |
| FR-004 coherence; counts in the README | Review | owner; counts printed by `packTestCampaign` | T04 | yes | — |
| FR-005 shared and single roles | Unit | `TestCampaignFilesTest` | T02, T04 | yes | 4 or more roles with 8+ NPCs; 20 or more used once |
| FR-005 "divinidad" marks 6 NPCs | API | "Caso 3: los dioses se encuentran por su rol" | T02, T05 | yes | — |
| FR-006 inland, origins | Review | owner | T04 | yes | Origin in the description, not a field |
| FR-007 cases 1-14 | API | "Caso N: …", one each | T02, T05 | yes | Spec table; names in the list |
| FR-007 cases 5, 8, 9 on screen | E2E | `@ui` "De la Aguja del Alba a su mundo", "Alias, negrita y homónimos" | T02, T05 | yes | `decisions.md` walkthrough |
| FR-008 command, written inside the build folder | Unit | `CampaignPackerTest` + run of the task | T02, T03 | yes | — |
| FR-008 README | Review | owner | T04 | yes | Licence: AGPL-3.0-or-later, as the repository |
| FR-009 no error, no warning, imports whole | API | "La campaña de pruebas se importa sin errores ni avisos" | T02, T05 | yes | Also checks the totals per type |
| FR-010 guide | Unit + review | `FormatDocumentsTest` (section present); owner | T01 | yes | — |
| FR-011 minimal package imports clean | Unit | `MinimalPackageTest` in `apps/api` | T01 | yes | Extracted from the committed file |
| FR-012 help of `sabe.origen` | Unit | `formatCheck` | T01 | yes | — |
| FR-013 seed, profile, adjustable counts | Unit | `CampaignGeneratorTest` | T02, T03 | yes | Minimum 3 per type |
| FR-014 same and different seeds | Unit | `CampaignGeneratorTest` (hash) | T02, T03 | yes | The hash is committed by T03 |
| FR-015 clean import | API | "Una campaña generada se importa sin errores ni avisos" (`small`, `medium`) | T02, T03 | yes | Outline |
| FR-015 contents | Unit | `CampaignGeneratorTest`, with the minimum counts | T02, T03 | yes | — |
| FR-016 where it writes, overwrite | Unit | `PackageWriterTest` | T02, T03 | yes | — |
| NFR-001 | Architecture | `ArchitectureRulesTest` | T02 | yes | — |
| NFR-003 | API | "Una campaña generada se conserva al exportarla e importarla" | T02, T03 | yes | Compare with the generated files, not only export with export |

## Agent-introduced assumptions

- **New:** the module, its folder name, the two Gradle commands and their options.
- **New:** the split of each profile by type, the minimum of 3 and the maximum of 20 000 per type.
- **New:** the generated package carries ids and dates; the test campaign does not (spec §8).
- **New:** "4 or more common roles" and "20 or more single roles" as the check of FR-005.
- **New:** the licence of the campaign is the repository's, AGPL-3.0-or-later (ADR-0008 covers the repository; ADR-0003
  only rules content).
