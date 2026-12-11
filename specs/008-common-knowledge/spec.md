---
id: "008"
slug: common-knowledge
status: implemented      # draft | approved | in-progress | implemented | superseded
stories: [US-027]
adrs: [ADR-0002, ADR-0007, ADR-0009, ADR-0010, ADR-0015, ADR-0016]
branch: spec/008-common-knowledge
owner_session: m1a
approved_by: owner (2026-12-06) # human approval is required before status: approved
---

# Spec 008 — Common knowledge: blocks of organizations, locations and classes or trades, copied to PCs by hand

## 1. Problem

Before play, the game master needs to know what background each PC knows: Kael knows the customs of the guild he
belongs to, Mira what everybody in Puerto Gris knows, Borin the marks of thieves because he is a rogue (US-027).
Today nothing records it, and a group or a relation must never pass knowledge on by itself (ADR-0015). The game
master writes the background once, in **blocks**, and gives each PC **a copy** that changes only when the game
master updates it by hand (ADR-0016).

Decisions taken by the owner for this spec:

- doc 31, first round (2026-12-06): Q01-Q03 as recommended (Q02 with search ordering like information
  items); Q04-Q09 replaced by the model of ADR-0016; assumptions 1-10 accepted;
- doc 31, second round (2026-12-06): R01-R04 as recommended (R02 named "Ubicaciones conocidas"), R05-B (one
  inner tab per source); the agent's reading of the first round and assumptions 11-13 accepted;
- classes and trades belong to PCs and NPCs alike; common knowledge applies only to PCs (owner, 2026-12-06).

## 2. Scope

- **Classes or trades** (`CharacterClass`): a new lightweight entity with a name and a block. It has its own
  section in the campaign navigation (list, create, sheet, delete). It is found by search, can be mentioned with
  `@` and counts in the campaign contents.
- **Roles:**
  - the PC sheet gains the "Roles" field of the NPC sheet;
  - in both sheets the field also suggests the campaign's classes or trades and offers creating one;
  - a chosen class or trade is a link ("tiene la clase u oficio"); everything else stays a free role.
- **"Ubicaciones conocidas"**: the PC sheet gains a tab of known locations, using the `FREQUENTS` link that NPCs
  already use.
- **Blocks:**
  - organizations, locations and classes or trades have an optional common knowledge block, written in the rich
    editor with `@` mentions;
  - the block shows "Asignado a N PJs" with a drop-down, and a button "Actualizar conocimiento común" that opens
    a dialog to choose PCs;
  - general search finds block text, ordered like information items (spec 007 FR-016).
- **Copies** (ADR-0016):
  - a PC holds at most one copy per source;
  - the game master adds or updates it from three places: the PC's organizations and known locations (one source
    at a time), the PC's roles (all its classes or trades) and the source's dialog (several PCs);
  - a copy that differs from the current block is marked "Desactualizado";
  - the PC sheet shows the copies in a secondary collapsible section, one inner tab per source, each with
    "Quitar".
- **Deletion** (spec 007):
  - deleting a PC deletes its copies;
  - deleting a source deletes its block but keeps the copies;
  - deleting a class or trade removes it from every role field;
  - the impact dialog counts these.
- **Test stability** (owner, doc 31 assumption 13): a small task investigates the intermittent Vitest timeouts
  of the spec 007 review (F3).
- **Architecture:**
  - `core/entity-graph` gains `EntityType.CHARACTER_CLASS`, a link kind for "tiene la clase u oficio", and PCs as a
    source of `FREQUENTS`; this spec may change it;
  - the new module `features/character-classes` owns classes or trades;
  - the new module `features/knowledge` (ADR-0015 §8) owns blocks and copies; they are not links;
  - schema changes go in migration 6.
- **Docs:**
  - ADR-0016 accepted before this spec is approved, with the amendment of ADR-0015 it announces;
  - US-027 goes to `in-spec`;
  - glossary and `modules.md` describe blocks, copies, classes or trades and `features/knowledge`.

### Principles check (introduction.md, Niveles de valor)

