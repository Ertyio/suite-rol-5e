---
id: "014"
slug: world-concepts
status: implemented      # draft | approved | in-progress | implemented | superseded
stories: [US-035, US-037]
adrs: [ADR-0002, ADR-0007, ADR-0009, ADR-0010, ADR-0015, ADR-0016, ADR-0017]
branch: spec/014-world-concepts
owner_session: m1a-014-spec
approved_by: owner (2026-12-10) # human approval is required before status: approved
---

# Spec 014 — World concepts, class descriptions and specializations

## 1. Problem

Translating a real campaign (Valdris, doc 50) showed that a world's languages, cultures, peoples, materials, doctrines
and historical milestones have nowhere to live: 115 information items were really one of them, and the most linked
element of the campaign had no sheet. The owner decided a bounded entity of its own, the **world concept**, with free
types, texts and a common-knowledge block (US-035, doc 49 §3.1, ADR-0017). The same closure gives a class or trade a
description apart from its block and the relation "es especialización de", with several parents and no cycles
(US-037, doc 49 §3.3), and lets an information item be about a concept or a class (doc 49 §5.1).

The owner's decisions behind this spec, with the FRs that fulfil them, and the DM walkthrough are in
[`decisions.md`](decisions.md).

## 2. Scope

- **World concepts:** a new entity with its own side-bar section, sheet, free multiple types, description, secret part
  and common-knowledge block; search, mentions, free relations, "Mencionada en", safe deletion, contextual navigation
  and campaign counts, as the other entities have.
- **Common knowledge:** a concept is a fourth source (ADR-0017); the block limit becomes 20 000 characters for every
  source (doc 51 Q8).
- **"Trata de":** an information item may be about a concept or a class or trade.
- **Classes and trades:** an optional description, and the typed relation **es especialización de** (class → class),
  with several parents, no self-relation and no cycles, nothing inherited; on the sheets and in the "Relaciones"
  section.
- **Format v2** of the campaign package with all of the above; packages in format v1 still import.
- **Architecture:** a new module `features/concepts` (`modules.md` §5); `features/knowledge`, `features/links`,
  `features/character-classes`, `features/information`, `features/search` and `features/portability` extended.
- **Docs:** US-035 and US-037 go to `done` when implemented; roadmap row 11; `format/v2/`.

### Principles check (introduction.md, Niveles de valor)

| Question | Answer |
|----------|--------|
| Does it force classifying anything during the session? | no — a concept needs only its name; types, texts and block are optional |
| Does it pass knowledge on through group membership or a relation? | no — a concept's block reaches a PC only when the game master copies it (FR-010, FR-011); a specialization inherits nothing (FR-019) |
| Does it rewrite anything already communicated to a character? | no — copies follow ADR-0016: changing or deleting the source never touches them (FR-009, FR-008) |
| Does it need AI to be useful? | no |
| Does it expose the game master's current sheets to a player? | no — everything stays the game master's; the secret part is marked as such |
| Does it make anyone write the same thing twice? | no — a statement about a concept is an information item that is about it (FR-013), not a copy of its text |

### API shape

Paths and payloads are fixed in the plan and the generated OpenAPI.

| Operation | Purpose | FR |
|-----------|---------|----|
| List, create, read, update, delete concepts (under `/api/campaigns/{campaignId}/concepts`) | The section and the sheet | FR-001-FR-004, FR-008 |
| Concept type suggestions | The "Tipos" field | FR-003 |
| Deletion impact of a concept | The delete dialog | FR-008 |
| Class update with description; add and remove a specialization | The class sheet | FR-015-FR-017 |
| Existing endpoints of search, mentions, relations, "Sobre" links, common knowledge, counts, export and import | Accept the new type and kind | FR-005-FR-007, FR-009-FR-014, FR-018, FR-021-FR-025 |

## 3. Out of scope

- **Objects** and their relations ("Tiene", "Está en"), and objects as targets of "Trata de": spec 015.
- **Aliases, list filters by type or role, and the "Añadir relación" button on the sheets:** spec 016. The
  "Conceptos del mundo" list has no filter in this spec.
