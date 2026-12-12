---
id: "017"
slug: aliases-and-filters
status: implemented      # draft | approved | in-progress | implemented | superseded
stories: [US-038, US-039, US-040]
adrs: [ADR-0002, ADR-0007, ADR-0009, ADR-0015, ADR-0018, ADR-0019]
branch: spec/017-aliases-and-filters
owner_session: m1a-017-spec
approved_by: owner (2026-12-12) # human approval is required before status: approved
---

# Spec 017 — Aliases, mentions with their own text, filters and "Añadir relación"

## 1. Problem

In real campaigns one entity goes by several names ("el Encapuchado" is secretly the duke), and the game master
writes it with plurals and articles. Today the search does not favour those names, `@` finds only the name, and a
mention always shows the current name: when Valdris was translated into the format, 947 links stayed as plain text
(doc 50 L04). The owner decided an editor action that marks aliases in the text, distinct from bold, and mentions
that keep the text the game master wrote (US-038, ADR-0018).

Large campaigns also make the lists unusable: 101 organizations, or 35 gods among 53 people. The game master needs
to filter each list and the search by the free types and roles they wrote (US-039). Finally, a free relation can
only be added from a sheet when there is none, and that takes the game master to another section (US-040).

The owner's decisions behind this spec, with the FRs that fulfil them, and the DM walkthrough are in
[`decisions.md`](decisions.md).

## 2. Scope

- **Aliases:** an editor action that marks and unmarks aliases in the main text and the secret part of the
  sheets; aliases in the search and in the `@` suggestions.
- **Mentions with their own text** (ADR-0018): a mention either follows the entity's name or shows its own text;
  the game master can change it either way.
- **Filters:** "Tipo" in the lists of locations, organizations, concepts and objects; "Rol" in the lists of NPCs and
  PCs; both in the search, next to the entity-type filter.
- **"Añadir relación"** on the "Relaciones" group of every sheet, opening the existing free-relation dialog over the
  sheet.
- **Format v2** extended with aliases and mentions with their own text; packages in format v1 and in the v2 of specs
  014 and 016 still import.
- **Docs:** `format/v2/FORMATO.md` and `esquema.json`; glossary terms (§7); US-038, US-039 and US-040 go to `done`
  when implemented; roadmap row 14; a changelog line in spec 011 for FR-006 and FR-007, which FR-027 replaces.

### Principles check (introduction.md, Niveles de valor)

| Question | Answer |
|----------|--------|
| Does it force classifying anything during the session? | no — aliases, types and roles stay optional; a filter only reads what exists |
| Does it pass knowledge on through group membership or a relation? | no — an alias or a mention gives no PC anything (ADR-0015, ADR-0018 §6) |
| Does it rewrite anything already communicated to a character? | no — a mention with its own text is exactly what keeps the game master's prose from being rewritten |
| Does it need AI to be useful? | no — nothing is deduced; aliases are marked by hand (§3) |
| Does it expose the game master's current sheets to a player? | no — an alias found in a secret part is marked as secret, like any match there |
| Does it make anyone write the same thing twice? | no — an alias lives in the text where it is written; there is no alias field |

### API shape

Paths and payloads are fixed in the plan and the generated OpenAPI.

| Operation | Purpose | FR |
|-----------|---------|----|
| Existing writes of each sheet's text fields | Store the alias marks and the mentions with their own text inside the Markdown | FR-001, FR-009-FR-011 |
| Existing search, with alias matches and a type or role filter | The search and `@` | FR-004-FR-008, FR-024 |
| Values of the "Tipo" or "Rol" filter of one entity type, with their counts | The filter controls | FR-019, FR-020, FR-024 |
| Existing lists, filtered by one or more types or roles | The section lists | FR-019-FR-023 |
| Existing export, check and import | Aliases and mentions in format v2 | FR-016-FR-018 |

## 3. Out of scope

- An alias field or form; aliases deduced automatically, by AI or from bold (US-038).
- Aliases in information items (their title and their bold already are strong matches, spec 007), in common
  knowledge blocks, in the descriptions of relations, in attitude notes and in the PC's "Vínculos".
- An importer that reads third-party documents not in the app's format.
- Views pinned by the game master ("Panteón", "Religiones"): M3 (doc 47 Q2). Types on information items (doc 49
  §3.4).
- Filters that include the specializations of a class (FR-021); remembered filters (FR-023).
- Editing or deleting free relations from a sheet; a dialog other than the section's (US-040).
- A different look for a mention with its own text while reading; updating mentions with their own text in bulk.

## 4. Functional requirements