| Question | Answer |
|----------|--------|
| Does it force classifying anything during the session? | no — blocks and copies are prepared before play |
| Does it pass knowledge on through group membership or a relation? | no — membership, known locations and roles only place a button; a copy exists only after the game master presses it (ADR-0016 §4) |
| Does it rewrite anything already communicated to a character? | no — changing or deleting a source never touches a copy; only the game master's button replaces it (ADR-0016 §3) |
| Does it need AI to be useful? | no |
| Does it expose the game master's current sheets to a player? | no — only the game master uses the app in M1; the player version is M2 |
| Does it make anyone write the same thing twice? | no — a block is written once and copied to many PCs |

### API shape

Paths follow ADR-0009 §7. Payload details are fixed in the plan and the generated OpenAPI.

| Method and path (under `/api/campaigns/{campaignId}`) | Purpose | FR |
|-------------------------------------------------------|---------|----|
| `GET`/`POST /character-classes`, `GET`/`PATCH`/`DELETE …/character-classes/{id}`, `GET …/{id}/deletion-impact` | Classes or trades | FR-001-FR-004 |
| `GET`/`PUT`/`DELETE …/<organizations\|locations\|character-classes>/{id}/common-knowledge` (or a field of the sheet; fixed in the plan) | The block of a source, with its assigned PCs | FR-008-FR-010 |
| `POST …/common-knowledge/copies` with a source and PC ids | Add or update copies | FR-011-FR-014 |
| `GET …/player-characters/{id}/common-knowledge` | A PC's copies, each with its outdated state | FR-015 |
| `DELETE …/player-characters/{id}/common-knowledge/{sourceId}` | Remove a copy | FR-016 |
| Existing link routes of specs 004-005 | Roles with classes or trades, known locations | FR-005-FR-007 |
| `GET /search?q=…` | Blocks in search; classes or trades as results and mention suggestions | FR-003, FR-017 |

## 3. Out of scope

- Pending state, delivery and any automatic update, including at the start of a session (ADR-0016).
- Offering the block when a PC joins an organization (doc 31 Q06).
- Revelations, partial revelation, the PC's journal and recent memories (US-030, US-028, US-031, US-032: M1b).
- Other sources of common knowledge (region, culture, era) and NPC knowledge (`roadmap.md` §4).
- Game rules of a class (level, features): the MVP has no rules.
- History of a block or of a copy.
- The player version of the PC's common knowledge (M2).
- Information items linked to a class or trade by `ABOUT`, highlights of a class, or showing PCs on a location's
  sheet (see §8). Navigating these links in a graph (`relations-navigation`, spec 6 of M1a).
- Export and import of blocks and copies (`portability`).

## 4. Functional requirements

**Rules carried over from specs 004-007:**

- validation answers `400`, an unknown id `404`;
- campaign isolation;
- sheets save automatically (spec 004 FR-027);
- duplicate names use the duplicate-name dialog of spec 004;
- the rich editor of long texts (spec 006 FR-014) and `@` mentions (spec 007);
- deletion with an impact summary (spec 007 FR-011-FR-013).

### Classes or trades (US-027; doc 31 Q01-A)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-001 | The campaign navigation shall have a section "Clases y oficios" that lists every class or trade of the campaign alphabetically, ignoring case and accents, and lets the game master create one by its name. The name is required and unique in the campaign, ignoring case and accents. | US-027 (Q01-A, assumption 1) |
| FR-002 | The sheet of a class or trade shall show its name, editable, its common knowledge block (FR-008), a list "La tienen" with the PCs and NPCs that have it in their roles (each opens its sheet), and the "Mencionada en" block of spec 007 FR-006. It has no description and no secret part. | US-027-5, -6 (assumption 1) |
| FR-003 | A class or trade shall be a search result with its own type badge and type filter "Clase u oficio", a mention suggestion (spec 007 FR-001), and a row in the campaign contents counts. Its search document holds its name and its block. | Q01-A |
| FR-004 | Deleting a class or trade from its sheet shall use the dialog of spec 007 FR-011. The summary counts the PCs and NPCs that have it in their roles, the mentions, and "N PJs conservan su copia del conocimiento común". On confirming, the class, its block and its role links go, and its mentions become plain text (spec 007 FR-012). The copies stay (FR-016). | US-027-10 (assumption 12) |

