---
id: "009"
slug: free-relations
status: implemented      # draft | approved | in-progress | implemented | superseded
stories: [US-018]
adrs: [ADR-0002, ADR-0007, ADR-0009, ADR-0010, ADR-0015]
branch: spec/009-free-relations
owner_session: m1a
approved_by: owner (2026-12-07) # human approval is required before status: approved
---

# Spec 009 — Free relations: a global "Relaciones" section with labels, categories and validity

## 1. Problem

Typed links cover "frecuenta" or "miembro de", but not "hermana de", "debe dinero a" or "rival de" (US-018). The
game master needs to relate any two entities with a label, enrich the relation only when it is worth it, and look at
the relations of the campaign together. Relating is a different task from filling in a sheet: it is done while
looking at the relations that already exist. So relations are created and edited in one global section, and the
sheets show them read-only (US-020, spec 010). These relations are the base of the later graph and connection
tools (`roadmap.md`, "Visión de las relaciones").

Decisions taken by the owner for this spec (2026-12-07):

- doc 34, first round:
  - Q02-C: relations are created and edited only in a global section;
  - Q03-A: the description is rich text without `@`;
  - Q04-B: suggestions do not prefill the inverse label;
  - Q01, Q05-Q10 belong to `contextual-navigation` (spec 010);
- doc 37:
  - N1-A with the validity "futura" added;
  - N2-A with "enemistad" and "rivalidad" as two categories;
  - N3-A;
  - N4: a relation is highlighted from the global section;
  - N5-A: `relations-navigation` is split into specs 009 and 010;
  - conflicts 1, 2 and 4 resolved as recommended; for conflict 3, validity "futura" is kept;
- doc 34, second round: M01-M08 as recommended (M02: the section; M03-A: one highlight per relation; M04-A:
  suggestions with the inverse shown as a hint); assumptions 1-13 accepted.

## 2. Scope

- **Free relation** (`FREE_RELATION`, ADR-0009 §2) between two different entities of any type of M1a. A free
  relation has:
  - required: its two ends and a label;
  - optional: an inverse label, categories, validity (vigente, pasada, futura or sin indicar), a draft mark, a
    description and a highlight.
- **Global section "Relaciones"** in the campaign navigation:
  - list every free relation, filtered by entity (one, or a pair), category and validity, with the filter in the URL;
  - create, edit, invert, highlight and delete relations.
- **Suggestions** of labels, inverse labels and categories already used, without prefilling anything.
- **Typed-relation hint:** when a label names an existing typed link between suitable types, the dialog offers the
  typed link.
- **Search:** an entity is found by the labels of its free relations.
- **Deletion:** deleting an entity deletes its free relations; the impact summary counts them.
- **Architecture:**
  - `core/entity-graph` gains `LinkKind.FREE_RELATION` (any type to any type); this spec may change it;
  - `features/links` owns free relations;
  - schema changes go in migration 7.
- **Docs:** US-018 goes to `done` when implemented; glossary and `modules.md` already describe the terms
  (commit e9a8984).

### Principles check (introduction.md, Niveles de valor)

| Question | Answer |
|----------|--------|
| Does it force classifying anything during the session? | no — only the two ends and a label are required; categories and validity are optional |
| Does it pass knowledge on through group membership or a relation? | no — a free relation has no visibility and gives no PC any knowledge (ADR-0015); a PC who learns it gets an information item (US-030, M1b) |
| Does it rewrite anything already communicated to a character? | no |
| Does it need AI to be useful? | no |
| Does it expose the game master's current sheets to a player? | no — only the game master uses the app in M1 |
| Does it make anyone write the same thing twice? | no — one relation is read from both ends; the typed-relation hint avoids a free relation that repeats a typed one |

### API shape

Paths follow ADR-0009 §7. Payload details are fixed in the plan and the generated OpenAPI.

| Method and path (under `/api/campaigns/{campaignId}`) | Purpose | FR |
|-------------------------------------------------------|---------|----|
| `GET /relations?entityId=&otherEntityId=&category=&validity=` | List free relations with their ends' names and types | FR-007-FR-010 |
| `POST /relations` | Create | FR-001-FR-005 |
| `GET`/`PATCH`/`DELETE …/relations/{relationId}` | Read, edit (including invert and highlight), delete | FR-011-FR-014 |
| `GET /relation-labels` · `GET /relation-categories` | Suggestions | FR-015, FR-016 |
| `GET …/<resource>/{id}/deletion-impact` | Counts free relations | FR-019 |
| `GET /search?q=…` | Entities by the labels of their free relations | FR-018 |