### Aliases (US-038)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-001 | The toolbar of the main text field of each sheet and of its secret part shall have an action "Alias" that marks the selected text as an alias of that sheet's entity, and unmarks it when the selection is already an alias. A text may hold any number of aliases. The fields are the "Descripción" of NPCs, locations, organizations, concepts, objects and classes or trades, the PC's "Descripción", and the "Parte secreta" of the sheets that have one. Other text fields have no such action (§3). | US-038-1 |
| FR-002 | An alias shall look different from bold text, in the editor and while reading: underlined with a dotted line, with the tooltip and accessible description "Alias". Bold text inside an alias keeps its bold. | US-038-1 |
| FR-003 | The action shall be disabled when the selection is empty, spans more than one paragraph or contains a mention. The alias is the marked text without surrounding spaces; an alias that becomes empty after an edit is no longer an alias. | US-038-1 |
| FR-004 | When a search finds every searched word in an alias of an entity's main text, that entity shall be a result ranked with the matches by name. The result shows the entity's name and distinguishing mark, and the line "alias: <alias>". An alias never makes a second result for the same entity. | US-038-2 |
| FR-005 | When the alias found is in the secret part, the result shall be marked as secret, as any match in a secret part is. | US-038-7 |
| FR-006 | The `@` suggestions shall include the entities with an alias that starts with the typed text, shown as "<name> · alias: <alias>", with the distinguishing mark when the name has one. An entity found both by name and by alias appears once, by name. | US-038-3 |
| FR-007 | Bold text that is not marked as an alias shall not be an alias: it does not appear in `@` and does not make a match ranked with the names. It is still found as text of its field, as today. | US-038-6 |
| FR-008 | When two entities have the same alias, the search and `@` shall show both, each with the alias that matched and its distinguishing mark. Nothing is merged. | US-038-8 |

### Mentions with their own text (ADR-0018)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-009 | A mention shall either follow the name or show its own text. Every mention written before this spec follows the name. Both kinds keep the entity's id: navigation, "Mencionada en", search by the shown text and deletion work the same way for both. | US-038-3, US-038-4 |
| FR-010 | When the game master picks an entity in `@` by its name, the mention shall follow the name. When they pick it by an alias, the mention shall show the alias as its own text. | US-038-3 |
| FR-011 | The toolbar of every field with mentions shall have an action "Texto de la mención", enabled when a mention is selected or the cursor is next to one; it shall open "Texto de la mención" with the text the mention shows, the entity's name, "Guardar", "Mostrar el nombre" and "Cancelar". "Guardar" with a new text gives the mention that own text. "Mostrar el nombre", or saving a text equal to the name (ignoring case and accents), makes it follow the name. An empty text cannot be saved. Escape or "Cancelar" changes nothing, and focus goes back to the mention. A click on a mention, or Enter while it is selected, still opens its sheet (spec 007 FR-003). | US-038-5 |
| FR-012 | When an entity is renamed, the mentions that follow its name shall show the new name. The mentions with their own text shall keep their text. | US-038-3, US-038-4 |
| FR-013 | When an entity is deleted, each of its mentions shall become plain text with the text it showed: the last name or its own text (ADR-0018 §3, spec 007). | US-038-3 |
| FR-014 | While reading, a mention with its own text shall look like any other mention. Its tooltip and accessible description shall name the entity ("Gremio de Mercaderes"). | US-038-5 |
| FR-015 | Unmarking an alias shall not change the mentions made with it: they keep their own text. | US-038-3 |

### Export and import (US-038-9)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-016 | The export shall write an alias as `[<alias>]{.alias}` inside the Markdown of its field, and a mention as a link whose text is the text it shows. | US-038-9 |
| FR-017 | The import shall turn `[<text>]{.alias}` into an alias. A link to an entity whose text equals that entity's name (ignoring case and accents) shall give a mention that follows the name; any other text shall give a mention with that own text. This applies to v1 and v2 packages; a v1 package has no aliases. "Comprobar" reports nothing new for either. | US-038-9 |
| FR-018 | `format/v2/FORMATO.md` and `esquema.json` shall describe the alias mark and the two kinds of mention, with one example of each. | US-038-9 |

