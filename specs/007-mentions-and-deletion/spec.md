---
id: "007"
slug: mentions-and-deletion
status: implemented         # draft | approved | in-progress | implemented | superseded
stories: [US-013, US-017, US-021, US-026]
adrs: [ADR-0002, ADR-0007, ADR-0009, ADR-0010, ADR-0015]
branch: spec/007-mentions-and-deletion
owner_session: m1a
approved_by: owner (2026-12-05) # human approval is required before status: approved
---

# Spec 007 — Mentions and deletion: `@` mentions in long texts, their references, and deleting entities safely

## 1. Problem

After spec 006 the long texts are rich, but they are still dead text: writing "Elira prometió ayudar" does not
connect the text to Elira (US-017, US-013-5). Nothing but an information item can be deleted, so a mistaken or
obsolete NPC, PC, location or organization stays forever, and deleting must not leave broken links or
mentions behind (US-021).

Decisions taken by the owner for this spec:

- doc 28 Q06-Q08 and its assumptions 6-10 (2026-12-05), as recommended, with one change: an information item
  without a title cannot be mentioned;
- doc 30 Q01-Q03 (2026-12-05), as recommended, and its assumptions, accepted.

## 2. Scope

- **Mentions** (US-017, US-013-5):
  - in every long text of spec 006 FR-014, typing `@` and at least one letter suggests entities by name;
    choosing one inserts a mention;
  - a mention is shown as a link with the **current** name and opens that sheet;
  - saving a text synchronises its `MENTION` links (ADR-0009): a new mention adds one, a removed mention removes
    it.
- **References** (US-017-4, -5; US-026-3):
  - a sheet shows a block "Mencionada en" with the texts that mention it;
  - the entity filter of the information view keeps only the items linked to the entity, and choosing an entity
    sets the "Vínculos" filter to "Vinculadas" (owner, 2026-12-06).
- **Search order** (owner, 2026-12-06): in general search, an information item that matches only in the ordinary
  text of its text field goes after every other result.
- **Search** (doc 30 Q02-A): a text is indexed with the current names of what it mentions; renaming an entity
  reindexes the texts that mention it.
- **Deletion** (US-021):
  - NPCs, PCs, locations and organizations can be deleted from their sheet, after a dialog that summarises the
    impact;
  - every link of the deleted entity goes, and every mention of it becomes plain text with its last name;
  - a location with locations inside offers deleting them too or moving them up one level (doc 28 Q08-A);
  - deleting an information item (spec 006 FR-021) uses the same impact summary, now with its mentions.
- **Architecture:**
  - `core/entity-graph` gains `LinkKind.MENTION`; this spec may change it;
  - `MENTION` links live in `features/links` (ADR-0009, CLAUDE.md);
  - deletion and the rewriting of mentions span features and run inside `TransactionRunner`;
  - schema changes, if any, go in migration 5.
- **Docs:**
  - stories US-017 and US-021 go to `in-spec`; US-017 criterion 1 says "una palabra de su nombre empieza por"
    (doc 28 Q07-A);
  - `modules.md` describes mention synchronisation and deletion.

### Principles check (introduction.md, Niveles de valor)

| Question | Answer |
|----------|--------|
| Does it force classifying anything during the session? | no — `@` is optional and a mention asks for no type |
| Does it pass knowledge on through group membership or a relation? | no — a mention is a reference: it implies no relation between the mentioned entities and transmits no knowledge (ADR-0015, US-017-4) |
| Does it rewrite anything already communicated to a character? | no — nothing is communicated yet. Deletion turns mentions in the game master's own texts into plain text, and the dialog says so beforehand |
| Does it need AI to be useful? | no |
| Does it expose the game master's current sheets to a player? | no — only the game master uses the app in M1 |
| Does it make anyone write the same thing twice? | no — a mention links instead of copying |

### API shape

Paths follow ADR-0009 §7. Payload details are fixed in the plan and the generated OpenAPI.