- **The test campaign and the generator,** and the full AI contract of doc 46 in `FORMATO.md`: spec 017.
- Converting an information item into a concept (US-014/US-015, spec 019 `m1a-should`).
- Special fields depending on a concept's type; a hierarchy between concepts (a dialect of a language is a free
  relation); entities of their own for language, culture, religion, nation, era, creature or spell (doc 49 §3.1).
- A typed link from a PC or an NPC to a concept ("habla", "pertenece a"): a free relation (ADR-0017 §3).
- Inheritance of any kind between classes; a skill or mechanical class system; a secret part for classes; a role
  filter that includes the specializations of a class (US-037, spec 016).
- A portrait or image for a concept.

## 4. Functional requirements

**Rules carried over from specs 004-013:** validation answers `400`, an unknown id `404`; campaign isolation; names
unique by name and disambiguator within a type, with the duplicate-name flow (specs 004, 005); free tags trimmed,
1 to 40 characters, no repeats ignoring case and accents (spec 004 FR-011); long texts up to 10 000 characters
(`LONG_TEXT_MAX`); mention tokens `@[Name](entity:<uuid>)` (ADR-0009); every entity write updates its search document
in the same transaction (CLAUDE.md); groups, URLs and back/forward of spec 011.

### World concepts (US-035)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-001 | When the game master creates a concept with only a name, the system shall save it. Name and disambiguator follow the rules of organizations (spec 005 FR-012): a second concept with the same name asks for a disambiguator; a concept and an entity of another type may share a name. | US-035-1, -7 |
| FR-002 | The side bar shall have a section "Conceptos del mundo", after "Clases y oficios", that lists the campaign's concepts alphabetically ignoring case and accents, then by disambiguator; each row shows the name, the disambiguator and the types. It offers "Nuevo concepto", which opens a creation dialog with name and disambiguator; with no concept the list says "Todavía no hay conceptos. Crea el primero." | US-035-1 |
| FR-003 | A concept shall have any number of free types, in a "Tipos" field like the organization's, which adds and removes them. While the game master types, the field shall suggest, among those that start with the typed text (ignoring case and accents), first "idioma", "cultura", "pueblo", "material", "doctrina", "tradición", "tecnología", "historia", "criatura" and "fenómeno", then the types used by the campaign's concepts that are not among them, alphabetically; it accepts any typed text, and a typed type equal to an existing one, ignoring case and accents, uses the existing spelling. No type changes the sheet's fields or any behaviour. | US-035-1 |
| FR-004 | A concept's sheet shall be laid out as the organization's, without members and locations: name and disambiguator, "Descripción" (rich editor with `@`), the "Conocimiento común" block (FR-009), "Tipos", the groups "Relaciones", "Información" and "Mencionada en", and the secret part. Description and secret part are optional, up to 10 000 characters, and saved like the other sheets' texts. The sheet has its own URL (spec 011 FR-013). | US-035-2 |
| FR-005 | A concept shall be an end of free relations with any entity, choosable in every entity selector of the "Relaciones" section and its dialog; its sheet shows them in the group "Relaciones" (spec 011 FR-005, FR-006). No typed relation has a concept as an end. | US-035-5 |
| FR-006 | A concept shall be a search result with the type badge "Concepto", and the search overlay shall have the type filter "Concepto". Its search document holds the name, disambiguator, description, types, secret part (with the rules of spec 005 FR-020) and block (with the rules of spec 008 FR-019). A concept is offered in `@` suggestions with its badge; mentions in its description, secret part and block create `MENTION` links, and "Mencionada en" names those fields "descripción", "parte secreta" and "conocimiento común". | US-035-5 |
| FR-007 | A campaign's content counts (spec 005 FR-026) shall include its concepts, after the classes and trades, in the API and in the campaign's delete dialog. | US-035-1 |
| FR-008 | Deleting a concept from its sheet shall use the dialog of spec 007 FR-011, whose summary counts its mentions, its free relations, the information items about it and "N PJs conservan su copia del conocimiento común". On confirming, the concept, its block, its free relations, its "Sobre" links and its search document go in one transaction; its mentions become plain text (spec 007 FR-012); the information items and the PCs' copies stay (ADR-0016 §3, ADR-0017 §4). | US-035-8 |

