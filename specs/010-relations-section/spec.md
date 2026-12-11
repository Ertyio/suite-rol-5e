---
id: "010"
slug: relations-section
status: implemented      # draft | approved | in-progress | implemented | superseded
stories: [US-034]
adrs: [ADR-0002, ADR-0007, ADR-0009, ADR-0010, ADR-0015]
branch: spec/010-relations-section
owner_session: m1a
approved_by: owner (2026-12-07) # human approval is required before status: approved
---

# Spec 010 — Relations section: typed links next to free relations, and relations in search

## 1. Problem

After spec 009, the "Relaciones" section lists only free relations; "miembro de" or "frecuenta" live only on the
sheets. The game master wants everything that joins two entities in one place, and to enrich a typed link with what
is particular to it: Elira is a member of the Gremio (typed) and its "maestra" (free) (US-034). Search finds Varo by
"hermano de" but not by "hermano de Elira", because the other end's name is not indexed (spec 009 NFR-009).

Decisions taken by the owner (doc 39 and its follow-up in the chat, 2026-12-07):

- both kinds stay **separate in the backend**, a pair can have both, and the unification is **of the interface
  only** (doc 38, block 8);
- R01-A: the section shows the world relations of the glossary plus roles; references (mentions, "Sobre") do not;
- R02-A: each typed kind is a **basic category**, a chip set apart, with its own group in the category filter and a
  filter "all · free · typed";
- R03-C: typed links are created and deleted in the section, and an attitude's value and note are edited there too;
- R04-A: one row per pair and direction; a typed link shows as a chip on the free relations of that pair and
  direction, and has its own row only when there is none;
- R05-A, without an example: the dialog says when the chosen ends already have a typed link;
- R06-A: no typed-relation hint when editing;
- R07-B, R08-A, S1-A: a relation (free or typed) is a **search result of its own**, which opens the section filtered
  by its pair; entities stop being found by their relations' labels;
- S2-A: the agent proposes how each typed kind reads from its other end (§8);
- R09-A: the sheets' read-only "Relaciones" group (spec 011) shows free relations only.

## 2. Scope

- **Typed links in the "Relaciones" section**: "miembro de", "frecuenta", "conoce", "opera en", "dentro de",
  "actitud hacia" and "rol"; listed, filtered, created and deleted there, and attitudes edited, with the same rules
  and effects as on the sheets.
- **One row per pair and direction**, with the typed kinds as chips on the free relations.
- **Relations in search**: free and typed relations as search results, found by their texts and their ends' names;
  the result opens the section filtered by the pair.
- **Architecture:** no change of the link model and no new link kind; typed links are created, changed and deleted
  through the existing endpoints of their features; the section reads them through a port wired in `apps/api`.
- **Docs:** US-034 goes to `done` when implemented; the glossary gains "Relación de ficha" (§7).

### Principles check (introduction.md, Niveles de valor)

| Question | Answer |
|----------|--------|
| Does it force classifying anything during the session? | no — nothing new is required; the typed kinds are offered, not asked for |
| Does it pass knowledge on through group membership or a relation? | no — showing a link in another place gives no PC any knowledge; adding a membership in the section has the effects it has on the sheet (common knowledge, spec 008), no others |
| Does it rewrite anything already communicated to a character? | no |
| Does it need AI to be useful? | no |
| Does it expose the game master's current sheets to a player? | no — only the game master uses the app in M1 |
| Does it make anyone write the same thing twice? | no — a typed link is stored once and shown on its sheets and in the section; the hint of FR-009 avoids repeating it as a free relation |

### API shape

Paths follow ADR-0009 §7. Payload details are fixed in the plan and the generated OpenAPI.

| Method and path (under `/api/campaigns/{campaignId}`) | Purpose | FR |
|-------------------------------------------------------|---------|----|
| `GET /relations?entityId=&otherEntityId=&category=&typedKind=&validity=&kind=` | Rows of the section: free relations and typed links, grouped by pair and direction (FR-003) | FR-001-FR-006 |
| Existing endpoints of members, frequented and known locations, operating locations, location parent, attitudes and roles | Create, change and delete typed links from the section | FR-007-FR-008 |
| `GET /search?q=…&type=RELATION` | Relations as results; entities no longer by relation labels | FR-010-FR-012 |