### Roles and known locations (doc 31 R01-A, R02-A)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-005 | The PC sheet shall have the "Roles" field of the NPC sheet (spec 004), with free roles suggested from those used in the campaign. | R01-A |
| FR-006 | In the "Roles" field of PCs and NPCs, the suggestions shall also list the classes or trades of the campaign, with their type badge, and offer "Crear clase u oficio «…»" for the typed text. Choosing or creating one links the character to it. The link is shown as a chip with the badge that opens its sheet, before the free roles. Removing the chip removes the link only: a PC keeps its copy (FR-016). | US-027-5, -6 (R01-A) |
| FR-007 | The PC sheet shall have a tab "Ubicaciones conocidas", with its count, listing the locations the PC frequents (`FREQUENTS`, as NPCs in spec 004), each opening its sheet, and adding or removing them with the location selector of spec 005. The PC's search document includes the names of its known locations, as NPCs (spec 004 FR-031). | US-027-11 (R02-A) |

### Blocks (US-027-1; doc 31 Q02-A, Q09-B)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-008 | The sheets of organizations, locations and classes or trades shall have a block "Conocimiento común", after the description, edited in the rich editor with `@` mentions. Mentions in a block create `MENTION` links (spec 007 FR-004), and "Mencionada en" names the field "conocimiento común". A block whose text is empty does not exist. | US-027-1 (Q02-A) |
| FR-009 | Under a block the sheet shall show "Asignado a N PJs", or "Sin asignar" with none, never a statement that a PC does not know it. A drop-down lists those PCs, each with "Al día" or "Desactualizado" (FR-015), and opens their sheets. | US-027-2 (Q09-B) |
| FR-010 | Changing, emptying or removing a block, or deleting its source, shall not change any copy and shall show no warning. A source whose block is empty keeps its "Asignado a N PJs". | US-027-8, -10 (ADR-0016 §3) |

### Copies (US-027-2 to -5, -7; ADR-0016)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-011 | When the game master adds or updates the copy of a PC for a source with a block, the system shall store the block's current text as that PC's only copy for that source, replacing the previous one, with the time of the copy. Updating a copy that is already up to date changes nothing. | ADR-0016 §1, §2 (assumption 4) |
| FR-012 | In the PC's "Organizaciones" and "Ubicaciones conocidas" tabs, each row whose source has a block shall show "Añadir conocimiento común" when the PC has no copy, "Actualizar conocimiento común" when the copy is outdated, and nothing to press when it is up to date ("Conocimiento común al día"). Pressing it acts on that PC and that source only, without a dialog. | US-027-2, -3, -11 |
| FR-013 | Next to the PC's roles, a button "Actualizar conocimiento común" shall add or update, in one transaction, the copies of every class or trade of the PC that has a block. It is disabled when there is nothing to add or update. | US-027-5 |
| FR-014 | The button "Actualizar conocimiento común" of a block shall open a dialog that lists every PC with a check box and its state ("Al día", "Desactualizado", "Sin asignar"), inactive PCs marked, with two shortcuts: "Todos" and "Los activos". Confirming adds or updates the copies of the checked PCs in one transaction. Leaving a PC unchecked removes nothing. A PC made active later receives nothing. | US-027-4 (R03-A) |
| FR-015 | A copy shall be "Desactualizado" when its text differs from the current text of its source's block. That state is computed when read and never stored. A copy whose source has no block, or no longer exists, is not marked. | US-027-3 (assumption 11) |
| FR-016 | A copy shall be removed only by "Quitar" in the PC's common knowledge (FR-017), after a confirmation, or by deleting the PC. Removing a membership, a known location or a role, or deleting the source, keeps it. | US-027-7, -9, -10 (R04-A) |