### A concept as a source of common knowledge (US-035, ADR-0017)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-009 | A concept shall have the common-knowledge block of spec 008 (FR-008 to FR-011 and FR-014 to FR-020 apply as to the other sources): "Asignado a N PJs" or "Sin asignar" with its drop-down, the dialog "Actualizar conocimiento común" with "Todos" and "Los activos", the copy in the PC's "Conocimiento común" as a tab named after the concept with the badge "Concepto", "Desactualizado" when the block changes, and copies kept when the block changes, empties or its concept is deleted. | US-035-2, -3 |
| FR-010 | A concept's block shall be copied to PCs only from that block's dialog (FR-009). The PC's sheet shall have no button per concept, and its button "Actualizar conocimiento común" next to the roles (spec 008 FR-013) keeps acting only on the PC's classes. | US-035-3 (ADR-0017 §3) |
| FR-011 | No free relation between a PC and a concept, nor any other link, shall copy, offer or mark anything of the concept's block for that PC. | US-035-4 (ADR-0015 §6) |
| FR-012 | The common-knowledge block of every source (organization, location, class or trade, concept) shall admit up to 20 000 characters; a longer block is rejected as too long, like any other text, and nothing is saved. The other long texts keep their limit of 10 000. | US-035 scope (doc 51 Q8) |

### "Trata de" (US-035-6)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-013 | An information item shall also be about a concept or a class or trade: the `ABOUT` link admits both as targets. The selector "Vincular a…" of the item's sheet offers the six types, each result with its badge; the sheets of a concept and of a class or trade have the group "Información" with "Vincular información existente" and "×", as the other sheets (spec 006 FR-005). | US-035-6 |
| FR-014 | An item about a concept or a class shall imply nothing else: no relation between the entities it is about, no knowledge for any PC. Deleting a class or a concept removes its "Sobre" links and keeps the items; the deletion summaries count those items. | US-035-6, -8 |

### Classes and trades (US-037)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-015 | A class or trade shall have an optional "Descripción" in the rich editor with `@`, up to 10 000 characters, after its name and before its block. It is part of its search document; its mentions create `MENTION` links named "descripción" in "Mencionada en". Copying the block to a PC does not copy the description. A class still has no disambiguator and no secret part. | US-037-1 |
| FR-016 | The system shall store "es especialización de" as one link from the specialization to the more general class (`SPECIALIZES`). A class may have several parents and several specializations; a pair admits one such link. The class's sheet shall have, after "La tienen", the groups "Es especialización de" (its parents) and "Especializaciones" (the classes that are specializations of it), each a world-relation group (spec 011) with "Añadir…" and "×". "Añadir…" opens a class selector, without the class itself and those already in the group, that also offers "Crear clase u oficio «…»" (as spec 005 FR-027); "×" removes the link after a confirmation that names it. Both sheets show the change. | US-037-2 |
| FR-017 | The system shall reject a specialization from a class to itself, or one that would close a cycle (the would-be parent is already, directly or through other classes, a specialization of the would-be child), with a Problem Detail that names the classes, and leave every other link unchanged. In the selectors of FR-016, such a class is shown disabled with "Crearía un ciclo: «Forjador de ecos» ya es especialización de «Herrero»"; in the relation dialog of FR-018 the category "es especialización de" is not offered for such a pair (owner, review finding 1). | US-037-3 |
| FR-018 | The "Relaciones" section (spec 010) shall list the specializations as an eighth typed kind, with the chip "es especialización de" read from the specialization and "tiene como especialización" read from the parent; it is offered in the category filter, as a basic category of the relation dialog when both ends are classes (in each direction that FR-017 allows, read from "Desde"), and found by search through its two readings (spec 010 FR-010). | US-037-2, -3 |
| FR-019 | A specialization shall pass on nothing: a PC or an NPC with a class receives no common knowledge, role, description or link of the classes it specializes; "La tienen" lists only who has that class in their roles; "Actualizar conocimiento común" next to a PC's roles acts only on the classes in those roles. | US-037-4 |
| FR-020 | Deleting a class shall also remove, in the same transaction, its specialization links in both directions; the other classes stay. The deletion summary (spec 008 FR-004) adds the number of those links. | US-037-2 |

