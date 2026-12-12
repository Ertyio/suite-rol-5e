---
spec: "016"
task: all
reviewer_model: claude-opus-5-5
branch_reviewed: spec/016-objects
verdict: approved   # approved | changes-requested | rejected
date: 2026-12-12
---

# Review — Spec 016 / all (`cp/016-objects/plan-approved..cp/016-objects/build-done`, 6ec53bc)

## 1. Spec conformance

| Requirement | Covered by scenario | Implemented | Notes |
|-------------|---------------------|-------------|-------|
| FR-001-FR-007 | yes (OB, `items.spec.ts`) | yes | Section after concepts, 7 starting types, badge/filter "Objeto", counts after concepts (Vitest + e2e) |
| FR-008, FR-019 | yes (OB, HL) | yes | Counts «N portadores», «N ubicaciones», «N objetos en su inventario/esta ubicación» verbatim, with tests |
| FR-009-FR-011 | yes (HL, Esquema 0/-1/dos/13/7) | yes | Text end to end: `Quantity.kt` regex on text, `link.quantity TEXT`, `String?` DTOs, `quantity.ts` swaps `,`/`.` only, export `OutRaw`; "2.50", "0.000001", "123456789012.5" tested in persistence |
| FR-012-FR-016 | yes (HL, JO) | yes | Same `InventoryBlock` on NPC and PC; see F1, F2 |
| FR-017, FR-018 | yes | yes | Chips "tiene/en manos de/está en/alberga" with " · qty"; relation search docs hold the readings only (accepted) |
| FR-020-FR-023 | yes (AO, FO) | yes | `objetos/`, `tiene`/`esta_en`, errors of FR-022; round trip with every digit |
| NFR-001-NFR-003 | arch/unit/drift | yes | `core/**` only `EntityType.ITEM`, `LinkKind` (`ABOUT`+`ITEM`, `HOLDS`, `LOCATED_IN`); `tests/architecture` untouched; only `11.sqm` added |

- [x] Every owner answer in `decisions.md` is fulfilled (one wording point, F2: "abra directamente el diálogo")
- [x] Every walkthrough case runs as `@ui`: `web/e2e/holdings.spec.ts:530`, `:620`, `:696`

## 2. Test quality

- [x] Scenarios assert values (quantities, rows, counts, messages); the walkthrough's "no total" check is weak (F7)
- [x] Edge cases tested: zero, negative, non-number, 13 digits, 7 decimals, 21-char unit, unit-only, quantity-only
- [ ] Coverage thresholds: not checked (`scripts/test.sh coverage` not run, per brief)
- [x] No test weakened, skipped or deleted: changed expectations are mechanical (new type counted/listed, `Migration3Test` drops, `CompositionTest` 9→10); orchestrator scenario fixes (3 rows, `conoce`, list order) are corrections, checked against the data

## 3. Scope discipline

- [x] Only Allowed files: every task commit (c314294 T01, f196db5/7129756 T02, 4b9884e T03, 9763240 T04, d5acd4b T05) checked file by file against its block; the rest are orchestrator `docs(spec)`/`test(acceptance)` fixes
- [x] Nothing from Out of scope (no org "Tiene", no highlight of the new kinds, no list filter)
- [x] No new dependency (no change to `libs.versions.toml`, `package.json`, lockfile); no feature imports another (`features/items` depends on core only); no `common/shared/utils` folders; `check-spdx.sh` and `check-docs.sh` pass

## 4. Findings

| # | Severity | File:line | Finding | Suggested fix |
|---|----------|-----------|---------|---------------|
| F1 | minor | `web/src/components/EntitySelect.tsx:186-188`; spec FR-015 | The create option is hidden while any option contains the typed text (accepted by the owner). FR-015 still says "no exact match", and spec 005 FR-027 keeps create entries. So "Espada" can't be created while "Espada larga" exists. The match ignores case but not accents. | Align FR-015 (and FR-013's "Crear objeto «…»") with the owner's choice, in a `docs(spec)` commit; fold accents in the match |
| F2 | minor | `decisions.md` walkthrough 1; FR-015 | "Crear objeto «…»" opens the usual "Nuevo objeto" dialog before "Tiene «…»". The walkthrough and the owner's quote ("abra directamente el diálogo de la relación") skip that step. The owner's manual test passed. | Ask the owner whether the extra dialog is fine, then write that step into the walkthrough and FR-015 |
| F3 | minor | `features/links/.../application/HoldingAmount.kt:31` | "0", "-1" and "dos" answer field code `required`, which is misleading. `core/campaign` has no `invalid` code. | Owner-approved task adding `FieldErrorCode.INVALID` in `core/campaign`; or record the reuse in plan §10 |
| F4 | minor | `features/portability/.../domain/PackageRenderer.kt:26-27,187` | The generic renderer hard-codes the `links` key name `cantidad` to write it raw, so portability knows a feature's key | Add a `PortableValue` variant (e.g. decimal text) that `LinksEntries.kt:33` emits |
| F5 | minor | `features/portability/.../domain/HeaderReader.kt:75` | Problems in every block-style reference list now report the key's line, for older keys (`sobre`, `conoce`…) too. That changes spec 013 behaviour and has no unit test (the T03 report says so). | Add a `HeaderReader` unit test; add a line to the spec 016 changelog |
| F6 | minor | `adapters/rest/.../DeletionRoutes.kt:42` | `LinkCountsDto.items = 0` default makes the field optional in OpenAPI, and the web reads a missing value as 0 | Make the field required and update the web stubs (later task) |
| F7 | minor | `web/e2e/holdings.spec.ts:591` | "No total anywhere" only checks that "122,5" is absent from the heading's section | Also check the two rows are separate and no other number appears (FR-011 is covered at API level by HL) |

## 5. Cross-check with implementer report

- T02: the web compile break (`ITEM` missing in the registry) and the list-order fix match commits 9763240 and e596953.
- T03: the five scenario fixes and the "readings only" choice match 5928ba3 and the code. The changed tests are mechanical, as the report claims. It doesn't list the new key-line behaviour as a deviation from older specs (F5).
- T04: changed expectations are only the counted/listed new type, as claimed.
- T05: deviations 1, 2 and 4 match the code (F1, F2). Not in the spec: "Objetos" rows of a contained location have no "Editar"/"×", and there are texts "Nadie lo tiene." and "No está en ninguna ubicación.". These are listed as assumptions in the report, not presented as decided.
- I found no claim the diff contradicts. I could not check coverage and did not run the suites (CI green per brief).

## Agent-introduced assumptions

- I read Kotlin-only Konsist as covering only backend code. The web's selector `kind="ITEM"` in `InventoryBlock.tsx` and `LocationItems.tsx` follows the existing precedent (`OrgLocations.tsx`) and is not a finding.
- I graded F1-F7 minor because the owner's manual test (NFR-008) passed and no FR is unmet in behaviour.