### The PC's common knowledge (doc 31 R05-B)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-017 | At the end of the PC's "Ficha" tab, a collapsible section "Conocimiento común (N)", folded by default, shall show one inner tab per copy, named after its source with its type badge (the last name as text if the source was deleted), alphabetically. Each tab shows the copied text as read-only rich text, the mark "Desactualizado" when it applies, and "Quitar". With no copies, the section says "Sin conocimiento común registrado". | US-027-2, -9 (R05-B) |
| FR-018 | Mentions in a copy shall be shown as in spec 007 FR-003: with the current name of the entity, or as plain text if it no longer exists. A copy creates no `MENTION` link, is not listed in "Mencionada en" and is not searched. | Reading 7 (doc 31) |

### Search (doc 31 Q02-A)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-019 | General search shall find the text of a block, and the result opens the sheet of its source. When all of a source's matches are in the ordinary text of its block, the result goes after every other result, as information items in spec 007 FR-016; a match in a bold word of the block keeps its place. Saving a block updates its source's search document in the same transaction. | Q02-A |

### Deletion (spec 007)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-020 | The impact summary of deleting an organization or a location shall add "N PJs conservan su copia del conocimiento común" when it has copies. That of a PC shall add "N conocimientos comunes" and say they go with it. Deleting a PC deletes its copies and its role links in the same transaction. | US-027-10 (assumption 12) |

## 5. Non-functional requirements

| ID | Requirement (measurable) |
|----|--------------------------|
| NFR-001 | Module layout of ADR-0002/0009/0010/0015 and `modules.md` §5: no feature imports another; `features/knowledge` reaches names, blocks' owners, PCs and deletion only through ports it declares, wired in `apps/api`; copies are not links and have no `LinkKind`; the role link lives in `features/links`; only `adapters/persistence-sqlite` knows SQL. Architecture tests keep passing. |
| NFR-002 | `core/entity-graph` gains `EntityType.CHARACTER_CLASS`, the role link kind (sources PC and NPC, target class or trade) and PC as a source of `FREQUENTS`, and keeps only types and ports. |
| NFR-003 | Schema changes are a new migration `6.sqm`; `1.sqm`-`5.sqm` are unchanged. A test opens a version-5 database holding every entity type and link kind and checks that they are all still there after migrating. |
| NFR-004 | The performance test of spec 007 NFR-004 adds classes or trades, blocks and copies. The limits below apply locally; on CI the test allows 3× (owner, 2026-12-06, a general rule). Every search query stays under 300 ms. Updating the copies of one block for 50 PCs, and reading a PC with 30 copies, each answer in under 300 ms, measured the same way. **Amended (owner, 2026-12-11, process audit P9): every 300 ms limit of this row is 500 ms; the other limits and the 3× rule on CI do not change.** |
| NFR-005 | Ids are UUIDv7 generated in the domain. Errors are Problem Details (RFC 9457) with the problem types of spec 004. OpenAPI is regenerated from code, the web client is generated from it, and the drift checks pass. |
| NFR-006 | Everything is usable with the keyboard only: the roles field with classes, the PC dialog with its shortcuts, the row buttons, the collapsible section and its inner tabs. |
| NFR-007 | The investigation of the Vitest timeouts (F3 of the spec 007 review) ends in a report: either a fix with a run of the web suite under CPU load that passes 5 times in a row, or the measurements that show it is load on the machine and a recommendation. |
| NFR-008 | Works offline (ADR-0004). Every new dependency, its licence and whether it ships with the app are named in the plan and the task reports, and pass the licence check (ADR-0008). |
| NFR-009 | `scripts/test.sh all` and `scripts/test.sh e2e` pass locally and in CI. |
| NFR-010 | Before the review, the owner runs a manual test that covers every FR of this spec in the web app, from a script of steps per FR written by the orchestrator; its result is recorded in this spec (owner, 2026-12-06: the feature is visual). **Result (owner, 2026-12-06): passed** — every FR as expected; the only doubt is that the sheets start to hold more components than are clear at a glance, left to the end-of-M1a review (`roadmap.md`). |

## 6. Acceptance

Executable scenarios (source of truth for "done"), Spanish Gherkin, tag `@spec-008`. `@api` scenarios run
in Cucumber-JVM and `@ui` scenarios in Playwright, with the rule of spec 004: every criterion as `@api`;
`@ui` only for what exists only in the interface, plus one short journey.