### Format v2 (US-035-9, US-037-5)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-021 | Export shall write format version 2 (`formato: 2` in `Campaña.md`), and every package shall carry the `FORMATO.md` and `esquema.json` of version 2, which describe everything of spec 013 FR-012 plus FR-022 and FR-023. The repository keeps `format/v1/` unchanged and adds `format/v2/`. | US-035-9 |
| FR-022 | A concept shall be a file `conceptos/<name>.md` with `tipo: concepto` and the header keys `nombre`, `distintivo`, `tipos`, `relaciones`, `conocimiento_comun_modificado`, `creado` and `modificado`; its body has `## Descripción`, `## Conocimiento común`, `## Secreto (solo DM)` and the generated `## Vínculos (generado: se ignora al importar)`, with the rules of spec 013 (file names, sections, mentions as relative links). `Campaña.md` indexes them under "Conceptos del mundo", after "Clases y oficios". A PC's copy of a concept's block is written like the other copies (spec 013 FR-010). | US-035-9 |
| FR-023 | A class file shall have a `## Descripción` section before `## Conocimiento común`, and the header key `especializacion_de`: a list of references to its parents, each a path or an entry with `id` and `destino`, written only in the specialization's file; the generated `Vínculos` of both classes reads "es especialización de" and "tiene como especialización". An information item's `sobre` admits files of `conceptos/` and `clases/`. | US-037-1, -5 |
| FR-024 | Import shall accept format versions 1 and 2; a version 1 package imports as it did with spec 013. These are errors (spec 013 FR-017): a class that is a specialization of itself; specializations that close a cycle, named in order ("clases/Herrero.md, línea 5: «especializacion_de» forma un ciclo: Herrero → Forjador de ecos → Herrero"); an `especializacion_de` that points to a file that is not a class, or a `sobre` that points to a type it does not admit; a block longer than 20 000 characters. A reference to a file that is not in the package is a warning, as in spec 013 FR-019. | US-035-9, US-037-5 |
| FR-025 | Exporting twice without changes, and importing a package and exporting it again, shall give the same files and contents (spec 013 FR-011, FR-022) with concepts, class descriptions, specializations and "Sobre" links to concepts and classes. | US-035-9 |

## 5. Non-functional requirements

| ID | Requirement (measurable) |
|----|--------------------------|
| NFR-001 | Module layout of ADR-0002/0009/0010 and `modules.md` §5: `features/concepts` owns the concept, implements `EntityDescriber` and its porting, and is registered in `apps/api`; no feature imports another. Changes in `core/**` are limited to `core/entity-graph`: the entity type of the concept, the link kind `SPECIALIZES` and the targets of `ABOUT`, each named in the plan. Architecture tests keep passing. |
| NFR-002 | Schema changes are new migrations; `1.sqm`-`9.sqm` stay unchanged. Existing campaigns open without loss and their blocks of up to 10 000 characters are unchanged. |
| NFR-003 | Errors are Problem Details (RFC 9457); the cycle error carries the classes of the cycle as structured data. OpenAPI is regenerated from code, the web client is generated from it, and the drift checks pass. |
| NFR-004 | Performance (limits apply locally; on CI the test allows 3×): adding a specialization in a campaign with 1 000 classes and 2 000 specialization links, cycle check included, answers in under 200 ms; the existing performance tests (search, export, import) keep passing with concepts in their data. |
| NFR-005 | Everything new is usable with the keyboard only: the section, the creation dialog, "Tipos", the groups' "Añadir…" and "×", and the disabled options of FR-017, which are announced with their reason. |
| NFR-006 | Works offline (ADR-0004). No new dependency is expected; any one, its licence and whether it ships are named in the plan and reports and pass the licence check (ADR-0008). |
| NFR-007 | `scripts/test.sh all` and `scripts/test.sh e2e` pass locally and in CI. |
| NFR-008 | Before the review, the owner runs a manual test that covers every FR, from a script of steps per FR written by the orchestrator; its result is recorded in this spec. **Result (2026-12-11):** the owner ran the script of every FR and every step passes; the owner accepts the test. Two improvements seen during the test are noted for the end-of-M1a review (the "Tipos" suggestions after adding a type, the order and noise of fuzzy search). |

