---
spec: "016"
status: approved         # draft | approved | superseded (owner, 2026-12-12)
---

# Plan — Spec 016 Objects, "Tiene" and "Está en"

> The HOW. The spec is the WHAT. If writing this plan reveals a gap in the spec,
> fix the spec first.

## 1. Approach

Spec 016 adds one entity module, `features/items` (the object, built as `features/concepts` without the common
knowledge block), two typed links with attributes in `features/links` (`HOLDS` and `LOCATED_IN`, each with an
optional quantity and unit, after the precedent of `ATTITUDE_TOWARDS`, whose value and note live in `link`), and
extends `core/entity-graph`, `features/information` ("Trata de"), `features/portability` (format v2), migration
`11.sqm`, `adapters/rest`, `apps/api` and the web. It is the first type added with the eight steps of `modules.md`
"Añadir un tipo de entidad"; writing this plan found no gap in the spec.

**Key ideas:**

- **An object is a concept without a block.** Same name rules, free types in their own table, description and secret
  part with mentions, search document, describer, porting contributor, deletion impact. Its `EntityTypeDefinition`
  has `KnowledgeRole.NONE`. Everything that already works for "any entity type" picks it up from the registry
  (mentions, free relations, "Mencionada en", search, counts, the web selectors).
- **Quantity and unit belong to the link** (spec FR-009, doc 49 §4.1): two new nullable `TEXT` columns of `link`,
  used only by `HOLDS` and `LOCATED_IN`. The quantity is a value object `Quantity` of `features/links/domain`,
  stored as its text with a point (`"2.50"` stays `"2.50"`), never a number in Kotlin, SQL, JSON or YAML. The API
  carries it as a string with a point; the web shows and reads it with a comma.
- **One link per pair** (FR-012, FR-013): a unique partial index per kind, as `FREQUENTS`; `PUT` on an existing pair
  replaces quantity and unit, as `SetAttitude` does.
- **No new name of a type outside the allowed places** (NFR-001): the new files of `links` build their references
  only through the helpers of `LinkUseCases.kt` (`npcRef`, `pcRef`, `locationRef` and a new `itemRef`), so
  `ENTITY_TYPE_EXEMPT_FILES` stays unchanged.
- **Format v2 grows, its number does not:** the new keys are optional, so `formato: 2` stays and every earlier v2
  package still imports; `format/v2/` is regenerated with `formatUpdate`.

**Tasks** (few and large):

1. **T01 Scenarios** (test-writer): the five `.feature` files of spec §6 and the Cucumber steps of every `@api`
   scenario, all `@pending`. Parallel with T02.
2. **T02 Objects backend:** `core/entity-graph` (all of §2.1), migration `11.sqm` (all of §3), `features/items`,
   repository, routes, wiring, search, counts, deletion, "Trata de", format v2 for the object file.
3. **T03 "Tiene" and "Está en" backend:** `Quantity`, use cases, routes, relation rows and their search documents,
   deletion counts and cascades, format keys `tiene`/`esta_en` and their checks, round trip, performance data.
   After T02.
4. **T04 Web objects:** section, creation dialog, sheet, "Tipos", badge and filter, mentions, counts, "Vincular a…",
   the group "Información", the delete dialog. After T02, parallel with T03.
5. **T05 Web "Tiene" and "Está en":** "Inventario" on both sheets, the relation dialog, "Lo tienen", "Está en", the
   location's "Objetos", the "Relaciones" section, deletion summaries; Playwright for the walkthrough. After T03, T04.

Then the orchestrator: docs (US-036 `done`, roadmap row 13), the manual test script (NFR-008), the review. **New
dependencies:** none (NFR-006); a task that thinks it needs one stops and reports.

## 2. Components and contracts

### 2.1 `core/entity-graph` (T02; the only `core/**` changes, NFR-001)

| File | Change |
|------|--------|
| `EntityType.kt` | New `ITEM` (KDoc: an object of the story, spec 016), last in the enum |
| `LinkKind.kt` | `ABOUT` targets gain `ITEM`; new `HOLDS(setOf(NPC, PC), setOf(ITEM))` (a PC or an NPC has an object) and `LOCATED_IN(setOf(ITEM), setOf(LOCATION))` (an object is in a location), before `MENTION` |
| `src/test/`, `api/entity-graph.api` | Tests of both; the API dump |