## 3. Out of scope

- Any change of the link model: free relations and typed links stay separate; no typed kind becomes a free relation
  or the other way round (owner).
- The typed-relation hint of spec 009 FR-017 when editing a free relation (R06-A).
- Typed links in the sheets' "Relaciones" group, and every other part of contextual navigation (US-020: spec 011
  `contextual-navigation`).
- References in the section: mentions and the information's "Sobre" (R01-A).
- Highlighting typed links from the section: the highlight of an attitude stays per PC, on the PC's sheet (spec 008).
- Several notes in an attitude (US-033, spec 12 of M1a).
- Validity, draft mark, categories, labels or descriptions on typed links.
- Approximate (typo-tolerant) search over relations; search in relation descriptions.
- Relations in the entity selector (it searches names only).
- Export and import (`portability`); graphs and the world explorer (M1d).

## 4. Functional requirements

**Rules carried over from specs 004-009:**

- validation answers `400`, an unknown id `404`; campaign isolation;
- the entity selector with type badges (spec 007);
- the section, its filters in the URL, its dialog and its row layout (spec 009 FR-006-FR-016, FR-020);
- the typed-relation hint when creating (spec 009 FR-017);
- each typed link keeps the rules of its sheet: one "frecuenta" or "conoce" per pair, one attitude per NPC and PC,
  one parent per location and no cycle in the location hierarchy, and the effects of adding or removing it (for
  instance common knowledge of a PC's organization, spec 008).

**Typed kinds and their readings** (S2-A; texts as read from the source, then from the target):

| Kind (chip) | From → to | Read from the source | Read from the target |
|-------------|-----------|----------------------|----------------------|
| miembro de | NPC or PC → organization | miembro de | tiene como miembro |
| frecuenta | NPC → location | frecuenta | es frecuentada por |
| conoce | PC → location | conoce | es conocida por |
| opera en | organization → location | opera en | tiene operando a |
| dentro de | location → location | dentro de | contiene |
| actitud hacia | NPC → PC | actitud hacia | actitud de |
| rol | NPC or PC → class or trade | tiene el rol | es rol de |

**Line of a row** (changed after the manual test, 2026-12-08; it replaces, in the section, the forms of spec 009
"Text of a relation as read from an end"): a row always shows the whole line, both ends as links. Without an entity
filter it reads in the stored direction: "Elira — hermana de → Varo". With an entity filter it starts with that entity
and uses its reading: "Varo — hermano de → Elira" from Varo, "Gremio — tiene como miembro → Elira" from Gremio. A free
relation without an inverse label, filtered by its target, keeps its stored direction: "Elira — hermana de → Varo".
Typed chips read the same way as their line.

### The section with typed links (US-034-1, -2, -5)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-001 | The section shall list, besides free relations, every typed link of the seven kinds above. Mentions and "Sobre" links are not listed. | US-034-1 (R01-A) |
| FR-002 | A typed kind shall show as a **typed chip**: filled, with its kind's icon, set apart from and before the free categories. An attitude's chip adds its value ("actitud hacia · Confía"). A row whose only content is typed links shows no star, no validity and no draft mark; its body shows the attitude's note, when there is one. | US-034-1 (R02-A) |
| FR-003 | Each free relation shall be a row. A typed link belongs to its pair, not to a direction (a pair admits at most one typed link): when the pair has free relations, in either stored direction, the typed link shows as a typed chip on each of those rows, read from the row's first entity ("Gremio — tiene como maestra → Elira" carries "tiene como miembro"), and has no row of its own. When it has none, the typed link has its own row: "Elira — miembro de → Gremio", with its typed chip. With an entity filter, each row reads from that entity as "Line of a row" says, typed chips included. | US-034-5 (R04-A; owner, manual test 2026-12-08) |
| FR-004 | The category filter shall offer the seven typed kinds first, with their icon and without a group heading, and then the free categories (the heading "De ficha" was removed after the manual test: both groups or none, owner 2026-12-08). A new filter "Clase" offers "Todas" (default), "Libres" and "De ficha", and goes in the URL with the others. With "De ficha" the category filter offers only the typed kinds; with "Libres", only the free categories (owner, manual test 2026-12-08). "Libres" lists only free relations, without typed chips; "De ficha" lists only typed links, each in its own row. | US-034-2 (R02-A) |
| FR-005 | A row with only typed links shall count as "Sin indicar" for the validity filter and the order (spec 009 FR-010); its time of change is the creation time of its newest typed link. | (assumption **New**) |
| FR-006 | With no relation at all, the section shall say "Aún no hay relaciones". | (assumption **New**) |

### Create, edit and delete typed links (US-034-3, -4, -5, -6)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-007 | When "Desde" and "Hacia" are both chosen, the "Categorías" field of the relation dialog (create and edit) shall offer first, as **basic categories** with the typed chip style, the typed kind that the two ends admit (in either direction), named with its reading from "Desde" ("miembro de" from Elira, "tiene como miembro" from Gremio), then the free categories. "Dentro de" ("contiene") is offered only when the location that would be inside has no parent other than the other end, and the other end is not inside it. A typed link that already exists between the ends shows as a marked basic category. Saving creates the free relation (when it has a label) and every newly marked typed link; unmarking an existing one deletes that typed link on saving, after a confirmation that names it. With a basic category marked, the label is optional: without a label, only the typed links are saved. Without one, the label stays required. Marking "actitud hacia" shows in the dialog the fields "Valor" (required) and "Nota" (optional), filled with the attitude's values when it exists. | US-034-3, -4 (R02-A, R03-C; owner, manual test 2026-12-08) |
| FR-008 | Every row's body shall offer "Editar", which opens the dialog of FR-007 with the row's values: a typed-only row opens it with an empty label, and giving it a label creates a free relation. "×" on a free row deletes the free relation, as in spec 009; its typed links stay, in a row of their own when no other free relation of that pair and direction remains. "×" on a typed-only row asks for confirmation in a small dialog that shows the row's line ("Elira — miembro de → Gremio") and then deletes its typed links. | US-034-3, -4, -5 (R03-C, R04-A; owner, manual test 2026-12-08) |
| FR-009 | When the dialog of "Nueva relación" has both ends and they already have a typed link, it shall say so, read from "Desde", without preventing anything: "Elira ya es miembro de Gremio. Añade lo que esta relación tiene de propio." With several typed links, it names them all. The typed links it names show as marked basic categories (FR-007). | US-034-6 (R05-A) |

### Search (US-034-7, -8)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-010 | General search shall find a free relation by its label and its inverse label, and a typed link by its two readings, together with the names of its two ends. A relation is a result only when at least one searched word matches its label, inverse label or reading; the other words may match either end's name. So "hermano de Elira" and "hermano de" find "Varo — hermano de → Elira", and "Elira" alone finds no relation. | US-034-7 (R07-B, R08-A) |
| FR-011 | A relation result shall show the relation as read from the end whose text matched (the main reading when both match), with a "Relación" badge, its typed chips and the "Borrador" mark when a free relation has it. Opening it shows the section filtered by its two ends. The type filter of search gains "Relaciones". Entities are no longer found by the labels of their free relations: the "relaciones" field of spec 009 FR-018 disappears. | US-034-7 (S1-A) |
| FR-012 | Creating, editing, inverting or deleting a relation or a typed link, and renaming an entity or changing its disambiguator, shall update the search documents of the affected relations in the same transaction. Deleting an entity removes the documents of its relations. | US-034-8 |

## 5. Non-functional requirements

| ID | Requirement (measurable) |
|----|--------------------------|
| NFR-001 | Module layout of ADR-0002/0009/0010/0015 and `modules.md` §5: no feature imports another; the section reads typed links (including the location hierarchy of `locations`) through ports it declares, wired in `apps/api`; only `adapters/persistence-sqlite` knows SQL. Architecture tests keep passing. `core/**` is not changed. |
| NFR-002 | No change of the link model. A schema change, if the search index needs one, is a new migration `8.sqm`; `1.sqm`-`7.sqm` are unchanged. A test opens a version-7 database with free relations and typed links and checks that search finds the relations after migrating. |
| NFR-003 | The performance test of spec 009 NFR-004 adds typed links and relation search. The limits apply locally; on CI the test allows 3×. Listing 1,000 free relations and 1,000 typed links, unfiltered and filtered by one entity, answers in under 300 ms; every search query stays under 300 ms; renaming an entity with 200 relations answers in under 300 ms. **Amended (owner, 2026-12-11, process audit P9): every 300 ms limit of this row is 500 ms; the other limits and the 3× rule on CI do not change.** |
| NFR-004 | Errors are Problem Details (RFC 9457) with the problem types of spec 004. OpenAPI is regenerated from code, the web client is generated from it, and the drift checks pass. |
| NFR-005 | Everything is usable with the keyboard only: the new filter, the typed chips and their actions, the "Relación de ficha" buttons, the attitude dialog and relation results in search. |
| NFR-006 | Works offline (ADR-0004). Every new dependency, its licence and whether it ships with the app are named in the plan and the task reports, and pass the licence check (ADR-0008). |
| NFR-007 | `scripts/test.sh all` and `scripts/test.sh e2e` pass locally and in CI. |
| NFR-008 | Before the review, the owner runs a manual test that covers every FR of this spec in the web app, from a script of steps per FR written by the orchestrator; its result is recorded in this spec. **Result (owner, 2026-12-08): passed** in a second round, after the changes of T05 (the whole line in every row, typed kinds as basic categories in the dialog, typed links by pair, the category filter following "Clase"). |

## 6. Acceptance

Executable scenarios (source of truth for "done"), Spanish Gherkin, tag `@spec-010`. `@api` scenarios run in
Cucumber-JVM and `@ui` scenarios in Playwright, with the rule of spec 004: every criterion as `@api`; `@ui` only for
what exists only in the interface, plus one short journey.

- `tests/acceptance/features/relations/relations-section.feature`
- `tests/acceptance/features/search/search.feature` (new scenarios; the scenarios of spec 009 FR-018 are changed by
  FR-011, which changes the spec 009 behaviour they test)
- `tests/acceptance/features/journeys/` (`@ui`, a short journey)

| Requirement | Scenario(s) (titles may be refined when the `.feature` files are written) |
|-------------|------------------------------------------------------------------------------|
| FR-001, FR-002 | "La sección muestra las relaciones de ficha"; "Las menciones no son relaciones"; `@ui` "La relación de ficha es un chip aparte" |
| FR-003 | "Una relación libre lleva el chip de la relación de ficha del mismo par"; "Sin relación libre, la de ficha tiene su fila"; "Filtrar por el otro extremo lee la relación de ficha desde él"; `@ui` "Con el filtro la línea completa empieza por la entidad filtrada" |
| FR-004 | "Filtrar por una relación de ficha"; "Filtrar solo libres o solo de ficha"; `@ui` "El filtro de clase se conserva al volver atrás" |
| FR-005, FR-006 | "Las relaciones de ficha cuentan como sin indicar"; `@ui` "La sección vacía" |
| FR-007 | `@ui` "Marcar una categoría básica crea la relación de ficha junto a la libre"; `@ui` "Una categoría básica sin etiqueta crea solo la relación de ficha"; `@ui` "Marcar actitud hacia pide su valor en el diálogo"; `@ui` "Desmarcar una categoría básica quita la relación de ficha"; "No se ofrece dentro de a una ubicación con padre" |
| FR-008 | "Editar una actitud desde la sección"; "Quitar una relación de ficha"; "Al borrar la libre queda la de ficha"; `@ui` "Editar una fila solo de ficha y darle etiqueta" |
| FR-009 | `@ui` "Dos extremos con relación de ficha lo avisan" |
| FR-010 | "Buscar una relación por su etiqueta y un extremo"; "Buscar una relación de ficha"; "El nombre solo no encuentra relaciones" |
| FR-011 | "La entidad ya no se encuentra por la etiqueta"; `@ui` "Abrir una relación desde la búsqueda filtra la sección" |
| FR-012 | "Renombrar un extremo actualiza la búsqueda de sus relaciones"; "Eliminar una entidad quita sus relaciones de la búsqueda" |
| NFR-001, NFR-002, NFR-004 | Architecture tests, unit tests, migration test (if any), OpenAPI drift check |
| NFR-003 | Automated performance test |
| NFR-005 | `@ui` scenarios driven by keyboard where they apply + review checklist |
| NFR-006, NFR-007 | Licence check, plan and task reports, CI run of the branch |
| NFR-008 | The owner's manual test, recorded before `review-passed` |

## 7. Domain terms

- Added to the glossary on approval: **Relación de ficha** — the interface name of a world relation in the section
  and in search; the section shows the five world relations of the glossary plus "conoce" (a PC's known location)
  and "rol" (`HAS_CLASS`).
- "Sección Relaciones" now lists both kinds; its glossary entry says so on approval.

## 8. Agent-introduced assumptions

> Items marked **New** were introduced while writing this spec and need the owner's confirmation.

- **New:** the readings from the other end of the table in §4 (S2-A). "es rol de" replaces "la tienen", proposed in
  the chat, because it reads better in a row ("Herrero — es rol de → Elira"); "tiene el rol" is the reading from the
  source.
- ~~**New:** "same direction" in FR-003 is the stored direction of the free relation.~~ Replaced after the manual test
  (owner, 2026-12-08): a typed link belongs to its pair and shows on the free rows of either direction (FR-003).
- **New:** typed-only rows count as "Sin indicar" and are dated by their newest typed link (FR-005); a typed link of
  `dentro de` is dated by the location's last change, as the hierarchy has no link of its own.
- **New:** "De ficha" lists every typed link in its own row, without merging (FR-004).
- **New:** "Dentro de" is offered only when the source has no parent: changing a parent stays on the location's sheet
  (FR-007).
- **New:** a relation result needs one word in its texts; names alone do not find relations, so that searching an
  entity's name is not flooded with its relations (FR-010).
- **New:** the result reads from the matched end; the type filter gains "Relaciones" (FR-011).
- **New:** texts: "De ficha", "Clase", "Todas", "Libres", the sentence of FR-009, "Aún no hay relaciones", the
  "Relación" badge. ("Relación de ficha:", "Editar actitud" and "Quitar" were dropped after the manual test.)
- After the manual test (owner, 2026-12-08): the whole line in every row (L-A), basic categories in "Categorías"
  instead of the buttons "Relación de ficha:" (C-A), the label optional with a basic category (E-A), the attitude's
  value and note in the same dialog (A-A).
- With a typed-only row's "Editar", the ends stay fixed, as in spec 009 FR-012. A free relation's label stays
  required when editing it; to keep only the typed link, the free relation is deleted with "×".
- The spec 009 FR-017 hint (typing a typed kind's name as the label) now marks that basic category in
  "Categorías" instead of creating the typed link at once; the label can then be cleared or kept.
- "Leer desde el otro extremo" (spec 009 FR-012) swaps the ends and the labels; the typed link stays a chip of that
  row, now read from the new first entity ("tiene como miembro"), since basic categories have both readings predefined
  (owner, 2026-12-08).
- The free relation and the corresponding typed link, if any, of one save are separate requests, as with the spec 009
  hint; if one fails, the dialog shows the error and keeps what was not saved (owner, 2026-12-08).
- "Dentro de" is also offered as a marked basic category when the source's parent is the target (FR-007,
  "other than the target").
- **New:** performance: 2,000 rows in the section and a rename with 200 relations under 300 ms (NFR-003).

## 9. Open questions

- [x] None. The owner accepted the **New** assumptions of §8 as written (2026-12-07).
- [x] The assumptions of §8 added after the manual test were confirmed or corrected by the owner (2026-12-08).

## 10. Changelog

- 2026-12-07 — created (draft) from the owner's answers to doc 39 and its follow-up in the chat (S1-A, S2-A, two
  specs)
- 2026-12-07 — approved by the owner, with the **New** assumptions of §8 as written
- 2026-12-08 — changed after the owner's manual test (doc 40): the whole line in every row ("Line of a row", FR-003),
  typed kinds as basic categories in the dialog with an optional label (FR-007, FR-009), "Editar" and "×" on every
  row instead of "Editar actitud" and "Quitar" (FR-008), a typed link shown on the free rows of its pair in either
  direction (FR-003), the category filter following "Clase" and without the heading "De ficha" (FR-004); task T05
- 2026-12-08 — manual test passed (NFR-008) in a second round, recorded by the orchestrator from the owner's answer