## 6. Acceptance

Executable scenarios (source of truth for "done"), Spanish Gherkin, tag `@spec-014`, with the rule of spec 004: every
criterion as `@api`; `@ui` only for what exists only in the interface, plus the walkthrough's cases.

- `tests/acceptance/features/concepts/world-concepts.feature` (new)
- `tests/acceptance/features/knowledge/concept-knowledge.feature` (new)
- `tests/acceptance/features/information/about-concepts-and-classes.feature` (new)
- `tests/acceptance/features/character-classes/specializations.feature` (new)
- `tests/acceptance/features/portability/format-v2.feature` (new)
- `tests/acceptance/features/journeys/world-concepts.feature` (`@ui`, the three cases of the DM walkthrough)

| Requirement | Scenario(s) (titles may be refined when the `.feature` files are written) |
|-------------|------------------------------------------------------------------------------|
| Walkthrough 1-3 (`decisions.md`) | `@ui` "La Lengua de las Mareas"; `@ui` "Una relación libre no enseña nada"; `@ui` "El Forjador de ecos" |
| FR-001, FR-002 | "Crear un concepto solo con su nombre"; "Concepto con el mismo nombre pide distintivo"; "Un concepto y una organización pueden llamarse igual"; `@ui` "La sección lista los conceptos con sus tipos" |
| FR-003 | "Varios tipos libres"; "Se sugieren los tipos de partida y los usados"; "Un tipo escrito igual que otro usa el existente" |
| FR-004 | "Descripción y parte secreta opcionales"; `@ui` "La ficha del concepto" |
| FR-005 | "Relación libre con un concepto"; "La ficha del concepto muestra sus relaciones" |
| FR-006 | "Buscar un concepto por su tipo"; "Filtrar la búsqueda por concepto"; "La parte secreta del concepto se marca"; "Mencionar un concepto"; "Mencionada en nombra el campo del concepto" |
| FR-007 | "La campaña cuenta sus conceptos" |
| FR-008 | "Eliminar un concepto muestra su impacto"; "Eliminar un concepto deja sus menciones como texto y conserva las copias" |
| FR-009, FR-010 | "Copiar el bloque de un concepto a los PJs activos"; "Cambiar el bloque marca la copia desactualizada"; `@ui` "La copia lleva la marca Concepto" |
| FR-011 | "Una relación libre con un concepto no da su conocimiento" |
| FR-012 | "Un bloque admite 20 000 caracteres"; "Un bloque de más de 20 000 se rechaza" |
| FR-013, FR-014 | "Una información trata de un concepto"; "Una información trata de una clase u oficio"; "Eliminar la clase conserva la información" |
| FR-015 | "Descripción de una clase u oficio"; "Copiar el bloque no copia la descripción"; "Buscar una clase por su descripción" |
| FR-016 | "Una especialización con dos padres"; "Quitar una especialización"; `@ui` "Crear un oficio desde Especializaciones" |
| FR-017 | "No es especialización de sí misma"; "Un ciclo directo se rechaza"; "Un ciclo indirecto se rechaza"; `@ui` "El selector desactiva lo que crearía un ciclo" |
| FR-018 | "La sección Relaciones lista las especializaciones"; "Buscar una especialización"; `@ui` "Categoría básica es especialización de" |
| FR-019 | "Un PJ con una especialización no recibe nada del oficio general" |
| FR-020 | "Eliminar una clase quita sus especializaciones" |
| FR-021-FR-025 | "Exportar en formato 2"; "Conceptos en el paquete"; "Clases con descripción y especializaciones"; "Un paquete en formato 1 se sigue importando"; "Un ciclo en el paquete no se importa"; "Un bloque demasiado largo no se importa"; "Importar y reexportar con conceptos da lo mismo" |
| NFR-001-NFR-003 | Architecture tests, unit and migration tests, OpenAPI drift check |
| NFR-004 | Automated performance test |
| NFR-005 | `@ui` scenarios driven by keyboard where they apply + review checklist |
| NFR-006, NFR-007 | Licence check, plan and task reports, CI run of the branch |
| NFR-008 | The owner's manual test, recorded before `review-passed` |