### Filters (US-039)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-019 | The lists of locations, organizations, concepts and objects shall have a filter "Tipo" whose values are the types used in the campaign by that entity type, in alphabetical order, each with the number of entities that have it. The game master picks one or more values; the list then shows the entities that have any of them. The filter has a search box that narrows its values as the game master types. | US-039-1, US-039-5 |
| FR-020 | The lists of NPCs and PCs shall have a filter "Rol" that works as FR-019. Its values are the roles written as text and the names of the classes or trades held as roles, one value per name. On the NPC list it combines with the existing filters: an NPC is shown when it passes all of them. | US-039-2, US-039-5 |
| FR-021 | A filter shall be strict: the value "Herrero" shows who has the role or the class "Herrero", not who has only a class that specializes "Herrero". | US-039-4 |
| FR-022 | While a "Tipo" filter is active, the locations list shall show the matching locations as a flat list, each with its path ("La Costa Rota › Puerto Gris"), instead of the tree. Removing the filter brings the tree back. | US-039-1 |
| FR-023 | A filter is not remembered: it starts empty when the game master comes back to the section, as the NPC filters do today. When nothing passes it, the list shows "Nada con ese filtro." and a button "Quitar filtros". | US-039-1, US-039-2 |
| FR-024 | In the search, when an entity type that has types or roles is chosen, a second control "Tipo" or "Rol" shall appear with the values of FR-019 or FR-020. The results are then the entities of that type that have any chosen value. Choosing "Todos" or another entity type clears the values. | US-039-3 |
| FR-025 | Values shall be compared ignoring case and accents ("religión" and "Religion" are one value), and shown as written in the oldest entity that has them. | US-039-5 |
| FR-026 | A filter shall only classify: choosing a value changes no entity, no type and no role, and no type or role gets any behaviour. | US-039-6 |

### "Añadir relación" (US-040)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-027 | The "Relaciones" group of every sheet that has one (spec 011 FR-005; on the PC, its tab "Relaciones (n)") shall always have a discreet button "Añadir relación", with or without relations. It replaces "Añadir en Relaciones" (spec 011 FR-006 and FR-007). | US-040-1 |
| FR-028 | "Añadir relación" shall open, over the sheet, the free-relation dialog of the "Relaciones" section with "Desde" set to the sheet's entity. Saving keeps the sheet open and shows the new relation in its group. Cancelling changes nothing. In both cases, focus goes back to the button. | US-040-2, US-040-3 |
| FR-029 | Free relations shall still be edited and deleted only in the "Relaciones" section: the group keeps "Gestionar en Relaciones" when it has relations. | US-040-4 |

## 5. Non-functional requirements

| ID | Requirement (measurable) |
|----|--------------------------|
| NFR-001 | The search keeps its limit of 500 ms (specs 005-010, doc 15 E1) on the performance campaign with one alias per entity; the values of a filter are returned in under 500 ms on that campaign. On CI the tests allow 3× those limits. |
| NFR-002 | The "Alias" action, "Texto de la mención", the filters and "Añadir relación" work with the keyboard alone and have accessible names; the tests check them through the accessibility tree. |
| NFR-003 | An alias text and a mention's own text are shown as text, never as HTML. |
| NFR-004 | No new entity type, and no change to the Konsist exception list of `entity-type-named-outside`. |
| NFR-005 | Works offline (ADR-0004). Every new dependency, its licence and whether it ships with the app are named in the plan and the task reports, and pass the licence check (ADR-0008). |
| NFR-006 | `scripts/test.sh all` and `scripts/test.sh e2e` pass locally and in CI. |
| NFR-007 | The owner runs the manual test script of the plan before `build-done`, and it passes. **Result (2026-12-12):** the owner ran the script (doc 56) and the test passes. |

## 6. Acceptance

Executable scenarios (source of truth for "done"):

- `tests/acceptance/features/aliases/aliases.feature`, `mentions-own-text.feature` — tags `@spec-017`
- `tests/acceptance/features/filters/filters.feature` — tags `@spec-017`
- `tests/acceptance/features/relations/add-relation-from-sheet.feature` — tags `@spec-017`
- `tests/acceptance/features/portability/aliases-portability.feature` — tags `@spec-017`
- `@ui` scenarios run through Playwright (`web/e2e/`); the others through the REST API.