## 3. Out of scope

- Showing free relations on the sheets, the PC's "Relaciones" tab, highlighted relations in the PC's "Destacadas",
  and every other part of contextual navigation (US-020: spec 010 `contextual-navigation`).
- Start and end of a relation by session or event, related events, and "Revelar esta relación" (M1b).
- Graphs, perspectives, paths, common neighbours, casting and consequences (`roadmap.md`, "Visión de las
  relaciones"); the section merges into the graph view when it exists.
- Planning connections ("puede revelar", "provoca"): they are not world relations (owner, doc 37 conflict 1).
- Categories with meaning or inferences (for instance genealogy), and managing categories (renaming or deleting a
  category across relations).
- Relations between more than two entities; who knows a relation (ADR-0015).
- Showing and managing typed links in the "Relaciones" section together with free relations, typed kinds as basic
  categories set apart in the interface, and a pair of entities joined by both kinds of relation. Both kinds stay
  separate in the backend: this is a change of the interface only. Product discussion before spec 010 (owner,
  manual test 2026-12-07).
- `@` mentions and search in the description (Q03-A).
- Export and import of free relations (`portability`).
- Free relations of images (spec `campaign-images` adds the type if it needs it).

## 4. Functional requirements

**Rules carried over from specs 004-008:**

- validation answers `400`, an unknown id `404`;
- campaign isolation;
- the rich editor of long texts (spec 006 FR-014), here without `@`;
- the entity selector with type badges (spec 007);
- deletion with an impact summary (spec 007 FR-011-FR-013).

**Text of a relation as read from an end** (used by FR-008; FR-018 uses only its label part):

- read from its source, a relation shows its label: "hermana de: Varo";
- read from its target, it shows the inverse label if there is one: "hermano de: Elira";
- read from its target without an inverse label, it shows the label with its direction: "Elira → hermana de".

### Relations (US-018-1, -2, -5, -6)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-001 | When the game master creates a free relation with a source, a target and a label, the system shall store it. Both ends are entities of the campaign of any type: PC, NPC, location, organization, information item, class or trade. | US-018-1, -6 |
| FR-002 | The system shall reject a relation whose source and target are the same entity, and one with the same ends, the same direction and the same label (ignoring case and accents) as an existing relation. Relations between the same pair with other labels or the opposite direction are independent. | US-018-6 (assumptions 1, 2) |
| FR-003 | A label and an inverse label shall be one line, trimmed, 1 to 80 characters; an empty inverse label means none. | (assumption 3) |
| FR-004 | A relation shall optionally hold: an inverse label; any number of categories (each one line, trimmed, 1 to 40 characters, without repeats ignoring case and accents); a validity, one of "Vigente", "Pasada", "Futura" or none ("Sin indicar", the default); a draft mark (off by default); a description in rich text without `@`; and a highlight (off by default). | US-018-5 (N1-A, Q03-A) |
| FR-005 | When a relation is created or edited, the system shall store the time of the change. | (needed for FR-010) |

### The "Relaciones" section (US-018-7, -8; doc 34 M02-A)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-006 | The campaign navigation shall have a section "Relaciones", after "Información", with a button "Nueva relación". | M02-A |
| FR-007 | The section shall list every free relation of the campaign. Each row has a collapsible header and body. The header shows: the star, the relation as "Elira — hermana de → Varo" with each end as a link to its sheet and its type badge, the category chips, and the marks "Pasada", "Futura" or "Borrador" when they apply. The body shows the inverse label as "Desde Varo: hermano de" (when there is one), the description, "Editar" and "×". | US-018-1, -2, -5 |
| FR-008 | The section shall have filters: entity (any type), an optional second entity, category and validity. With one entity, only its relations are listed, and each row reads from that entity (see "Text of a relation as read from an end"). With two entities, only the relations between them are listed. The filters go in the URL, so going back keeps them and other pages can link to the section already filtered. | US-018-7 (M02-A, assumption 12) |
| FR-009 | When the entity filter is set, "Nueva relación" shall start with that entity as the source. | M02-A |
| FR-010 | The list shall be ordered: highlighted first; then "Vigente" and "Sin indicar", then "Futura", then "Pasada"; within each, the most recent change first. With no relation, the section says "Aún no hay relaciones libres"; with filters and no match, "Ninguna relación cumple el filtro". | US-018-8 (assumption 11) |

### Create, edit and delete (US-018-1 to -3, -5; doc 37 N4)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-011 | "Nueva relación" shall open a dialog with "Desde" (entity), "Etiqueta" and "Hacia" (entity), and a folded part "Enriquecer" with the inverse label, the categories, the validity, the draft mark and the description. Saving needs only the two ends and the label. | US-018-1, -5 |
| FR-012 | "Editar" shall open the same dialog with the relation's values. The ends cannot be changed. When the relation has an inverse label, the dialog has "Leer desde el otro extremo", which swaps source and target and also swaps the label and the inverse label, so the relation means the same and only its main reading changes ("Elira — hermana de → Varo" becomes "Varo — hermano de → Elira", with the inverse "hermana de"). Without an inverse label the action is not offered. The duplicate rule of FR-002 applies to the result. A relation created the wrong way round is deleted and created again. The folded part opens by itself when the relation has an optional value. | US-018-3 (assumption 4; owner, manual test 2026-12-07) |
| FR-013 | The star in a row's header shall highlight the relation or remove its highlight, at once. | US-018-8 (N4, M03-A) |
| FR-014 | "×" shall ask for confirmation in a small dialog that shows the relation as in its header, and then delete it. | US-018-3 |

### Suggestions and the typed-relation hint (US-018-4, -9)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-015 | While the game master types in "Etiqueta" or in the inverse label, the system shall suggest the labels and inverse labels used in the campaign that contain the typed text (ignoring case and accents), most used first. Each suggestion shows the inverse it was used with as a hint ("hermana de ↔ hermano de"). Choosing a suggestion fills only that field. | US-018-4 (Q04-B, M04-A) |
| FR-016 | The categories field shall suggest the twelve categories "parentesco", "amistad", "íntima", "profesional", "comercial", "política", "militar", "jerárquica", "ideológica o religiosa", "deuda u obligación", "enemistad" and "rivalidad", then those the campaign uses that are not among them, alphabetically, and accept any typed text. A typed category that equals an existing one, ignoring case and accents, uses the existing one. | US-018-4 (N2-A) |
| FR-017 | When the label equals, ignoring case and accents, the name of a typed link that the two ends admit ("miembro de": NPC or PC to organization; "frecuenta": NPC to location; "conoce": PC to location; "opera en": organization to location), the dialog shall show a hint: "Ya existe esta relación en las fichas: ¿añadir a Elira como miembro de Gremio?" with a button that creates the typed link instead and closes the dialog. The game master can ignore the hint and save the free relation. | US-018-9 (N3-A, assumption **New**) |
| FR-020 | While the dialog has both ends and a label, when a relation between the same two entities, as read from "Desde", has a text that contains the label or is contained in it, ignoring case and accents, and is not equal to it, the dialog shall show a warning that does not prevent saving: "Ya existe «hermana de» entre Elira y Varo". The relation being edited is not compared with itself. | (owner, manual test 2026-12-07) |

### Search (doc 34 assumption 7)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-018 | General search shall find an entity by the labels of its free relations as read from that entity: its source by the label; its target by the inverse label, or by the label when there is none. The other end's name is not indexed with them. A search result shows the matching labels separated by " \| " ("rival de \| hermana de"). Creating, editing, inverting or deleting a relation updates the search documents of both ends in the same transaction. A free relation is not a search result by itself. | (assumption 7) |

### Deletion (spec 007; doc 34 assumption 5)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-019 | The impact summary of deleting any entity shall add "N relaciones libres" when it has free relations. On confirming, they are deleted with the entity in the same transaction, and the other ends' search documents are updated. | US-018-3 (assumption 5) |

## 5. Non-functional requirements

| ID | Requirement (measurable) |
|----|--------------------------|
| NFR-001 | Module layout of ADR-0002/0009/0010/0015 and `modules.md` §5: no feature imports another; `features/links` owns free relations and reaches names and search through ports it declares, wired in `apps/api`; only `adapters/persistence-sqlite` knows SQL. Architecture tests keep passing. |
| NFR-002 | `core/entity-graph` gains `LinkKind.FREE_RELATION`, admitting every `EntityType`, and keeps only types and ports. |
| NFR-003 | Schema changes are a new migration `7.sqm`; `1.sqm`-`6.sqm` are unchanged. A test opens a version-6 database holding every entity type and link kind and checks that they are all still there after migrating. |
| NFR-004 | The performance test of spec 008 NFR-004 adds free relations. The limits below apply locally; on CI the test allows 3×. Every search query stays under 300 ms. Listing 1,000 free relations, unfiltered and filtered by one entity, answers in under 300 ms; reading the suggestions with 300 distinct labels answers in under 100 ms. **Amended (owner, 2026-12-11, process audit P9): every 300 ms limit of this row is 500 ms; the other limits and the 3× rule on CI do not change.** |
| NFR-005 | Ids are UUIDv7 generated in the domain. Errors are Problem Details (RFC 9457) with the problem types of spec 004. OpenAPI is regenerated from code, the web client is generated from it, and the drift checks pass. |
| NFR-006 | Everything is usable with the keyboard only: the filters, the rows (fold, star, links, "Editar", "×"), the dialog with its folded part and suggestions, and the typed-relation hint. |
| NFR-007 | Works offline (ADR-0004). Every new dependency, its licence and whether it ships with the app are named in the plan and the task reports, and pass the licence check (ADR-0008). |
| NFR-008 | `scripts/test.sh all` and `scripts/test.sh e2e` pass locally and in CI. |
| NFR-009 | Before the review, the owner runs a manual test that covers every FR of this spec in the web app, from a script of steps per FR written by the orchestrator; its result is recorded in this spec. **Result (owner, 2026-12-07): passed**, after the changes of T05 (FR-012, FR-018, FR-020). Proposed for the product discussion before spec 010: a search like "hermano de Elira" should keep finding Varo, which needs the other end's name in the index (FR-018 indexes labels only). |

## 6. Acceptance

Executable scenarios (source of truth for "done"), Spanish Gherkin, tag `@spec-009`. `@api` scenarios run
in Cucumber-JVM and `@ui` scenarios in Playwright, with the rule of spec 004: every criterion as `@api`;
`@ui` only for what exists only in the interface, plus one short journey.

- `tests/acceptance/features/relations/free-relations.feature`
- `tests/acceptance/features/deletion/deletion.feature` (new scenarios)
- `tests/acceptance/features/search/search.feature` (new scenarios)
- `tests/acceptance/features/journeys/` (`@ui`, a short journey)

| Requirement | Scenario(s) (titles may be refined when the `.feature` files are written) |
|-------------|------------------------------------------------------------------------------|
| FR-001 | "Crear una relación libre con solo la etiqueta"; "Relacionar dos informaciones"; "Relacionar un PJ con una clase u oficio" |
| FR-002 | "Una entidad no se relaciona consigo misma"; "No se repite la misma relación"; "Dos relaciones distintas entre el mismo par" |
| FR-003, FR-004 | "Enriquecer una relación con categorías, vigencia, borrador y descripción"; "Una etiqueta demasiado larga se rechaza" |
| FR-005, FR-010 | "Las destacadas van primero y las pasadas al final" |
| FR-006, FR-007 | `@ui` "La sección Relaciones muestra cada relación con sus marcas" |
| FR-008, FR-009 | "Filtrar por una entidad lee las relaciones desde ella"; "Filtrar por dos entidades"; "Filtrar por categoría y por vigencia"; `@ui` "El filtro se conserva al volver atrás"; `@ui` "Nueva relación empieza en la entidad filtrada" |
| FR-011, FR-012 | "Editar una relación"; "Leer una relación desde el otro extremo"; "Sin etiqueta inversa no se cambia la lectura"; `@ui` "El diálogo pide solo los extremos y la etiqueta" |
| FR-020 | `@ui` "Una etiqueta parecida a otra entre los mismos avisa sin impedir guardar" |
| FR-013 | "Destacar una relación"; "Quitar el destacado" |
| FR-014 | "Eliminar una relación libre" |
| FR-015 | "Se sugieren las etiquetas ya usadas sin rellenar la inversa" |
| FR-016 | "Se sugieren las categorías"; "Una categoría escrita igual que otra usa la existente" |
| FR-017 | `@ui` "Escribir miembro de entre un PNJ y una organización ofrece la relación de la ficha"; "Ignorar la sugerencia guarda la relación libre" |
| FR-018 | "Buscar una entidad por la etiqueta de su relación"; "Leer una relación desde el otro extremo no cambia la búsqueda"; `@ui` "El resultado separa las etiquetas" |
| FR-019 | "Eliminar una entidad elimina sus relaciones libres"; "El resumen cuenta las relaciones libres" |
| Journey | `@ui` "Crear la relación entre Elira y Varo con su inversa, filtrar por Varo y leerla desde él" |
| NFR-001-NFR-003, NFR-005 | Architecture tests, unit tests, migration test, OpenAPI drift check |
| NFR-004 | Automated performance test |
| NFR-006 | `@ui` scenarios driven by keyboard where they apply + review checklist |
| NFR-007, NFR-008 | Licence check, plan and task reports, CI run of the branch |
| NFR-009 | The owner's manual test, recorded before `review-passed` |

## 7. Domain terms

- Already in the glossary (commit e9a8984): Relación libre (`FreeRelation`), Categoría de relación
  (`RelationCategory`), Vigencia (`RelationValidity`), Relación destacada (`FreeRelation.highlighted`).
- Added to the glossary on approval: "Sección Relaciones" (`RelationsSection`), the global list where free relations
  are created and edited.

## 8. Agent-introduced assumptions

> The owner accepted the assumptions of docs 34 and 37 (1-13) on 2026-12-07; those that apply are repeated here.
> Items marked **New** were introduced while writing this spec and need the owner's confirmation.

From docs 34 and 37 (accepted):

- An entity cannot be related to itself (1).
- Several free relations may join the same pair; one with the same ends, direction and label is a duplicate (2).
- A label is one line of at most 80 characters (3).
- Editing changes the label, the inverse, the description and the enrichment, and can invert the direction;
  changing an end is deleting and creating another (4).
- Deleting either end deletes its free relations, counted in the impact summary (5).
- Both ends may be PCs, NPCs, locations, organizations, information items or classes or trades (6).
- Search finds an entity by the labels of its free relations, not by their descriptions (7).
- Export goes with `portability` (8).
- The section's order and its filter in the URL (11, 12); "Gestionar en Relaciones" and "Ver relaciones (3)" are
  texts of spec 010 (10); a highlight belongs to the relation (13).

**New** (while writing this spec):

- The duplicate check ignores case and accents, as names do (FR-002).
- A category is at most 40 characters; categories have no management screen: one that no relation uses disappears
  from the suggestions (FR-004, FR-016). *Confirmed by the owner, 2026-12-07.*
- "Sin indicar" is ordered with "Vigente" (FR-010).
- The section goes after "Información" in the navigation (FR-006).
- With two entity filters the order of the two does not matter (FR-008).
- The typed-relation hint knows four names: "miembro de", "frecuenta", "conoce" (a PC's known location) and "opera
  en", only in the direction the typed link has. "Dentro de" between locations is left out because a location has
  one parent and the hint would replace it (FR-017). *Confirmed by the owner, 2026-12-07.*
- The text of the hint and the empty-state texts are the agent's (FR-010, FR-017).
- **New:** the action is called "Leer desde el otro extremo"; the warning text of FR-020 is the agent's; FR-020
  compares with the texts as read from "Desde" (FR-012, FR-020).
- Performance targets: 300 ms for listing 1,000 relations, 100 ms for suggestions with 300 labels (NFR-004).
  *Confirmed by the owner, 2026-12-07.*
- Free relations do not count in the campaign contents of the campaign list. *Confirmed by the owner, 2026-12-07.*

## 9. Open questions

- [ ] None from the agent; the owner confirms or strikes the **New** assumptions before approving.

## 10. Changelog

- 2026-12-07 — created (draft) from the owner's answers to docs 34 (both rounds) and 37
- 2026-12-07 — the owner confirms four **New** assumptions of §8 (typed-relation hint names, categories, performance
  limits, campaign contents)
- 2026-12-07 — approved by the owner, with the other **New** assumptions of §8 as written
- 2026-12-07 — FR-018 clarified while planning (owner): only the label as read from each end is indexed, not the
  other end's name, as accepted assumption 7 says
- 2026-12-07 — manual test passed (NFR-009), recorded by the orchestrator from the owner's answer
- 2026-12-07 — after the owner's manual test: FR-012 "Leer desde el otro extremo" swaps the labels too (meaning
  kept); new FR-020 (warning for a similar label between the same two entities); FR-018 separator " | "; showing
  typed links in the section (interface only; both kinds stay separate) goes to a product discussion before spec 010
- 2026-12-07 — review approved with four minor findings, all fixed (F1-F4); status `implemented`