`MentionField` is unchanged (`DESCRIPTION`, `SECRET`). Every `when` over `LinkKind` must compile again; until T03 a
branch for the new kinds returns what a kind without attributes returns.

### 2.2 `features/items` (T02, new module)

Package `io.github.ertyio.suiterol.features.items`; copy `features/concepts` without the block.

| Part | Contents |
|------|----------|
| `domain/Item.kt` | `Item(id, name, disambiguator, description, types, secret, createdAt, updatedAt)`, `toRef()`, `toSearchDocument()` (fields `name`, `disambiguator`, `description`, `tags`, `secret`, as the concept's without the block); `ItemRef(id, name, disambiguator, types)`; `itemOrder`; `STARTING_TYPES` = `reliquia`, `mágico`, `mundano`, `material`, `arma`, `documento`, `tesoro` (this order) |
| `domain/ItemTypes.kt` | `suggestTypes`, `canonicalType`, as `ConceptTypes.kt` |
| `application/` | `Ports.kt`; `ItemUseCases.kt` (create with the duplicate flow, get, list, update patch, suggest types); `Deletion.kt` (`ItemLinkTies`: mentions, freeRelations, informationItems; T03 adds holders and locations); `ItemDescriber.kt`; `ItemPorting.kt` (keys `nombre`, `distintivo`, `tipos`; sections `Descripción`, `Secreto (solo DM)`); `ItemPackaging.kt` (folder `objetos`, `tipo: objeto`, label "Objetos", after `conceptos`, one sample); `ItemType.kt` (the definition, `KnowledgeRole.NONE`); `Errors.kt` |

### 2.3 `features/links`

| Part | Task | Contents |
|------|------|----------|
| `MentionUseCases.kt` (`LinkImpact`) | T02 | Counts `holds` and `locatedIn` (either direction), zero until T03 creates links |
| `domain/Quantity.kt` | T03 | `Quantity.parse(text)` (throws on invalid): `^[0-9]{1,12}(\.[0-9]{1,6})?$` with at least one non-zero digit; `text` kept as given. `LinkUnit`: trimmed, 1-20 characters, blank = absent. Pure, unit-tested with every case of FR-009 |
| `domain/Link.kt` | T03 | `Link` gains `quantity: String?`, `unit: String?`; read models `HeldItem`, `ItemHolder`, `ItemLocation`, `ItemAtLocation` (with `relativePath`), each with link id, quantity and unit |
| `application/HoldingUseCases.kt` | T03 | `SetHolding(itemId, holderId, quantity?, unit?)`: the holder is an NPC or a PC (looked up with `npcRef`/`pcRef`, else `EntityNotFound`), the object exists; insert, or replace the attributes; `relationsChanged`. `RemoveHolding` (`LinkNotFound` when absent). `HoldersOfItem` (by name ignoring case and accents, then disambiguator), `InventoryOfNpc`, `InventoryOfPc` (by object name, then disambiguator) |
| `application/LocatedInUseCases.kt` | T03 | `SetLocatedIn`, `RemoveLocatedIn`, `LocationsOfItem`, `ItemsOfLocation(locationId, includeContained)` with the relative path of `NpcsOfLocation`; one row per link (FR-011) |
| `LinkUseCases.kt` | T03 | `internal fun itemRef(id)`; nothing else |
| `domain/TypedRelation.kt` | T03 | `HOLDS("tiene", "en manos de", {NPC, PC}, {ITEM}, LinkKind.HOLDS)`, `LOCATED_IN("está en", "alberga", {ITEM}, {LOCATION}, LinkKind.LOCATED_IN)`, after `SPECIALIZES` |
| `RelationRowUseCases`, relation search documents | T03 | List, filter and index both kinds through their readings; the typed row carries quantity and unit |
| `HighlightUseCases` | T03 | Rejects a highlight on `HOLDS` or `LOCATED_IN`, as on other kinds a PC cannot highlight (spec §3) |
| `LinksPortingKeys`, `LinksPorting`, `LinksChecks` | T02, T03 | §3: `sobre` admits `objetos/` (T02); `tiene`, `esta_en` and their checks (T03) |

Deleting a holder, a location or an object already removes all its links (`removeLinks`); T03 proves it with tests
and adds the counts to `NpcLinkTies`, the PC's and the location's ties and `ItemLinkTies` (FR-008, FR-019).

### 2.4 `adapters/rest` routes

Paths and shapes follow the organization's members and locations (`RelationRoutes.kt`). Errors are Problem
Details; a rejected quantity or unit is `400 validation-failed` naming `quantity` or `unit` (NFR-003).

| Route (under `/api/campaigns/{campaignId}`) | Task | Body / response |
|-------|------|-----------------|
| `GET/POST /items`, `GET/PATCH/DELETE /items/{itemId}` | T02 | As `ConceptRoutes.kt`: `ItemDto(id, name, disambiguator, description, types, secret, createdAt, updatedAt)`, list of `ItemRefDto`, `409 duplicate-name` |
| `GET /item-types?prefix=` | T02 | Suggestions (FR-003) |
| `GET /items/{itemId}/deletion-impact` | T02, T03 | `ItemDeletionImpactDto(mentions, freeRelations, informationItems, holders, locations)` |
| `PUT/DELETE /items/{itemId}/holders/{holderId}`, `GET /items/{itemId}/holders` | T03 | Body `LinkQuantityBody(quantity: String?, unit: String?)`; `ItemHolderDto(linkId, holder, quantity, unit)`; `DELETE` → `204` |
| `GET /npcs/{npcId}/items`, `GET /player-characters/{pcId}/items` | T03 | `HeldItemDto(linkId, item: ItemRefDto, quantity, unit)` |
| `PUT/DELETE /items/{itemId}/locations/{locationId}`, `GET /items/{itemId}/locations` | T03 | Body `LinkQuantityBody`; `ItemLocationDto(linkId, location, path, quantity, unit)` |
| `GET /locations/{locationId}/items?includeContained=` | T03 | `ItemAtLocationDto(linkId, item, location, relativePath, quantity, unit)` |
| Existing: search, mentions, relations, about, counts, deletion impacts, export, import | T02, T03 | Accept `ITEM`, `HOLDS`, `LOCATED_IN`; `TypedRelationDto` gains `quantity`, `unit`; the impacts of NPC, PC and location gain `items` (T03) |

The "Relaciones" section creates and removes both kinds through these `PUT`/`DELETE` routes (plan 010 §2.6: no
generic route).

### 2.5 `apps/api` (T02, T03)

`api/types/ItemWiring.kt` and one line in `ENTITY_TYPES` (T02); `CampaignServices`, `Composition.kt`, `Server.kt`
(steps 3 and 6 of `modules.md`). T03 wires the use cases of §2.3 into the `links` services. The performance tests
(search, export, import, sheet reads) get objects (T02) and "Tiene"/"Está en" with quantities (T03) in their data.

### 2.6 Web

| Piece | Task | Contents |
|-------|------|----------|
| `features/items/entityType.tsx`, its line in `entityTypes/index.ts`, `entityTypes.ITEM.*` in `es.json` | T04 | "Objeto", "Nuevo objeto", "Crear objeto «…»", empty text, the count of the campaign dialog; `filterOrder` and `selectorOrder` after the concept |
| `features/items/ItemsPage.tsx`, `ItemCreateModal.tsx`, `ItemTypesInput.tsx`, `ItemSheet.tsx` | T04 | As the concept's; side bar after "Conceptos del mundo"; sheet order of FR-004, with the two groups left for T05 |
| `components/quantity.ts` | T05 | `formatQuantity("2.50")` → `"2,50"`; `parseQuantity("2,5")` → `"2.5"` or an error (a point or any other separator is invalid); `relationSuffix(q, u)` → `" · 2,5 kg"`, `" · 3"`, `" · un saco"`, `""` (FR-010) |
| `components/LinkQuantityDialog.tsx` | T05 | The dialog of FR-015/FR-016: title passed in, optional "Cantidad" and "Unidad", "Guardar"/"Cancelar", field errors from a 400 |
| `components/InventoryBlock.tsx` | T05 | FR-014/FR-015, used unchanged by `NpcSheet.tsx` (after "Organizaciones") and `PcSheet.tsx` (tab "Inventario" after "Ubicaciones conocidas") |
| `features/items/ItemHolders.tsx`, `ItemLocations.tsx` | T05 | "Lo tienen", "Está en" (FR-012, FR-013) |
| `features/locations/LocationItems.tsx` | T05 | "Objetos" after "PNJs que la frecuentan", the switch and "en <ruta>" as `LocationPeople` |
| `features/relations/typedKinds.ts`, `TypedChip.tsx`, `RelationDialog.tsx`, `typedReading.ts` | T05 | Two more kinds with their ends (link-kind admission), chip "tiene · 2,5 kg", fields "Cantidad"/"Unidad" when marked (as `AttitudeFields`) |
| Delete dialogs of NPC, PC, location | T05 | The new counts (FR-019) |

## 3. Data model and format v2

**Migration `11.sqm`** (T02, the whole schema change; `1.sqm`-`10.sqm` unchanged, NFR-002):

```sql
CREATE TABLE item (...);                      -- the columns of world_concept (10.sqm)
CREATE INDEX item_name_key ON item(name_key);
CREATE TABLE item_type (...);                 -- as world_concept_type, with item_id
ALTER TABLE link ADD COLUMN quantity TEXT;    -- HOLDS and LOCATED_IN only; text with a point
ALTER TABLE link ADD COLUMN unit TEXT;
CREATE UNIQUE INDEX link_holds_unique ON link(source_id, target_id) WHERE kind = 'HOLDS';
CREATE UNIQUE INDEX link_located_in_unique ON link(source_id, target_id) WHERE kind = 'LOCATED_IN';
```

A migration test opens a campaign at version 10 with data and checks nothing is lost. `PortingRoundTripTest`
enumerates the new type (step 8).

**Format v2** (FR-021-FR-023; additions to plan 014 §3):

| `tipo` | Header keys | Body |
|--------|-------------|------|
| `objeto` (folder `objetos/`, index label "Objetos", after `conceptos/`) | `nombre`*, `distintivo`, `tipos` (items, T02); `esta_en` (links, T03); `relaciones`; `creado`, `modificado` | `## Descripción`, `## Secreto (solo DM)`, generated `## Vínculos` |
| `pj`, `pnj` | + `tiene` (T03) | unchanged |
| `informacion` | `sobre` admits `objetos/` (T02) | unchanged |

- Entries of `tiene` and `esta_en`: `id`, `destino`* (a reference), `cantidad` (written raw, `OutRaw`, with a point
  and every stored digit; read as the scalar's text, never through a number), `unidad`. Written only in the
  source's file; no `destacada_por`. `Vínculos` readings: "tiene", "en manos de", "está en", "alberga".
- Import errors (FR-022, after file and line): `«cantidad» no es una cantidad válida: <texto>`; `«unidad» supera los
  20 caracteres`; `«tiene» debe apuntar a un objeto`; `«tiene» solo puede estar en un PJ o un PNJ`; `«esta_en» debe
  apuntar a una ubicación`; `«<clave>» repite el vínculo con <destino>`. A reference outside the package is the
  existing warning.
- `format/v1/` stays byte-identical; `format/v2/` is regenerated (`formatUpdate`) and drift-checked.

## 4. Test strategy

| Level | Location | What it proves |
|-------|----------|----------------|
| Unit (core) | `core/entity-graph/src/test` | Admission of the new kinds and of `ABOUT` |
| Unit | `features/items/src/test` | Name rules, duplicate flow, types and suggestions, mentions, search document, deletion, porting, definition |
| Unit | `features/links/src/test` | `Quantity` and unit (every invalid case), one link per pair, replace, list orders, sub-locations, relation rows and readings, deletion counts, porting keys and checks |
| Integration | `adapters/persistence-sqlite/src/test` | Migration 10 → 11 without loss; object repository; quantity text round trip (`"0.000001"`, `"123456789012.5"`, `"2.50"`) |
| `apps/api` | `apps/api/src/test` | Route limits and malformed input the scenarios do not cover; format and OpenAPI drift; performance tests with the new data |
| Architecture | `tests/architecture` | Existing rules; `EntityTypeRule.kt` unchanged (`git diff` empty) |
| Acceptance (`@api`) | the five `.feature` files | Every FR sentence §8 marks "Acceptance" |
| Web unit | `web/src` | Texts, empty states, orders, `quantity.ts`, dialog states, chips, deletion summaries |
| E2E (`@ui`) | `web/e2e/items.spec.ts` (T04), `web/e2e/holdings.spec.ts` (T05) | The `@ui` scenarios and the walkthrough; keyboard (NFR-005) |

Tags: `@spec-016 @FR-nnn @Tnn @pending` plus `@api` or `@ui`; a task removes `@pending` once its scenario passes.
T02 and T03 change persistence: each runs the whole `e2e`.

## 5. Risks and mitigations

| Risk | Mitigation |
|------|------------|
| A quantity loses digits through a `Double` (JSON, YAML, SQL) | String end to end; `OutRaw` on export, the scalar's text on import; tests with 12 + 6 digits and trailing zeros at every level |
| A new `links` file names a type and Konsist fails, tempting an edit of the exempt list | The rule of §1 (ref helpers); briefs forbid editing `EntityTypeRule.kt`; a needed exemption stops the task and goes to the owner |
| T03 and T04 run in parallel and the contract changes under T04 | T04 calls only T02's routes and touches no generated file; T03 owns `openapi.json` and `schema.d.ts`; the orchestrator regenerates at merge |
| The section's dialog and the sheets' dialog drift apart | One `LinkQuantityDialog`; the section dialog reuses its fields |

## 6. Out of scope (technical)

- A generic "simple entity" kernel shared by concepts and objects (P11, end-of-M1a review).
- A generic route for typed relations; moving link attributes to their own table.

## 7. Task breakdown guidance

T01 ∥ T02 → (T03 ∥ T04) → T05. T03 and T04 share no file. T05 needs T03's routes and T04's sheet. Full suite after
T01 + T02, after T03 + T04 and before `build-done`. The orchestrator does small fixes at merge time, the docs and the
manual-test script.

## 8. Traceability (second reading, before launching any task)

Files: **OB** `tests/acceptance/features/items/objects.feature`; **HL** `…/items/holds-and-located-in.feature`;
**AO** `…/information/about-objects.feature`; **FO** `…/portability/format-v2-objects.feature`; **JO**
`…/journeys/objects.feature`. Each task's Allowed files include the files of its `@Tnn` scenarios. Checked again
after T01 (its final titles replace these).

| FR (sentence) | Main level | Scenario(s) (file) | Task | Fixed texts / assumptions for the brief |
|---------------|-----------|-------------|------|-------------------------------|
| FR-001 save with only a name; duplicate asks a disambiguator; another type may share it | Acceptance | "Crear un objeto solo con su nombre"; "Objeto con el mismo nombre pide distintivo"; "Un objeto y un PNJ pueden llamarse igual" (OB) | T02 | duplicate flow of spec 005 |
| FR-002 list order (API) | Acceptance | "Crear un objeto solo con su nombre" (list in order) (OB) | T02 | — |
| FR-002 section place, rows, "Nuevo objeto", empty text | Vitest + e2e | `@ui` "La sección lista los objetos con sus tipos" (OB); walkthrough 2 | T04 | "Objetos", "Nuevo objeto", "Todavía no hay objetos. Crea el primero." |
| FR-003 several free types; suggestions; existing spelling | Acceptance | "Varios tipos libres"; "Se sugieren los tipos de partida y los usados"; "Un tipo escrito igual que otro usa el existente" (OB) | T02 | the seven types in order |
| FR-003 field "Tipos" | Vitest | walkthrough 2 | T04 | "Tipos" |
| FR-004 sheet order, own URL | e2e | `@ui` "La ficha del objeto" (OB) | T04 | "Descripción", "Tipos", "Lo tienen", "Está en", "Relaciones", "Información", "Mencionada en" |
| FR-004 texts optional, 10 000; no attribute fields, no block | Acceptance | "Descripción y parte secreta opcionales"; "La ficha no tiene peso, valor ni rareza" (OB) | T02 | — |
| FR-005 free relations, selectors, group | Acceptance + Vitest | "Relación libre con un objeto" (OB) | T02, T04 | — |
| FR-006 search result, document fields, badge, filter | Acceptance | "Buscar un objeto por su tipo"; "Filtrar la búsqueda por objeto" (OB) | T02, T04 | "Objeto" |
| FR-006 `@` suggestions, `MENTION`, field names | Acceptance | "Mencionar un objeto" (OB); walkthrough 2 | T02, T05 | "descripción", "parte secreta" |
| FR-007 counts in the API and the campaign dialog | Acceptance + Vitest | "La campaña cuenta sus objetos" (OB) | T02, T04 | after the concepts |
| FR-008 summary counts (mentions, relations, Tiene, Está en, information) | Acceptance + Vitest | "Eliminar un objeto muestra su impacto" (OB) | T03, T04 | §9.2 |
| FR-008 one transaction; mentions plain text; items, holders, locations stay | Acceptance | "Eliminar un objeto quita sus relaciones y deja sus menciones como texto" (OB) | T03 | — |
| FR-009 quantity and unit of the link, own per relation | Acceptance | "Cantidad decimal y unidad"; "Unidad sin cantidad"; "Cantidad sin unidad" (HL) | T03 | — |
| FR-009 invalid quantity or unit rejected, nothing saved | Unit + Acceptance | "Cantidad no válida se rechaza" (Esquema: 0, -1, "dos", 13 cifras, 7 decimales); "Unidad demasiado larga se rechaza" (HL) | T03 | 400 naming `quantity` / `unit` |
| FR-009 comma in the interface, kept digit by digit | Vitest + e2e | `@ui` "La cantidad se escribe con coma" (HL) | T05 | §9.1 |
| FR-010 display " · " and its variants | Vitest | `quantity.ts`; walkthrough 1 | T05 | " · 2,5 kg", " · 3", " · un saco" |
| FR-011 no sum, two rows apart | Acceptance | "Dos cantidades del mismo objeto no se suman" (HL) | T03 | — |
| FR-012 one link per pair, several holders, order, only PC or NPC | Acceptance | "Un PNJ tiene un objeto"; "Varios portadores a la vez"; "Un par admite un solo Tiene"; "Una organización no puede tener un objeto" (HL) | T03 | §10 |
| FR-012 group "Lo tienen", badge, "Añadir…", "Editar", "×" | Vitest + e2e | walkthrough 2 | T05 | "Lo tienen", "Añadir…", "Editar" |
| FR-013 one link per pair, several locations, sub-locations with the path | Acceptance | "Un objeto está en dos ubicaciones"; "La ubicación lista los objetos de sus sububicaciones con la ruta" (HL) | T03 | — |
| FR-013 groups "Está en" and "Objetos", switch, "Crear … «…»", empty text | Vitest + e2e | `@ui` "Añadir un objeto desde la ubicación" (HL); walkthrough 1 | T05 | "Incluir las ubicaciones contenidas", "en <ruta>", "No hay objetos en esta ubicación." |
| FR-014 same block on both sheets, places, order, empty text | Vitest + e2e | `@ui` "El inventario del PJ" (HL); walkthrough 1, 2 | T05 | "Inventario", "Sin objetos en el inventario." |
| FR-015 selector without held ones, create, dialog at once, "Cancelar" keeps the object, "Editar", "×" with confirmation | e2e + Vitest | `@ui` "Añadir al inventario un objeto nuevo abre el diálogo"; `@ui` "Quitar del inventario conserva el objeto" (HL); walkthrough 1, 2 | T05 | "Añadir al inventario", "Tiene «…»", "Cantidad", "Unidad", "Guardar", "Cancelar", "¿Quitar «…» del inventario de …?" |
| FR-016 same dialog from the object and the location; titles; every sheet updated | Vitest + e2e | walkthrough 1 | T05 | "Está en «…»", "«…» está aquí" |
| FR-017 holding implies nothing | Acceptance | "Tener un objeto no le da ubicación"; "Eliminar al portador no mueve el objeto" (HL) | T03 | — |
| FR-018 two kinds, readings, quantity in the row, filter, search by reading, no knowledge | Acceptance | "La sección Relaciones lista Tiene y Está en con su cantidad"; "Buscar por en manos de" (HL) | T03 | "tiene", "en manos de", "está en", "alberga" |
| FR-018 chip with quantity; basic category; fields when marked | Vitest + e2e | `@ui` "Categoría básica tiene pide cantidad y unidad" (HL); walkthrough 3 | T05 | "tiene · 2,5 kg" |
| FR-019 cascades and summary counts | Acceptance + Vitest | "Eliminar un PNJ quita su Tiene y cuenta en el resumen"; "Eliminar una ubicación quita sus Está en" (HL) | T03, T05 | §9.2 |
| FR-020 about an object; the item stays when the object goes | Acceptance | "Una información trata de un objeto"; "Eliminar el objeto conserva la información" (AO) | T02 | — |
| FR-020 "Vincular a…" offers objects; group "Información" | Vitest | selector and `InformationBlock` tests | T04 | "Vincular información existente" |
| FR-021 object file, index, keys, sections, `sobre` | Acceptance | "Objetos en el paquete" (FO) | T02 | §3 |
| FR-021 `tiene`, `esta_en`, `cantidad` with a point, readings | Acceptance | "Tiene y Está en con cantidad en el paquete" (FO) | T03 | §3 |
| FR-022 older packages import; errors; warning | Acceptance | "Un paquete sin objetos se sigue importando" (T02); "Una cantidad no válida no se importa"; "Un Tiene en un fichero que no es PJ ni PNJ no se importa" (T03) (FO) | T02, T03 | §3 messages |
| FR-023 same files twice; every digit | Acceptance | "Importar y reexportar con objetos da lo mismo" (FO) | T03 | "0,000001", "123456789012,5" |
| Walkthrough 1-3 | e2e | `@ui` "Los lingotes de vidriacanto"; "La Aguja del Alba cambia de manos"; "El almacén del puerto" (JO) | T05 | `decisions.md` |
| NFR-001-NFR-003 | Architecture, unit, drift | — | T02, T03 | exempt list unchanged |
| NFR-004 | Performance tests | — | T02, T03 | — |
| NFR-005 | e2e by keyboard | `@ui` of OB, HL, JO | T04, T05 | — |
| NFR-008 | Manual | script per FR | orchestrator | — |

## 9. Points for the owner (approved, 2026-12-12)

1. **Invalid quantity in the interface (FR-009):** the field accepts digits and one comma; a point is invalid (in
   Spanish "1.000" reads as a thousand). The message under the field, also shown for the server's 400: «Escribe un
   número mayor que cero, con coma para los decimales (hasta 12 cifras y 6 decimales).»; for the unit: «Hasta 20
   caracteres.»
2. **Deletion summaries (FR-008, FR-019):** the counts read «N objetos en su inventario» (PC, NPC), «N objetos en
   esta ubicación» (location), «N portadores» and «N ubicaciones» (object), in the style of the existing summaries.

## 10. Agent-introduced assumptions

- Code names: module `features/items`, `ITEM`, `Quantity`, `itemRef`, the files and DTOs of §2; the routes of §2.4
  (holders and locations under `/items/{itemId}`, inventories under the holder), mirroring organizations.
- The quantity is text with a point in the database, the API and the package, with a comma only in the interface;
  leading zeros are kept as typed; a blank unit is no unit.
- `formato: 2` stays; the import messages of §3; a holder that is not a PC or an NPC answers `404`, as a member
  that is neither does ("Una organización no puede tener un objeto").
- Holders are listed by name only, NPCs and PCs mixed; a highlight on the new kinds is rejected.
- The UI texts of §9 (open for the owner).
- A quantity that is zero, negative or not a number answers the field code `required` (as T03 built it), because
  `core/campaign` has no `invalid` code; adding one would change `core` (review F3, owner: recorded here, 2026-12-12).