## 7. Domain terms

Already in the glossary (PR #22): "Concepto del mundo" (`WorldConcept`), "Especialización" (`LinkKind.SPECIALIZES`),
and the extended "Clase u oficio", "Vínculo de información", "Conocimiento común" and "Bloque de conocimiento común".
No new term.

## 8. Agent-introduced assumptions

> Items marked **New** were introduced while writing this spec; the owner confirmed them on approval (2026-12-10).

- From US-035 and doc 51 (assumptions already in the stories, open for the owner's review): the ten starting types
  and that the 20 000 limit applies to every source.
- **New:** the ten starting types are always suggested first, then the campaign's own types, like the relation
  categories of spec 009 FR-016 (not only while the campaign has no concepts) (FR-003).
- **New:** the section's place, after "Clases y oficios" (spec 015 puts "Objetos" after it); the texts "Nuevo
  concepto", "Todavía no hay conceptos. Crea el primero." and the badge and search filter "Concepto" (FR-002, FR-006).
- **New:** the list rows show the types, so that the game master sees the kind of each concept before filters exist
  (spec 016) (FR-002).
- **New:** the concept's sheet follows the organization's order of fields and groups (FR-004).
- **New:** the class description goes between the name and the block; the groups "Es especialización de" and
  "Especializaciones" go after "La tienen", both editable from either class (FR-015, FR-016).
- **New:** a class that would close a cycle is shown disabled with its reason instead of being hidden, so that the
  game master learns why; the text "Crearía un ciclo: «…» ya es especialización de «…»" (FR-017).
- **New:** in the "Relaciones" dialog, "es especialización de" is offered in either direction between two classes,
  like "dentro de" between two locations (FR-018).
- **New:** the class deletion summary counts its specialization links and its information items; deleting a concept
  or a class keeps the information items about it (FR-014, FR-020).
- **New:** format version 2 starts with this spec; specs 015-017 extend version 2 without a new number while M1a is
  not released, and spec 017 closes it. `format/v1/` stays as it is, for packages already exported (FR-021).
- **New:** a specialization is written only in the specialization's file, under `especializacion_de`, like other
  links in the source's header (FR-023); the cycle error names the classes in order (FR-024).
- **New:** the cycle-check performance figure (NFR-004).

## 9. Open questions

- [x] None left. The owner reviewed the DM walkthrough (`decisions.md`) and confirmed the **New** assumptions of §8
  as written (2026-12-10).

## 10. Changelog

- 2026-12-10 — created (draft) from US-035, US-037, doc 49 (§3.1, §3.3, §5.1, §6, §9), doc 51 (Q6-Q8) and ADR-0017
- 2026-12-10 — approved by the owner, with the DM walkthrough and the **New** assumptions of §8 as written
- 2026-12-11 — owner's manual test (NFR-008): passes; improvements noted for the end-of-M1a review
- 2026-12-11 — review (approved): FR-017 states that the relation dialog does not offer the category for a cycle-closing pair (owner, finding 1); the scenario "Crear un oficio desde Es especialización de" renamed "Crear un oficio desde Especializaciones", as its steps do (finding 4)