- `tests/acceptance/features/character-classes/character-classes.feature`
- `tests/acceptance/features/knowledge/common-knowledge.feature`
- `tests/acceptance/features/player-characters/` (roles and known locations; file fixed in the plan)
- `tests/acceptance/features/deletion/deletion.feature` (new scenarios)
- `tests/acceptance/features/search/search.feature` (new scenarios)
- `tests/acceptance/features/journeys/` (`@ui`, a short journey)

| Requirement | Scenario(s) (titles may be refined when the `.feature` files are written) |
|-------------|------------------------------------------------------------------------------|
| FR-001 | "Crear una clase u oficio"; "No se repite el nombre de una clase u oficio"; `@ui` "La sección lista las clases y oficios" |
| FR-002 | "La ficha de la clase lista quién la tiene" |
| FR-003 | "Buscar una clase u oficio"; "Mencionar una clase u oficio"; "Los contenidos de la campaña cuentan las clases y oficios" |
| FR-004 | "Eliminar una clase u oficio la quita de los roles"; "Eliminar una clase u oficio conserva las copias" |
| FR-005, FR-006 | "Un PJ tiene roles"; "Añadir una clase u oficio a los roles de un PJ"; "Un PNJ con una clase u oficio no tiene conocimiento común"; `@ui` "Crear una clase u oficio desde los roles" |
| FR-007 | "Un PJ conoce una ubicación"; "Buscar un PJ por una ubicación que conoce" |
| FR-008 | "Escribir el conocimiento común de una organización"; "Una mención en un bloque aparece en Mencionada en"; "Vaciar un bloque lo quita" |
| FR-009 | "Un bloque sin copias está sin asignar"; "El bloque cuenta los PJs asignados" |
| FR-010, FR-016 | "Cambiar el bloque no cambia la copia"; "Cambiar la descripción no cambia la copia"; "Dejar la organización conserva la copia"; "Borrar la fuente conserva la copia" |
| FR-011, FR-012 | "Añadir el conocimiento común desde la organización del PJ"; "Actualizar una copia desactualizada"; `@ui` "La fila muestra Añadir, Actualizar o al día" |
| FR-013 | "Actualizar el conocimiento común de las clases de un PJ" |
| FR-014 | "Actualizar el conocimiento común de los PJs activos"; "Un PJ activado después no lo recibe"; `@ui` "El diálogo ofrece Todos y Los activos" |
| FR-015 | "Una copia distinta del bloque está desactualizada"; "Una copia sin bloque no está desactualizada" |
| FR-017, FR-016 | "Quitar una copia"; `@ui` "El conocimiento común del PJ está plegado y tiene una pestaña por fuente" |
| FR-018 | "Una copia no aparece en Mencionada en ni en la búsqueda" |
| FR-019 | "Encontrar el texto de un bloque"; "Un bloque que solo coincide en su texto va al final"; "Un bloque que coincide en negrita se ordena con los demás" |
| FR-020 | "Eliminar un PJ borra sus copias"; "El resumen cuenta las copias que se conservan" |
| Journey | `@ui` "Escribir el conocimiento común del gremio, dárselo a Kael desde su ficha y verlo en su conocimiento común" |
| NFR-001-NFR-003, NFR-005 | Architecture tests, unit tests, migration test, OpenAPI drift check |
| NFR-004 | Automated performance test |
| NFR-006 | `@ui` scenarios driven by keyboard where they apply + review checklist |
| NFR-007 | Task report of the investigation |
| NFR-008, NFR-009 | Licence check, plan and task reports, CI run of the branch |
| NFR-010 | The owner's manual test, recorded before `review-passed` |

## 7. Domain terms

- Already in the glossary: Clase u oficio (`CharacterClass`), Conocimiento común (`CommonKnowledge`), Bloque de
  conocimiento común (`CommonKnowledgeBlock`). Their definitions change to ADR-0016: a PC holds copies, updated by
  hand, and the PC's common knowledge is a collapsible section, not a tab.
