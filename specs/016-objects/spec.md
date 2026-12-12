---
id: "016"
slug: objects
status: implemented      # draft | approved | in-progress | implemented | superseded
stories: [US-036]
adrs: [ADR-0002, ADR-0007, ADR-0009, ADR-0010, ADR-0015, ADR-0019]
branch: spec/016-objects
owner_session: m1a-016-spec
approved_by: owner (2026-12-12) # human approval is required before status: approved
---

# Spec 016 — Objects, "Tiene" and "Está en"

## 1. Problem

A relic three factions are after, or a stolen cargo, is a common thread of a campaign, and today it fits only in an
information item or in text. The owner decided an **object** entity for the story, not for bookkeeping: a sheet with
free types and texts, two typed relations — **Tiene** (a PC or an NPC has the object) and **Está en** (the object is
in a location) — each with an optional decimal quantity and unit of its own, and an "Inventario" field on the PC's
and NPC's sheets (US-036; doc 49 §3.2, §4.1, §4.2; doc 51). Nothing is added up or inferred: holding an object gives
it no location, and two quantities of the same object stay apart.

This is also the first entity type added after the type registry (spec 015, ADR-0019): the type is added with the
steps of `modules.md` "Añadir un tipo de entidad", and nothing else names it.

The owner's decisions behind this spec, with the FRs that fulfil them, and the DM walkthrough are in
[`decisions.md`](decisions.md).

## 2. Scope

- **Objects:** a new entity with its own side-bar section, sheet, free multiple types, description and secret part;
  search, mentions, free relations, "Mencionada en", safe deletion, contextual navigation and campaign counts, as the
  other entities have.
- **Typed relations "Tiene" (PC or NPC → object) and "Está en" (object → location),** each with an optional quantity
  and unit; on the sheets of the four types and in the "Relaciones" section.
- **"Inventario"** on the PC's and NPC's sheets: the "Tiene" relations, with "Añadir al inventario" and "×".
- **"Trata de":** an information item may be about an object.
- **Format v2** extended with objects and both relations; packages in format v1 and in the v2 of spec 014 still
  import.
- **Architecture:** a new module `features/items` (`modules.md` §5) added with the steps of `modules.md` "Añadir un
  tipo de entidad"; `features/links`, `features/information`, `features/portability` and the web registry extended.
- **Docs:** US-036 goes to `done` when implemented; roadmap row 13; `format/v2/`.

### Principles check (introduction.md, Niveles de valor)

| Question | Answer |
|----------|--------|
| Does it force classifying anything during the session? | no — an object needs only its name; types, texts, quantity and unit are optional |
| Does it pass knowledge on through group membership or a relation? | no — no object has a common-knowledge block, and no relation gives a PC anything (FR-018) |
| Does it rewrite anything already communicated to a character? | no |
| Does it need AI to be useful? | no |
| Does it expose the game master's current sheets to a player? | no — everything stays the game master's; the secret part is marked as such |
| Does it make anyone write the same thing twice? | no — one "Tiene" per holder and object, edited from either sheet; nothing derived is stored (FR-016, FR-017) |

### API shape

Paths and payloads are fixed in the plan and the generated OpenAPI.

| Operation | Purpose | FR |
|-----------|---------|----|
| List, create, read, update, delete objects (under `/api/campaigns/{campaignId}/items`) | The section and the sheet | FR-001-FR-004, FR-008 |
| Object type suggestions | The "Tipos" field | FR-003 |
| Deletion impact of an object | The delete dialog | FR-008 |
| Add, change and remove a "Tiene" and an "Está en", with quantity and unit; list them from either end | Inventory, object and location sheets, "Relaciones" section | FR-009-FR-016 |
| Existing endpoints of search, mentions, relations, "Sobre" links, counts, deletion impact, export and import | Accept the new type and kinds | FR-005-FR-007, FR-018-FR-023 |

## 3. Out of scope

- **"Tiene" from an organization:** written as a free relation; the game master deduces it from members or locations
  (owner, doc 51). The organization's sheet shows no derived "objects of its members or locations" (M3, doc 49 §10).
- **"Tiene pistas sobre" (NPC → object):** postponed to the session tools of M1b (owner, doc 51 Q4); written as a
  free relation meanwhile.