| Method and path (under `/api/campaigns/{campaignId}`) | Purpose | FR |
|-------------------------------------------------------|---------|----|
| `GET /search?q=…` with a name-only mode (parameter fixed in the plan) | Mention suggestions | FR-001 |
| The existing `PATCH` of each long text's owner | Saving a text synchronises its mentions | FR-004 |
| `GET …/<resource>/{id}/mentioned-in` (or a field of the sheet; fixed in the plan) | The "Mencionada en" block | FR-006 |
| `GET /information?entityId=` | The view's entity filter: only linked items, as in spec 006 | FR-008 |
| `GET /search?q=…` | General search, information items with only ordinary-text matches last | FR-016 |
| `GET …/<resource>/{id}/deletion-impact` (`?contained=delete\|moveUp` for locations) | The impact summary | FR-011, FR-014 |
| `DELETE …/npcs/{id}` · `…/player-characters/{id}` · `…/organizations/{id}` · `…/locations/{id}?contained=delete\|moveUp` | Delete an entity | FR-012-FR-014 |
| `DELETE …/information/{infoId}` | Delete an item (spec 006 FR-021), now rewriting its mentions | FR-015 |

## 3. Out of scope

- Creating an entity from `@` (US-017); detecting names written without `@` or suggesting links (`roadmap.md` §5).
- Mentions in names, tags, motivations, attitude notes and the campaign description: they are not long texts
  (spec 006 FR-014).
- A "Quitar mención" action that edits another text from "Mencionada en" (doc 30 Q03-C).
- Undo, a recycle bin or a history after deleting (US-021; `roadmap.md` §5). Deleting several entities at once.
  Deleting from a list row (only from the sheet).
- Deleting campaigns (US-001, spec 004).
- Information templates (US-014), converting an item into an entity (US-015): `m1a-should`.
- Revealing information and "Conocido por …": US-030, M1b.
- Navigating relations or a graph from mentions (`relations-navigation`, spec 6 of M1a).

## 4. Functional requirements

**Rules carried over from specs 004-006:**

- validation answers `400`, an unknown id `404`;
- campaign isolation;
- sheets save automatically (spec 004 FR-027);
- the rich editor and the list of long texts (spec 006 FR-014): the description and the secret part of NPCs,
  locations and organizations; the description and the bonds of PCs; the text of an information item;
- the name of an untitled item (spec 006 FR-002).

### Mentions (US-017, US-013-5)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-001 | When the game master types `@` followed by at least one letter in a long text, the editor shall suggest at most 8 entities of the campaign (PCs, NPCs, locations, organizations and information items with a title) in which a word of the name or disambiguator starts with the typed text, ignoring case and accents, with the approximate matching of spec 004 FR-029, names first. Each suggestion shows its type badge, its name and disambiguator, and, for an item, its marks. The entity whose text is being edited is not suggested. With no match, the list says "Sin resultados". | US-017-1 (Q07-A, Q06-A) |
| FR-002 | Arrow keys move through the suggestions; Enter or a click inserts a mention of the chosen entity in place of `@` and the typed text; Escape closes the list and leaves the typed text as plain text. Text typed after `@` without choosing a suggestion stays plain text and creates nothing. | US-017-2, -6 |
| FR-003 | A mention shall be stored as `@[Name](entity:<uuid>)` (ADR-0009) and shown, in the editor and when reading, as a link with the entity's **current** name. Clicking it opens that sheet in the side panel, as choosing an entity anywhere else does. A token whose entity does not exist is shown as plain text with its stored name, without a link, and creates no link. | US-017-2, -3 |
| FR-004 | When a long text is saved, the system shall, in the same transaction, synchronise the `MENTION` links of that text: one link per mentioned entity and per field (several mentions of one entity in one text count once); a mention removed from the text removes its link. A mention implies no link between the entities mentioned in one text. | US-017-4, -5, US-013-5 |
| FR-005 | An information item mentioned while it had a title keeps its mentions when its title is removed: they show the name of spec 006 FR-002 (the start of its text). It is no longer suggested by FR-001 until it has a title again. | Doc 30 Q01-A |