| Requirement | Scenario(s) |
|-------------|-------------|
| FR-001-FR-003 | `@ui` "Marcar y desmarcar un alias"; "Un alias no puede contener una mención" |
| FR-004, FR-005 | "Un alias es coincidencia por nombre"; `@ui` "Un alias de la parte secreta sale como secreto" (walkthrough 2) |
| FR-006, FR-010 | `@ui` "Mencionar con un alias" (walkthrough 1) |
| FR-007 | "La negrita no es un alias" |
| FR-008 | "Dos entidades con el mismo alias" |
| FR-009, FR-012, FR-015 | "Renombrar cambia las menciones por nombre y no las de texto propio" |
| FR-011, FR-014 | `@ui` "Dar texto propio a una mención y devolverla al nombre" (walkthrough 1) |
| FR-013 | "Borrar una entidad deja el texto que mostraba la mención" |
| FR-016-FR-018 | "Exportar e importar alias y menciones"; "Importar un enlace con otro texto da una mención de texto propio" |
| FR-019, FR-023, FR-025 | `@ui` "Filtrar organizaciones por tipo" (walkthrough 3) |
| FR-020, FR-021 | "Filtrar PNJs por rol sin especializaciones" |
| FR-022 | `@ui` "Filtrar ubicaciones muestra la ruta" |
| FR-024 | `@ui` "Buscar con tipo de entidad y rol" (walkthrough 3) |
| FR-026 | Covered by FR-019-FR-024: the scenarios read the entities back unchanged |
| FR-027-FR-029 | `@ui` "Añadir relación desde la ficha" (walkthrough 4); "Cancelar no crea nada" |
| NFR-001 | Search and filter performance tests (backend) |
| NFR-002, NFR-003 | Component tests; the `@ui` scenarios use roles and names |
| NFR-004-NFR-007 | Konsist rule unchanged, licence check, CI run of the branch, manual test script |

## 7. Domain terms

- **Alias** (`alias`): a text marked in an entity's main text or secret part as another name of that entity.
- **Mención de texto propio** (`own-text mention`): a mention that shows the text it was written with, whatever the
  entity's current name; the other kind **sigue al nombre** (`name-following mention`).
- **Filtro de tipo / de rol** (`type filter`, `role filter`): picks the entities of a list or a search that have any
  of the chosen types or roles.

## 8. Agent-introduced assumptions

> Details the agent added without the owner asking for or deciding them. The owner confirmed all of them on approval
> (2026-12-12): "Seguir recomendación en todas".

- **New:** the action's name "Alias", its place in the toolbar, and the dotted underline with the tooltip "Alias"
  (FR-001, FR-002). Doc 49 §5.3 asks only for a look "discreta y coherente con la negrita" and distinct from it.
- The fields with the action (FR-001), from US-038 and doc 51 H04: the PC has no secret part, and its "Vínculos" are
  left out (§3).
- **New:** the action is disabled over a mention or several paragraphs (FR-003).
- An alias match ranks with the name matches and shows "alias: <alias>" (FR-004, FR-006; doc 51 H15).
- **New:** "Texto de la mención", how it opens and its buttons (FR-011). ADR-0018 only says the text can be changed
  and reverted. Saving a text equal to the name makes it follow the name. How it opens, a toolbar action while a
  click keeps opening the sheet, was decided by the owner on 2026-12-12 (changelog).
- **New:** a mention with its own text looks the same while reading, and names its entity in the tooltip (FR-014).
- **New, technical:** the alias syntax `[<alias>]{.alias}` in the package (FR-016), a Pandoc-style bracketed span
  that Markdown editors show as text and an AI can read (doc 51 H03 leaves it to the spec).
- A filter with several values shows the entities that have any of them; it combines with the NPC filters by "and"
  (FR-019, FR-020).
- Filter values with their counts and a search box (FR-019; doc 51 H14). Classes and text roles named alike are one
  value (FR-020).
- **New:** the filtered locations list is flat with paths (FR-022); "Nada con ese filtro." and "Quitar filtros"
  (FR-023); the shown spelling of a value comes from its oldest entity (FR-025).
- The button "Añadir relación" sits in the "Relaciones" group (US-040; doc 49 gives the name), and focus goes back to
  it (FR-028).
- The limit of 500 ms for the filter values (NFR-001), taken from the search limit.

## 9. Open questions

- [x] None left. The owner reviewed the DM walkthrough (`decisions.md`) and confirmed every assumption of §8
  (2026-12-12).

## 10. Changelog

- 2026-12-12 — created (draft)
- 2026-12-12 — approved by the owner, with the DM walkthrough and every assumption of §8
- 2026-12-12 — FR-011 amended by the owner while planning: the sheets' fields are always editable, so a click on a
  mention keeps opening its sheet (spec 007 FR-003) and "Texto de la mención" opens from a toolbar action (owner's
  answer: "Botón en la barra", the recommended option)
- 2026-12-12 — owner's manual test (NFR-007): passes
- 2026-12-12 — implemented (T01-T05); review approved with minor findings F1-F6: F1, F3, F5 fixed, F2 not
  reproducible (guard test added), F4 recorded in plan, F6 closed (owner)