- Adding up quantities, stock or balance, a single holder or a single location, possession history, an object inside
  an object (a free relation), unit conversion.
- A common-knowledge block for objects; a portrait or image of an object (doc 51 H07, end-of-M1a review and M1c).
- Fields for holder, whereabouts, ownership, state, rarity, weight, value, attunement or statistics (doc 49 §3.2).
- Highlighting a "Tiene" or an "Está en" (the PC's "Destacadas"), and the field `destacada_por` for them.
- Aliases, list filters by type or role and the "Añadir relación" button on the sheets: spec `aliases-and-filters`.
  The "Objetos" list has no filter in this spec.
- Converting an information item into an object (US-014/US-015, spec `m1a-should`).

## 4. Functional requirements

**Rules carried over from specs 004-015:** validation answers `400`, an unknown id `404`; campaign isolation; names
unique by name and disambiguator within a type, with the duplicate-name flow (specs 004, 005); free tags trimmed,
1 to 40 characters, no repeats ignoring case and accents (spec 004 FR-011); long texts up to 10 000 characters
(`LONG_TEXT_MAX`); mention tokens `@[Name](entity:<uuid>)` (ADR-0009); every entity write updates its search document
in the same transaction (CLAUDE.md); groups, URLs and back/forward of spec 011; one definition per entity type and
no code naming a type outside the exceptions of spec 015 FR-004.

### Objects (US-036-1, -9)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-001 | When the game master creates an object with only a name, the system shall save it. Name and disambiguator follow the rules of organizations (spec 005 FR-012): a second object with the same name asks for a disambiguator; an object and an entity of another type may share a name. | US-036-1 |
| FR-002 | The side bar shall have a section "Objetos", after "Conceptos del mundo", that lists the campaign's objects alphabetically ignoring case and accents, then by disambiguator; each row shows the name, the disambiguator and the types. It offers "Nuevo objeto", which opens a creation dialog with name and disambiguator; with no object the list says "Todavía no hay objetos. Crea el primero." | US-036-1 |
| FR-003 | An object shall have any number of free types, in a "Tipos" field like the concept's (spec 014 FR-003): it suggests first "reliquia", "mágico", "mundano", "material", "arma", "documento" and "tesoro", then the types used by the campaign's objects that are not among them; a typed type equal to an existing one, ignoring case and accents, uses the existing spelling. No type changes the sheet's fields or any behaviour. | US-036-1 |
| FR-004 | An object's sheet shall show, in this order: name and disambiguator, "Descripción" (rich editor with `@`), "Tipos", the groups "Lo tienen" (FR-012) and "Está en" (FR-013), then "Relaciones", "Información" and "Mencionada en", and the secret part. Description and secret part are optional, up to 10 000 characters, and saved like the other sheets' texts. It has no field for weight, value, rarity, state or any other attribute, and no common-knowledge block. The sheet has its own URL (spec 011 FR-013). | US-036-1, -9 |
| FR-005 | An object shall be an end of free relations with any entity, choosable in every entity selector of the "Relaciones" section and its dialog; its sheet shows them in the group "Relaciones" (spec 011 FR-005, FR-006). | US-036-9 |
| FR-006 | An object shall be a search result with the type badge "Objeto", and the search overlay shall have the type filter "Objeto". Its search document holds the name, disambiguator, description, types and secret part (with the rules of spec 005 FR-020). An object is offered in `@` suggestions with its badge; mentions in its description and secret part create `MENTION` links, and "Mencionada en" names those fields "descripción" and "parte secreta". | US-036-9 |
| FR-007 | A campaign's content counts (spec 005 FR-026) shall include its objects, after the concepts, in the API and in the campaign's delete dialog. | US-036-1 |
| FR-008 | Deleting an object from its sheet shall use the dialog of spec 007 FR-011, whose summary counts its mentions, its free relations, its "Tiene" and "Está en" relations and the information items about it. On confirming, the object, its "Tiene" and "Está en" relations, its free relations, its "Sobre" links and its search document go in one transaction; its mentions become plain text (spec 007 FR-012); the information items and the holders and locations stay. | US-036-4, -9 |

### Quantity and unit (US-036-2, -6, -7)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-009 | A "Tiene" or an "Está en" shall have an optional quantity and an optional unit, both its own: they do not belong to the object, and another relation with the same object keeps its own. The quantity is a positive decimal number of up to 12 digits before the decimal separator and 6 after, written with a comma in the interface ("2,5") and kept exactly as written, digit by digit, never rounded nor converted to a floating-point number. The unit is free text, trimmed, of 1 to 20 characters. A unit without a quantity is allowed ("un saco"); a quantity without a unit too. Zero, a negative number, more digits than allowed, or a text that is not a number is rejected as invalid and nothing is saved. | US-036-2, -6 |
| FR-010 | Wherever a "Tiene" or an "Está en" is shown, its quantity and unit shall follow the object's or the other end's name, separated by " · ": "Lingotes de vidriacanto · 2,5 kg", "· 3" with no unit, "· un saco" with no quantity, nothing with neither. | US-036-2 |
| FR-011 | The system shall never add up, compare or derive quantities: two relations with the same object show their quantities apart, and no total is shown anywhere. | US-036-7 |

### "Tiene" and "Inventario" (US-036-2, -3, -4, -5, -8)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-012 | The system shall store "Tiene" as one link from a PC or an NPC to an object (`HOLDS`); a pair admits one, and its quantity and unit are edited in it. An object may be held by several PCs and NPCs at once. The object's sheet lists its holders in the group "Lo tienen", each with its type badge and quantity (FR-010), alphabetically, with "Añadir…" (a PC and NPC selector without those already in the group) and, per row, "Editar" and "×". | US-036-2, -9 |
| FR-013 | The system shall store "Está en" as one link from an object to a location (`LOCATED_IN`); a pair admits one, with its own quantity and unit. An object may be in several locations at once. The object's sheet lists them in the group "Está en", with "Añadir…" (a location selector without those already in the group, that also offers "Crear ubicación «…»" as spec 005 FR-027), "Editar" and "×". A location's sheet shows, after "PNJs que la frecuentan", the group "Objetos" with the objects in it and their quantity, the switch "Incluir las ubicaciones contenidas" and, for an object in a sub-location, "en <ruta>" (as the NPCs of the location sheet); with no object it says "No hay objetos en esta ubicación." The location's group has "Añadir…" (an object selector that also offers "Crear objeto «…»"), "Editar" and "×". | US-036-5 |
| FR-014 | The sheets of an NPC and of a PC shall have the same "Inventario" block, with the same title, list, texts and actions (FR-015): on the NPC's sheet after "Organizaciones", on the PC's sheet as the content of a tab "Inventario" after "Ubicaciones conocidas". It lists the PC's or NPC's "Tiene", each object with its quantity (FR-010), alphabetically; with none it says "Sin objetos en el inventario." Only its place differs between the two sheets (owner, 2026-12-12). | US-036-2 |
| FR-015 | "Añadir al inventario" shall open an object selector, without the objects already in the inventory, that also offers "Crear objeto «…»" for a typed name with no exact match (as spec 005 FR-027). Choosing an object opens at once the relation dialog, titled "Tiene «<objeto>»"; "Crear objeto «…»" first opens the usual creation dialog (spec 005 FR-027), whose "Crear" opens the relation dialog at once (owner, 2026-12-12, review F2). The relation dialog has the optional fields "Cantidad" and "Unidad"; "Guardar" creates the "Tiene", "Cancelar" creates nothing (an object just created stays). "Editar" on a row opens the same dialog filled in. "×" removes the "Tiene" after a confirmation that names it ("¿Quitar «Lingotes de vidriacanto» del inventario de Elira?"); the object stays. | US-036-3, -4 |
| FR-016 | The same dialog (FR-015) shall add and edit a "Tiene" from the object's group "Lo tienen" and an "Está en" from either sheet, titled "Está en «<ubicación>»" from the object and "«<objeto>» está aquí" from the location. Every sheet showing the relation shows the change. | US-036-3, -5 |
| FR-017 | Holding an object shall imply nothing else: the system shall neither create nor ask for a location for the object, nor change any "Está en" when an NPC or a PC holds, drops or gets linked to a location; deleting or moving a holder never moves an object. | US-036-8 |

### Typed relations in the "Relaciones" section (US-036 scope)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-018 | The "Relaciones" section (spec 010) shall list "Tiene" and "Está en" as two more typed kinds, with the chips "tiene" read from the holder and "en manos de" read from the object, and "está en" read from the object and "alberga" read from the location; each chip adds the quantity and unit ("tiene · 2,5 kg"), as the attitude's chip adds its value. Both are offered in the category filter, as basic categories of the relation dialog when the ends admit them (read from "Desde"), and found by search through their readings (spec 010 FR-010). Marking one in the dialog shows the optional fields "Cantidad" and "Unidad", filled in when the relation exists. No relation of either kind gives any PC knowledge (ADR-0015). | US-036 scope |
| FR-019 | Deleting a PC or an NPC shall also remove, in the same transaction, its "Tiene" relations, and deleting a location its "Está en" relations; the objects stay. Their deletion summaries (spec 007 FR-011) add the number of those relations. | US-036-4 |

### "Trata de" (US-036-9)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-020 | An information item shall also be about an object: the `ABOUT` link admits it as a target. The selector "Vincular a…" of the item's sheet offers objects with their badge; the object's sheet has the group "Información" with "Vincular información existente" and "×", as the other sheets (spec 006 FR-005). An item about an object implies no relation and no knowledge. | US-036-9 |

### Format v2 (US-036-6)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-021 | An object shall be a file `objetos/<name>.md` with `tipo: objeto` and the header keys `nombre`, `distintivo`, `tipos`, `esta_en`, `relaciones`, `creado` and `modificado`; its body has `## Descripción`, `## Secreto (solo DM)` and the generated `## Vínculos (generado: se ignora al importar)`, with the rules of spec 013. `Campaña.md` indexes them under "Objetos", after "Conceptos del mundo". The files of PCs and NPCs get the header key `tiene`. Each entry of `tiene` and `esta_en` has `id`, `destino` and the optional `cantidad` (written with a point, digit by digit as stored: `2.5`, never `2.50000001`) and `unidad`; a link is written only in its source's file. The generated `Vínculos` read "tiene", "en manos de", "está en" and "alberga". An information item's `sobre` admits files of `objetos/`. `format/v2/` (`FORMATO.md`, `esquema.json`) describes all of this. | US-036-6 |
| FR-022 | Import shall accept format v1 and v2 packages with and without objects. These are errors (spec 013 FR-017): a `cantidad` that is not valid by FR-009, a `unidad` longer than 20 characters, a `tiene` that points to a file that is not an object or in a file that is not a PC or an NPC, an `esta_en` that points to a file that is not a location, two entries for the same pair. A reference to a file that is not in the package is a warning, as in spec 013 FR-019. | US-036-6 |
| FR-023 | Exporting twice without changes, and importing a package and exporting it again, shall give the same files and contents (spec 013 FR-011, FR-022) with objects, "Tiene" and "Está en" with and without quantity and unit, and "Sobre" links to objects; a quantity keeps every digit ("0,000001", "123456789012,5"). | US-036-6 |

## 5. Non-functional requirements

| ID | Requirement (measurable) |
|----|--------------------------|
| NFR-001 | Module layout of ADR-0002/0009/0010/0019 and `modules.md` §5: `features/items` owns the object, provides its `EntityTypeDefinition` and is registered with the steps of `modules.md` "Añadir un tipo de entidad"; no feature imports another. Changes in `core/**` are limited to `core/entity-graph`: the entity type of the object, the link kinds `HOLDS` and `LOCATED_IN` and the targets of `ABOUT`, each named in the plan. The Konsist rule `entity-type-named-outside` passes with its exempt list unchanged; architecture tests keep passing. |
| NFR-002 | Schema changes are new migrations; existing migrations stay unchanged. Existing campaigns open without loss. |
| NFR-003 | Errors are Problem Details (RFC 9457); a rejected quantity or unit names its field. OpenAPI is regenerated from code, the web client is generated from it, and the drift checks pass; the regenerated `format/v2/` description is part of it. |
| NFR-004 | The existing performance tests (search, export, import) keep passing with objects, "Tiene" and "Está en" in their data. |
| NFR-005 | Everything new is usable with the keyboard only: the section, the creation dialog, "Tipos", the groups' "Añadir…", "Editar" and "×", "Añadir al inventario" and the relation dialog. |
| NFR-006 | Works offline (ADR-0004). No new dependency is expected; any one, its licence and whether it ships are named in the plan and reports and pass the licence check (ADR-0008). |
| NFR-007 | `scripts/test.sh all` and `scripts/test.sh e2e` pass locally and in CI. |
| NFR-008 | Before the review, the owner runs a manual test that covers every FR, from a script of steps per FR written by the orchestrator; its result is recorded in this spec. **Result (2026-12-12):** the owner ran the script of every FR (doc 55) and the test passes. |

## 6. Acceptance

Executable scenarios (source of truth for "done"), Spanish Gherkin, tag `@spec-016`, with the rule of spec 004: every
criterion as `@api`; `@ui` only for what exists only in the interface, plus the walkthrough's cases.

- `tests/acceptance/features/items/objects.feature` (new)
- `tests/acceptance/features/items/holds-and-located-in.feature` (new)
- `tests/acceptance/features/information/about-objects.feature` (new)
- `tests/acceptance/features/portability/format-v2-objects.feature` (new)
- `tests/acceptance/features/journeys/objects.feature` (`@ui`, the three cases of the DM walkthrough)

| Requirement | Scenario(s) (titles may be refined when the `.feature` files are written) |
|-------------|------------------------------------------------------------------------------|
| Walkthrough 1-3 (`decisions.md`) | `@ui` "Los lingotes de vidriacanto"; `@ui` "La Aguja del Alba cambia de manos"; `@ui` "El almacén del puerto" |
| FR-001, FR-002 | "Crear un objeto solo con su nombre"; "Objeto con el mismo nombre pide distintivo"; "Un objeto y un PNJ pueden llamarse igual"; `@ui` "La sección lista los objetos con sus tipos" |
| FR-003 | "Varios tipos libres"; "Se sugieren los tipos de partida y los usados" |
| FR-004 | "Descripción y parte secreta opcionales"; "La ficha no tiene peso, valor ni rareza"; `@ui` "La ficha del objeto" |
| FR-005, FR-006 | "Relación libre con un objeto"; "Buscar un objeto por su tipo"; "Filtrar la búsqueda por objeto"; "Mencionar un objeto" |
| FR-007, FR-008 | "La campaña cuenta sus objetos"; "Eliminar un objeto muestra su impacto"; "Eliminar un objeto quita sus relaciones y deja sus menciones como texto" |
| FR-009, FR-010 | "Cantidad decimal y unidad"; "Unidad sin cantidad"; "Cantidad sin unidad"; "Cantidad no válida se rechaza" (Esquema: 0, -1, "dos", 13 cifras, 7 decimales); "Unidad demasiado larga se rechaza"; `@ui` "La cantidad se escribe con coma" |
| FR-011 | "Dos cantidades del mismo objeto no se suman" |
| FR-012, FR-014, FR-015 | "Un PNJ tiene un objeto"; "Varios portadores a la vez"; "Un par admite un solo Tiene"; `@ui` "Añadir al inventario un objeto nuevo abre el diálogo"; `@ui` "Quitar del inventario conserva el objeto"; `@ui` "El inventario del PJ" |
| FR-013, FR-016 | "Un objeto está en dos ubicaciones"; "La ubicación lista los objetos de sus sububicaciones con la ruta"; `@ui` "Añadir un objeto desde la ubicación" |
| FR-017 | "Tener un objeto no le da ubicación"; "Eliminar al portador no mueve el objeto" |
| FR-018 | "La sección Relaciones lista Tiene y Está en con su cantidad"; "Buscar por en manos de"; `@ui` "Categoría básica tiene pide cantidad y unidad" |
| FR-019 | "Eliminar un PNJ quita su Tiene y cuenta en el resumen"; "Eliminar una ubicación quita sus Está en" |
| FR-020 | "Una información trata de un objeto"; "Eliminar el objeto conserva la información" |
| FR-021-FR-023 | "Objetos en el paquete"; "Tiene y Está en con cantidad en el paquete"; "Un paquete sin objetos se sigue importando"; "Una cantidad no válida no se importa"; "Un Tiene en un fichero que no es PJ ni PNJ no se importa"; "Importar y reexportar con objetos da lo mismo" |
| NFR-001-NFR-003 | Architecture tests (Konsist exempt list unchanged), unit and migration tests, OpenAPI and format drift checks |
| NFR-004 | Existing automated performance tests |
| NFR-005 | `@ui` scenarios driven by keyboard where they apply + review checklist |
| NFR-006, NFR-007 | Licence check, plan and task reports, CI run of the branch |
| NFR-008 | The owner's manual test, recorded before `review-passed` |

## 7. Domain terms

Already in the glossary: "Objeto" (`Item`), "Tiene" (`LinkKind.HOLDS`), "Está en" (`LinkKind.LOCATED_IN`),
"Inventario", "Cantidad" (`Quantity`), and "Relación del mundo" and "Vínculo de información" with objects. No new term.

## 8. Agent-introduced assumptions

> Items marked **New** were introduced while writing this spec; the owner confirmed them on approval (2026-12-12).

- From US-036 (doc 51 H09, H10, H17): one "Tiene" or "Está en" per pair, with its quantity edited in it; comma in the
  interface and point in the package; quantity positive and finite; unit of up to 20 characters; unit without
  quantity allowed; the location's sheet also shows the objects of its sub-locations, with the path.
- **New:** the section's place, after "Conceptos del mundo"; the texts "Nuevo objeto", "Todavía no hay objetos. Crea
  el primero.", the badge and search filter "Objeto" (FR-002, FR-006).
- **New:** seven starting types, suggested first like the concept's ten: "reliquia", "mágico", "mundano" and
  "material" (doc 49's examples) plus "arma", "documento" and "tesoro" (FR-003).
- **New:** the object's sheet order, and the group names "Lo tienen" and "Está en" (FR-004, FR-012, FR-013).
- **New:** the quantity's limits: up to 12 digits before the separator and 6 after, kept digit by digit as written
  ("2,50" stays "2,50"), so that export and import never change it (FR-009, FR-023).
- **New:** the display " · 2,5 kg" and its variants with only a quantity or only a unit (FR-010).
- **New:** on the PC's sheet, "Inventario" is a tab after "Ubicaciones conocidas", like the PC's other relations;
  on the NPC's sheet, a group after "Organizaciones"; the block is the same on both (owner) (FR-014). The empty text "Sin objetos en el inventario."
- **New:** "Cancelar" in the relation dialog keeps an object just created from the selector; "×" asks for
  confirmation, like the other groups' "×" (spec 014 FR-016); each row has "Editar" to change quantity and unit
  (FR-015).
- **New:** "Tiene" and "Está en" are editable from both of their sheets, and the location's group "Objetos" can add
  an object, creating it if it does not exist (FR-012, FR-013, FR-016).
- **New:** the chip readings "en manos de" (the object's side of "tiene") and "alberga" (the location's side of
  "está en"), because "contiene" is already the reading of "dentro de" (FR-018, FR-021).
- **New:** no highlight for "Tiene" or "Está en" in this spec (§3).
- **New:** the import errors of FR-022, among them two entries for the same pair.

## 9. Open questions

- [x] None left. The owner reviewed the DM walkthrough (`decisions.md`) and confirmed the **New** assumptions of §8
  (2026-12-12), adding that the inventory block is the same on the PC's and the NPC's sheets (FR-014).

## 10. Changelog

- 2026-12-12 — created (draft) from US-036, doc 49 (§3.2, §4.1, §4.2, §9.2, §9.5), doc 51 (Q4, H07, H09, H10, H17,
  "Tiene" de organización, "Inventario") and `modules.md` F29
- 2026-12-12 — approved by the owner, with the DM walkthrough and the **New** assumptions of §8; FR-014 states that
  the inventory block is the same on both sheets
- 2026-12-12 — owner's manual test (NFR-008): passes
- 2026-12-12 — review (approved): FR-015 states that "Crear objeto «…»" goes through the usual creation dialog before
  the relation dialog (owner, F2)
- 2026-12-12 — review F5: a problem in a header reference list written as a block is reported at the line of its key,
  for every key (also those of spec 013), as a list written in one line; unit test `HeaderReaderTest`