### References (US-017-4, US-026-3)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-006 | The sheets of NPCs, locations and organizations shall have a block "Mencionada en", after the "Información" block, and the PC sheet a tab "Mencionada en" with its count. It lists one row per text that mentions the entity, newest change first: the item's name, or the sheet's name with the field ("descripción", "parte secreta", "vínculos"), with its type badge. Choosing a row opens it. An item already linked to the entity by `ABOUT` is not listed here: it stays in "Información" (spec 006 §8). With no rows the block is not shown (the PC tab stays, with count 0). | US-017-4 (doc 28 assumption 6) |
| FR-007 | A row of "Mencionada en" for an information item shall offer "Vincular", which adds an `ABOUT` link to the entity; the item then moves to the "Información" block. No row offers removing the mention: that is done by editing the text. | Doc 30 Q03-A |
| FR-008 | The entity filter of the information view (spec 006 FR-013), and the `entityId` query, shall return only the items linked to the entity by `ABOUT`; an item that only mentions the entity is not returned (it is listed in the entity's "Mencionada en", FR-006). When the game master chooses an entity, the web shall set the "Vínculos" filter to "Vinculadas" and keep it so while an entity is chosen; removing the entity leaves "Vinculadas" chosen and lets it be changed again. | US-026-3 (owner, 2026-12-06) |

### Search (doc 30 Q02-A)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-009 | The search document of a long text shall contain each mention as the mentioned entity's current name, without the token syntax, so a fragment shows "Elira" and never `@[` or `entity:`. | ADR-0010, spec 006 FR-018 |
| FR-010 | When an entity (or an information item's title) is renamed, the system shall, in the same transaction, update the search documents of every text that mentions it, so a search right after the rename finds those texts by the new name and no longer by the old one. | Doc 30 Q02-A |

### Search order (owner, 2026-12-06)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-016 | In general search (spec 004 FR-024-FR-030, spec 006 FR-016), an information item whose matches are all in the ordinary text of its text field shall be listed after every other result, approximate ones included. An item that matches by its title, or by a word in bold (`**…**` or `__…__`) in its text, is a **strong** match and keeps the order of the other results. Within the trailing items the usual order is kept. The mention suggestions (FR-001) and the type filter are not changed: with the filter "Información" alone, strong items come first. | Owner, 2026-12-06 |

### Deletion (US-021)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-011 | When the game master chooses "Eliminar" in the menu of an NPC, PC, location or organization sheet, the web shall open a dialog that names the entity and summarises the impact: the count of each kind of link that will go (memberships, attitudes, frequented locations, locations where it operates, linked information, highlights) and "mencionada en N textos" (texts, not tokens). It says that the mentions will stay as plain text and that this cannot be undone. Confirmation is always asked, also with no links; the button is "Eliminar". Cancelling changes nothing. | US-021-1, -5 |
| FR-012 | On confirming, the system shall in one transaction: delete the entity, all its links (in both directions, including `ABOUT`, `MENTION` and the PC highlights that point to a deleted link) and its search document; replace every mention of it in other texts with its last name as plain text, and update those texts' search documents; and update the search documents that indexed it (an NPC that frequented a deleted location, a PC member of a deleted organization). Information items linked to it are not deleted. Then the web closes its sheet, and it disappears from lists, open sheets and search results. | US-021-2, -3 |
| FR-013 | Rewriting a mention on deletion shall not count as a change of the text: the "newest change first" orders of the view and the sheet blocks do not move. | Doc 30 assumption **New** |
| FR-014 | When the location has locations inside, the dialog shall offer two choices: "Subirlas un nivel" (the primary button) and "Eliminar también las N contenidas" (in red). The summary is recalculated for the choice. "Subirlas un nivel" gives the direct children the deleted location's parent (or none), keeping their own hierarchy; "Eliminar también" deletes every level below, each as FR-012. | US-021-4 (Q08-A) |
| FR-015 | Deleting an information item (spec 006 FR-021) shall use the same impact summary, which now also counts the texts that mention it, and shall turn those mentions into plain text with its last name, as FR-012. | US-021-3 |

## 5. Non-functional requirements

| ID | Requirement (measurable) |
|----|--------------------------|
| NFR-001 | Module layout of ADR-0002/0009/0010 and `modules.md` §5: no feature imports another; the owners of long texts reach mention synchronisation, mention rewriting and reindexing only through ports declared by the consumer and wired in `apps/api`; `MENTION` links live in `features/links`; only `adapters/persistence-sqlite` knows SQL. Architecture tests keep passing. |
| NFR-002 | `core/entity-graph` gains `LinkKind.MENTION` (sources and targets: PC, NPC, location, organization, information) and keeps only types and ports. |
| NFR-003 | Schema changes, if any, are a new migration `5.sqm`; `1.sqm`-`4.sqm` are unchanged. With one, a test opens a version-4 database holding every entity type and link kind and checks that they are all still there after migrating. |
| NFR-004 | The performance test of spec 006 NFR-004 adds mentions to its seeded texts. Every search query, a mention-suggestion query and the information view filtered by an entity stay under 300 ms. Renaming an entity mentioned in 200 texts and deleting an entity with 200 mentions and 50 links each answer in under 1 s, measured the same way. **Amended (owner, 2026-12-11, process audit P9): every 300 ms limit of this row is 500 ms; the other limits and the 3× rule on CI do not change.** |
| NFR-005 | Ids are UUIDv7 generated in the domain. Errors are Problem Details (RFC 9457) with the problem types of spec 004. OpenAPI is regenerated from code, the web client is generated from it, and the drift checks pass. |
| NFR-006 | Everything is usable with the keyboard only: the suggestions, opening a mention, the "Mencionada en" rows and the delete dialog. The owner's manual keyboard check is in M5 (spec 005). |
| NFR-007 | A stored token is never trusted: its name is shown as text, never as HTML; its id is followed only as an entity of the same campaign. A test covers a token with HTML in its name and one pointing to another campaign's entity. |
| NFR-008 | Works offline (ADR-0004). Every new dependency, its licence and whether it ships with the app are named in the plan and the task reports, and pass the licence check (ADR-0008). |
| NFR-009 | `scripts/test.sh all` and `scripts/test.sh e2e` pass locally and in CI. |

## 6. Acceptance

Executable scenarios (source of truth for "done"), Spanish Gherkin, tag `@spec-007`. `@api` scenarios run
in Cucumber-JVM and `@ui` scenarios in Playwright, with the rule of spec 004: every criterion as `@api`;
`@ui` only for what exists only in the interface, plus one short journey.

- `tests/acceptance/features/mentions/mentions.feature`
- `tests/acceptance/features/mentions/references.feature`
- `tests/acceptance/features/deletion/deletion.feature`
- `tests/acceptance/features/information/information-view.feature` (new FR-008 scenario)
- `tests/acceptance/features/information/information.feature` (FR-015 scenarios)
- `tests/acceptance/features/search/search.feature` (new scenarios)
- `tests/acceptance/features/journeys/connected-world.feature` (`@ui`, the journey grows)

| Requirement | Scenario(s) (titles may be refined when the `.feature` files are written) |
|-------------|------------------------------------------------------------------------------|
| FR-001 | "Sugerir por el comienzo de una palabra"; "Una información sin título no se sugiere"; "La propia ficha no se sugiere"; `@ui` "Escribir @El muestra sugerencias con su tipo" |
| FR-002 | `@ui` "Elegir una sugerencia inserta la mención"; `@ui` "Escape deja el texto como está"; "@Nadie no crea nada" |
| FR-003 | "La mención muestra el nombre actual"; `@ui` "Pulsar una mención abre su ficha"; "Un token a una entidad inexistente se muestra como texto" |
| FR-004 | "Mencionar crea la referencia"; "Borrar la mención quita la referencia"; "Mencionar a dos no los relaciona entre sí" |
| FR-005 | "Una información mencionada que pierde el título conserva sus menciones" |
| FR-006 | "La ficha muestra dónde se la menciona"; "Una información vinculada y mencionada aparece una sola vez"; "Se indica el campo de la ficha que menciona" |
| FR-007 | "Vincular desde Mencionada en" |
| FR-008 | "Filtrar la vista por una entidad muestra solo las vinculadas"; "La vista combina la entidad con los demás filtros"; `@ui` "Elegir una entidad marca Vinculadas" |
| FR-016 | "Una información que solo coincide en su texto va al final"; "Una información que coincide en negrita se ordena con las demás"; "Una información que coincide en su título se ordena con las demás" |
| FR-009, FR-010 | "El fragmento muestra el nombre, no el token"; "Tras renombrar, se encuentra el texto por el nombre nuevo" |
| FR-011 | "El resumen cuenta vínculos y menciones"; `@ui` "Eliminar pide confirmación"; `@ui` "Cancelar no elimina nada" |
| FR-012, FR-013 | "Eliminar un PNJ borra sus vínculos"; "Eliminar un PJ, una ubicación y una organización"; "Las menciones quedan como texto con el último nombre"; "Las informaciones vinculadas no se borran"; "Reescribir menciones no cambia el orden" |
| FR-014 | "Subir un nivel las ubicaciones contenidas"; "Eliminar también las contenidas"; `@ui` "El diálogo de una ubicación con contenidas ofrece dos opciones" |
| FR-015 | "Eliminar una información mencionada deja el texto" |
| Journey | `@ui` "Mencionar a Elira en el rumor del puerto, abrir su ficha desde la mención y verla en Mencionada en" |
| NFR-001-NFR-003, NFR-005, NFR-007 | Architecture tests, unit tests, migration test (if any), OpenAPI drift check |
| NFR-004 | Automated performance test |
| NFR-006 | `@ui` scenarios driven by keyboard where they apply + review checklist |
| NFR-008, NFR-009 | Licence check, plan and task reports, CI run of the branch |

## 7. Domain terms

- Already in the glossary: Mención / referencia (`Mention`), Vínculo, Vínculo de información (`LinkKind.ABOUT`).
  The code uses `LinkKind.MENTION` for the link a mention creates.
- **New in the glossary:** "Mencionada en" — the block of a sheet that lists the texts that mention it.

## 8. Agent-introduced assumptions

> The owner accepted the assumptions of doc 28 (6-10) and doc 30 on 2026-12-05; they are repeated here. Items
> marked **New** were introduced while writing this spec; the owner confirmed them on 2026-12-05.

From doc 28 and doc 30 (accepted):

- Suggestions need `@` and at least one letter; arrows, Enter or click, Escape; "Sin resultados" when nothing
  matches. The sheet being edited is not suggested. Draft and rumour items are suggested, with their marks.
- Clicking a mention opens the sheet in the side panel.
- "Mencionada en": one row per text, with the field for sheets, newest change first; several mentions in one
  text count once; hidden when empty.
- A token whose entity does not exist is plain text with its name and creates no link.
- Delete dialog: counts by link kind and "mencionada en N textos"; for a location with children, "Subirlas un
  nivel" is the primary button and "Eliminar también" is red, and the summary follows the choice; confirmation is
  always asked; on confirming the sheet closes and the entity disappears everywhere.
- Deleting does not delete the information items about it; one left without links shows as "Sin vincular".
- "Subirlas un nivel" keeps the inner hierarchy: only the direct children change parent.
- Deleting an information item uses the same impact summary, with its mentions.
- Routes: `DELETE …/<resource>/{id}`, `?contained=delete|moveUp`, `GET …/deletion-impact`.

**New** (while writing this spec):

- Suggestions also match the disambiguator, and order names first (FR-001), reusing the search ranking.
- `MENTION` links are kept per field (one per mentioned entity and field), so "Mencionada en" can name the field
  ("descripción", "parte secreta", "vínculos").
- On the PC sheet "Mencionada en" is a tab with its count, after "Información", like spec 006 did for
  "Información"; on the other sheets it is a block after "Información". The PC tab stays visible with count 0, so
  the tabs do not move; the block of the other sheets is hidden when empty.
- Rewriting mentions when deleting does not count as a change for the "newest change first" orders (FR-013).
- A mention in a secret part appears in "Mencionada en" like any other: only the game master uses the app.
- Performance targets for rename and deletion with 200 mentions: 1 s (NFR-004).
- NFR-007: a token's name is shown as text, and a token pointing to another campaign is treated as missing.

**Owner decisions after the manual test (2026-12-06):**

- The entity filter of the view keeps only linked items, and choosing an entity sets "Vínculos" to "Vinculadas"
  (FR-008, replacing the mention part of US-026-3).
- Information items that match only in ordinary text go last in general search; a title or bold match keeps them
  in place (FR-016).
- Confirmed: the agent assumptions of T04-T06 batched at the manual test (two-step delete for a location with
  children; dialog titles and wording; a mention drops the bold or italic around it; "Eliminar también" sums the
  subtree, counting a text once per mentioned location; moving children up keeps their `updatedAt`; invalid search
  parameters answer 400).

**New** (agent, 2026-12-06, with the owner's decisions above):

- "Bold" means strong emphasis (`**…**`, `__…__`); italic does not count.
- With an entity chosen, "Vínculos" is shown as "Vinculadas" and cannot be changed; removing the entity keeps
  "Vinculadas" chosen and editable again.

## 9. Open questions

- None.

## 10. Changelog

- 2026-12-05 — created (draft) from the owner's answers to doc 28 (Q06-Q08, assumptions 6-10) and doc 30
  (Q01-Q03 and its assumptions)
- 2026-12-05 — approved by the owner, with the **New** assumptions of §8
- 2026-12-06 — amended by the owner after the manual test: FR-008 (only linked items, "Vinculadas" set) and new FR-016
  (search order of information items); T04-T06 assumptions confirmed
- 2026-12-06 — merged into `main` (PR #14); status `implemented`