- **New in the glossary:**
  - "Copia de conocimiento común" (`CommonKnowledgeCopy`): the text of a block as one PC knows it, with the time
    it was copied;
  - "Desactualizado": a copy that differs from the current block (computed);
  - "Ubicaciones conocidas": the locations a PC frequents (`FREQUENTS`).

## 8. Agent-introduced assumptions

> The owner accepted the assumptions of doc 31 (1-13) on 2026-12-06; they are repeated here. Items marked
> **New** were introduced while writing this spec; the owner confirmed them on 2026-12-06.

From doc 31 (accepted):

- A class or trade has a required name, unique in the campaign ignoring case and accents, with the duplicate-name
  dialog, and its block; no description and no secret part.
- A location's block is its own: copying Puerto Gris does not copy its region's block, nor the other way round.
- An inactive PC can receive copies by hand; only the shortcut "Los activos" leaves it out.
- Adding a copy that already exists and is up to date does nothing, without an error.
- Renaming a source shows at once in the PC's section: the name belongs to the source, not to the copy.
- `features/character-classes` owns classes or trades; `features/knowledge` owns blocks and copies.
- Classes or trades have no links of their own beyond the roles of PCs and NPCs (owner's note: NPCs have them
  too).
- Export and import are left to `portability`.
- "Desactualizado" is computed; a copy whose source has no block is not marked.
- Deleting a PC deletes its copies; deleting a class or trade removes it from roles, counted in the dialog.
- The investigation of the Vitest timeouts is the last task.

Doc 31 assumptions 5 and 6 (pending removals, pending changes) no longer apply: there is no pending state
(ADR-0016).

**New** (while writing this spec):

- A copy also stores the source's type and last name, so a copy of a deleted source still shows its name (FR-017).
- An empty block does not exist: emptying it is the same as removing it, and the "Añadir" buttons do not show for
  that source (FR-008, FR-012).
- In the "Roles" field, class or trade chips come before free roles; free roles keep their order (FR-006).
- An up-to-date row shows the text "Conocimiento común al día" instead of a button (FR-012); the roles button is
  disabled when there is nothing to do (FR-013).
- In the PC dialog, the check boxes start unchecked; the PCs are ordered alphabetically with inactive ones last
  (FR-014).
- The PC's section counts its copies in its title and orders its inner tabs alphabetically by source name
  (FR-017).
- The location sheet does not list the PCs that know it in this spec; it lists only NPCs, as now
  (`relations-navigation` will show links from both sides).
- "Quitar" asks for confirmation in a small dialog that names the source and the PC (FR-016).
- Performance targets: 300 ms for updating one block's copies for 50 PCs and for reading a PC with 30 copies
  (NFR-004).

From the review (finding F4), confirmed by the owner on 2026-12-06:

- "Crear clase u oficio «…»" in the roles field creates the class and then links it, as two requests. When a class
  with that name already exists, it links the existing one without the duplicate-name dialog. If the link fails,
  the class stays created and unlinked, with a generic error (FR-006).

**New** (after the review): the CI factor of the performance limits is 3, a value chosen by the agent; the owner
asked only that CI allow more than the local limits (NFR-004).

## 9. Open questions

- [x] ADR-0016 must be accepted (and ADR-0015 amended) before this spec is approved. Answer (owner, 2026-12-06):
  ADR-0016 accepted and ADR-0015 amended.

## 10. Changelog

- 2026-12-06 — created (draft) from the owner's answers to doc 31 (both rounds) and ADR-0016 (proposed)
- 2026-12-06 — approved by the owner, with ADR-0016 accepted, the **New** assumptions of §8 confirmed, the full
  scope kept although larger than size M, and a manual test of every FR before the review (NFR-010)
- 2026-12-06 — manual test of every FR passed (NFR-010), recorded by the orchestrator from the owner's answer
- 2026-12-06 — review finding F4 accepted by the owner as an assumption (§8)
- 2026-12-06 — performance limits apply locally; CI allows 3× (owner, after an intermittent CI failure of the
  performance test)
- 2026-12-06 — merged into `main` (PR #15); status `implemented`
