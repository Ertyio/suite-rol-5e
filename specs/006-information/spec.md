---
id: "006"
slug: information
status: implemented      # draft | approved | in-progress | implemented | superseded
stories: [US-013, US-025, US-026]
adrs: [ADR-0002, ADR-0007, ADR-0009, ADR-0010, ADR-0015]
branch: spec/006-information
owner_session: m1a
approved_by: owner (2026-12-05) # human approval is required before status: approved
---

# Spec 006 — Information: narrative information, draft and rumour marks, the information view and rich texts

## 1. Problem

After spec 005 the world holds entities, but there is nowhere to write what does not fit in a sheet:

- a fact, a rumour, a piece of lore or an idea, loose or about several entities at once (US-013);
- whether it is still only an idea (a draft) or something someone believes or tells (a rumour) (US-025);
- a way to see all of it in one place and filter it (US-026).

Long texts are still plain text: no headings, lists or emphasis (US-013-6).

Decisions taken by the owner for this spec: doc 28, Q01-Q08 (2026-12-05), all as recommended. The assumptions
were accepted, with assumption 1 changed: an information item without a title cannot be mentioned with `@`.
Q01-B split the roadmap's `information-and-mentions` in two. This spec is the first; `@` mentions and safe
deletion are spec 007 `mentions-and-deletion`.

## 2. Scope

- **Information items** (US-013, except criterion 5): a new module, `features/information`.
  - An item has a required text with basic Markdown and an optional title.
  - It is linked by hand to any number of PCs, NPCs, locations and organizations, with a new `ABOUT` link
    (doc 28 Q04-A).
- **Where it lives** (Q05-A):
  - a side bar section "Información", which is the information view of US-026;
  - a sheet in the side panel, saved automatically;
  - an "Información" block on the sheets of NPCs, locations and organizations, and an "Información" tab on the
    PC sheet.

  An item is created from the section, or from an entity's sheet, already linked to that entity.
- **Marks** (US-025): "Borrador" and "Creencia o rumor", independent of each other. They are shown in the view,
  on the linked sheets and in search results.
- **Information view** (US-026): every item, newest change first, with combinable filters:
  - canon or draft;
  - rumour;
  - linked or not;
  - one entity.
- **Rich long texts** (Q02-A, Q03-A): one editor for every long text, which shows the formatting while the game
  master writes and stores Markdown. The long texts are:
  - the description and the secret part of NPCs, locations and organizations;
  - the description and the bonds of PCs;
  - the text of an information item.
- **Search** (US-013-8, US-019):
  - information items are searchable and can be filtered by type;
  - every long text is indexed without its Markdown syntax.
- **Architecture:**
  - `core/entity-graph` gains `EntityType.INFORMATION` and `LinkKind.ABOUT`; this spec may change it;
  - `features/information` implements `EntityDescriber`, registered in `apps/api`;
  - its persistence goes in `adapters/persistence-sqlite` (migration 4), and its routes in `adapters/rest`.
- **Docs:**
  - stories US-013, US-025 and US-026 go to `in-spec`;
  - the glossary gains "Vínculo de información";
  - `modules.md` describes the manual reference.

### Principles check (introduction.md, Niveles de valor)

| Question | Answer |
|----------|--------|
| Does it force classifying anything during the session? | no — the marks and the links are optional; a new item is canon and needs only its text |
| Does it pass knowledge on through group membership or a relation? | no — an `ABOUT` link is a reference, not knowledge (ADR-0015); nothing records who knows an item |
| Does it rewrite anything already communicated to a character? | no — nothing is communicated in this spec |
| Does it need AI to be useful? | no |
| Does it expose the game master's current sheets to a player? | no — only the game master uses the app in M1 |
| Does it make anyone write the same thing twice? | no — one item is shown on every sheet it is linked to, without a copy |

### API shape

Paths follow ADR-0009 §7. Payload details are fixed in the plan and the generated OpenAPI.

| Method and path (under `/api/campaigns/{campaignId}`) | Purpose | FR |
|-------------------------------------------------------|---------|----|
| `POST /information` · `GET …/information/{infoId}` · `PATCH …/information/{infoId}` | Create, read and edit an item (title, text, marks) | FR-001-FR-004, FR-009 |
| `GET /information?canon=&rumor=&linked=&entityId=` | The information view and its filters; with `entityId` alone, the items of a sheet | FR-006, FR-012, FR-013 |
| `PUT` · `DELETE …/information/{infoId}/about/{entityId}` | Link or unlink an entity | FR-005 |
| `DELETE …/information/{infoId}` | Delete an item | FR-021 |
| `GET /search?q=&type=INFORMATION` | Information in direct search | FR-016-FR-018 |
| `GET /campaigns/{campaignId}` (outside the campaign prefix) | Content counts also of information items | FR-020 |

## 3. Out of scope

- `@` mentions (US-017, US-013-5), and their references on sheets and in the view's entity filter (US-026-3, for
  mentions): spec 007.
- Deleting PCs, NPCs, locations and organizations, and the impact of mentions on any deletion (US-021): spec 007.
  This spec deletes only information items (FR-021, §9).
- Information templates (US-014) and converting an item into an entity (US-015): `m1a-should`.
- Organising sheet fragments as information (US-029): spec 9.
- Revealing information, "Conocido por …", and filtering the view by who knows an item: US-030, M1b.
- Marks on sheets or on paragraphs; other nuances (fact, interpretation, motivation).
- Folders or a hierarchy of information; links between two information items; creating an entity from the "Vincular
  a…" selector.
- Text search inside the view (direct search covers it); remembering the view's filters; paging the view.
- Highlighting an information item in the PC's "Destacadas" tab.
- Images, tables or HTML in texts; attaching files; collaborative or real-time editing; a history of versions.
- Markdown in names, tags, attitude notes and the campaign description.

## 4. Functional requirements

**Rules carried over from specs 004 and 005:**

- validation answers `400`;
- campaign isolation;
- sheets save automatically, and creating uses an explicit dialog (spec 004 FR-027);
- the searchable "Añadir …" selector (spec 005 FR-016).

New limits:

- title: 1-120 characters, or absent;
- information text: 1-20,000 characters;
- the existing long texts keep their limit of 10,000.

### Information items (US-013)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-001 | When the game master creates an information item with a text, the system shall save it with no title, no links and no marks; a title shall be optional. A text that is empty or only blank shall be rejected. | US-013-1, -2 |
| FR-002 | Wherever an item is listed or named (view, sheet blocks, search results, the item's own header), the system shall show its title or, without a title, the first 60 characters of its text without Markdown syntax, cut at a word boundary and followed by "…" when cut. | US-013-2 |
| FR-003 | An item's sheet shall show, in this order, the title, the marks (FR-009), the text in the rich editor (FR-014) and the block "Vinculada a" (FR-005), and save each change automatically. When the game master empties the text, the sheet shall keep the last saved text on the server and say "El texto es obligatorio" until it has a text again. | US-013-1, -2 |
| FR-004 | When the game master creates an item, from the "Información" section ("Nueva información") or from an entity's sheet ("Añadir información"), the web shall open a dialog with "Título" (optional) and "Texto" (required, the rich editor). Created from a sheet, the item shall be linked at once to that entity, and the game master shall stay on that sheet, where the item appears in its block. Created from the section, the item shall open in the side panel. | US-013-1, -3 (Q05-A) |
| FR-005 | When the game master links an item to a PC, an NPC, a location or an organization, from the item's sheet ("Vincular a…", one selector over the four types, each result with its type badge) or from the entity's sheet ("Vincular información existente"), the system shall store one `ABOUT` link (item → entity) in `features/links`. Linking it again shall not duplicate it. Removing it from either side ("×") shall delete it. | US-013-3, -4 (Q04-A) |
| FR-006 | The sheets of NPCs, locations and organizations shall have a block "Información", placed before the secret part, and the PC sheet a tab "Información" with its count. Each lists the items linked to that entity, newest change first. Each row shows the name of FR-002, its marks and a link that opens the item. Each list also has "Añadir información" and "Vincular información existente". | US-013-3, -4 |
| FR-007 | An item linked to several entities shall be one item: a change made from any sheet or from the view shall show on every other place that lists it. | US-013-4 |
| FR-008 | A new item shall be canon: it carries no mark and is known only to the game master. Nothing in this spec records who knows it. | US-013-7, US-025-1 |
| FR-021 | When the game master chooses "Eliminar" on an item's sheet, the web shall ask for confirmation, saying how many entities the item is linked to ("Se eliminará la información y sus 2 vínculos"). On confirming, the system shall delete the item, its `ABOUT` links and its search document in one transaction, and close the sheet; the linked entities are not changed. Cancelling changes nothing. | US-021 (partial, §9-a) |

### Marks (US-025)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-009 | An item's sheet shall have two independent switches, "Borrador" and "Creencia o rumor", saved at once. An item may carry both. Turning "Borrador" off shall make the item canon without changing its text. | US-025-2, -3, -5, -6 |
| FR-010 | When the game master edits an item's title or text, or links or unlinks an entity, the system shall keep its marks: organising does not confirm the canon. | US-025-4 |
| FR-011 | Each mark shall be shown as a badge ("Borrador", "Rumor") wherever an item is listed: the information view, the sheet blocks of FR-006 and search results. A canon item without the rumour mark shows no badge. | US-025-2, -5 |

### Information view (US-026)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-012 | The side bar shall have a section "Información", after "Organizaciones". It lists every item of the campaign, the most recently changed first. Each row shows the name of FR-002, its badges and the entities it is linked to, each with its type. A change is any change to the title, the text, a mark or a link. Choosing a row shall open the item in the side panel. With no items, the section shall explain what an item is and offer "Nueva información". | US-026-1, -7 |
| FR-013 | Above the list, the web shall offer four filters that combine (an item is shown only when it matches all of them). The list shows only the matching items. The filters are not remembered when the section is left. When no item matches, the list shall say so and offer "Quitar filtros". The filters are: "Canon" (Todas, Canon, Borrador); "Rumor" (Todas, Solo rumores, Sin rumores); "Vínculos" (Todas, Vinculadas, Sin vincular); and an entity selector (the items linked to that entity). | US-026-2-US-026-5 |

### Rich long texts (Q02-A, Q03-A)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-014 | Every long text shall be edited in one rich editor that shows the formatting while the game master writes and stores Markdown. The long texts are: the description and the secret part of NPCs, locations and organizations; the description and the bonds of PCs; and the text of an information item. The editor shall offer headings (levels 2 and 3), bold, italic, bulleted and numbered lists and links, both from a small toolbar and from Markdown shortcuts typed in the text (`## `, `- `, `1. `, `**…**`, `*…*`). It shall keep single line breaks as line breaks. | US-013-6 |
| FR-015 | Texts saved before this spec shall be shown as Markdown without being migrated; their line breaks shall be kept. A link shall open in a new tab only when it is `http`, `https` or `mailto`; any other link shall be shown as plain text. Raw HTML in a text shall be shown as text, never interpreted. | US-013-6 |

### Search (US-013-8, US-019)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-016 | When the game master searches, the system shall also return information items, with the rules of spec 004 FR-024, FR-029 and FR-030: the title is the name group, and the text is a text field ("Texto") with its fragment. Each result shall show the type badge "Información", the name of FR-002 and the badges of FR-011. Drafts and rumours are not excluded. | US-013-8, US-025-2 |
| FR-017 | The type filter of search (spec 005 FR-021) shall accept `INFORMATION` and offer the button "Información". | US-019-3 |
| FR-018 | The system shall index every long text without its Markdown syntax, so that "**tesoro**" is found by "tesoro" and a fragment never shows Markdown marks. Every create or update of an item, and every update of a long text, shall update its search document in the same transaction. | ADR-0010 |
| FR-019 | Search results and sheets shall keep listing entities as before; an item linked to an entity does not make the entity match the item's words. | Q04-A |

### Campaign counts (US-001, spec 005 FR-026)

| ID | Requirement | Source |
|----|-------------|--------|
| FR-020 | A campaign's content counts shall also include its information items: the API returns them, and the delete dialog shows them after the organizations. | Doc 28 assumption **New** (§8) |

## 5. Non-functional requirements

| ID | Requirement (measurable) |
|----|--------------------------|
| NFR-001 | Module layout of ADR-0002/0009/0010 and `modules.md` §5: no feature imports another; cross-feature needs go through ports declared by the consumer and wired in `apps/api`; only `adapters/persistence-sqlite` knows SQL; `ABOUT` links live in `features/links`; architecture tests cover `features/information`. |
| NFR-002 | `core/entity-graph` gains `EntityType.INFORMATION` and `LinkKind.ABOUT` (source `INFORMATION`; target `PC`, `NPC`, `LOCATION` or `ORGANIZATION`), and keeps only types and ports. `features/information` implements `EntityDescriber`, registered in `apps/api`. |
| NFR-003 | Schema changes are a new migration `4.sqm`; `1.sqm`-`3.sqm` are unchanged. A test opens a version-3 database holding every entity type and link kind, and checks that after migrating they are all still there. |
| NFR-004 | The performance test of spec 005 NFR-004 also seeds 500 information items (half of them linked, some with marks) and adds a query that matches an item's text; every query stays under 300 ms. The information view with 500 items and with each filter answers in under 300 ms, measured the same way. **Amended (owner, 2026-12-11, process audit P9): every 300 ms limit of this row is 500 ms; the other limits and the 3× rule on CI do not change.** |
| NFR-005 | Ids are UUIDv7 generated in the domain. Errors are Problem Details (RFC 9457) with the problem types of spec 004. OpenAPI is regenerated from code, the web client is generated from it, and the drift checks pass. |
| NFR-006 | Everything is usable with the keyboard only: the editor and its toolbar, the view's filters, the marks and the "Vincular a…" selector. The owner's manual keyboard check is in M5 (spec 005). |
| NFR-007 | Showing a text never runs code from it: raw HTML is not interpreted, and a link is followed only for `http`, `https` and `mailto` (FR-015). A test covers a text containing a `<script>` tag and a `javascript:` link. |
| NFR-008 | Works offline (ADR-0004). Every new dependency, its licence and whether it ships with the app are named in the plan and the task reports, and pass the licence check (ADR-0008). |
| NFR-009 | `scripts/test.sh all` and `scripts/test.sh e2e` pass locally and in CI. |

## 6. Acceptance

Executable scenarios (source of truth for "done"), Spanish Gherkin, tag `@spec-006`. `@api` scenarios run
in Cucumber-JVM and `@ui` scenarios in Playwright, with the rule of spec 004: every criterion as `@api`;
`@ui` only for what exists only in the interface, plus one short journey.

- `tests/acceptance/features/information/information.feature`
- `tests/acceptance/features/information/marks.feature`
- `tests/acceptance/features/information/information-view.feature`
- `tests/acceptance/features/texts/rich-texts.feature`
- `tests/acceptance/features/search/search.feature` (new scenarios)
- `tests/acceptance/features/campaigns/campaigns.feature` (new FR-020 scenario)
- `tests/acceptance/features/journeys/connected-world.feature` (`@ui`, the M1a "sin mapas" journey grows)

| Requirement | Scenario(s) (titles may be refined when the `.feature` files are written) |
|-------------|------------------------------------------------------------------------------|
| FR-001, FR-008 | "Crear una información solo con el texto"; "Una información sin texto no se guarda"; "Una información nueva es canon" |
| FR-002 | "Ponerle título a una información"; "Sin título se muestra el principio del texto" |
| FR-003 | `@ui` "Vaciar el texto no borra la información" |
| FR-004 | `@ui` "Añadir información desde la ficha de un PNJ la deja vinculada"; `@ui` "Crear una información desde su sección la abre" |
| FR-005, FR-006 | "Vincular una información a una ubicación"; "Vincular una información existente desde la ficha"; "Desvincular desde cualquiera de los lados"; "La ficha del PJ lista su información" |
| FR-007 | "La misma información desde dos fichas" |
| FR-021 | "Eliminar una información borra sus vínculos pero no las entidades"; `@ui` "Eliminar una información pide confirmación"; `@ui` "Cancelar no elimina nada" |
| FR-009, FR-010 | "Marcar una información como borrador"; "Quitar la marca de borrador"; "Editar o vincular no confirma el canon"; "Marcar como creencia o rumor"; "Las dos marcas a la vez" |
| FR-011 | "Las marcas se ven en el listado, las fichas y la búsqueda"; `@ui` "Las marcas se distinguen en la ficha vinculada" |
| FR-012 | "La vista muestra toda la información, la más reciente primero"; `@ui` "Abrir una información desde la vista" |
| FR-013 | "Filtrar los borradores"; "Filtrar los rumores"; "Filtrar la información sin vincular"; "Filtrar por una entidad"; "Combinar filtros"; `@ui` "Ningún resultado ofrece quitar filtros" |
| FR-014 | `@ui` "Dar formato con la barra"; `@ui` "Dar formato con atajos de Markdown"; "El formato se guarda como Markdown" |
| FR-015, NFR-007 | "Un texto antiguo conserva sus saltos de línea"; "El HTML de un texto se muestra como texto"; `@ui` "Un enlace javascript: no se sigue" |
| FR-016, FR-017 | "Encontrar una información por su texto"; "Encontrar una información por su título"; "Filtrar la búsqueda por información"; "Los resultados muestran las marcas" |
| FR-018 | "Encontrar una palabra en negrita"; "El fragmento no muestra la sintaxis Markdown" |
| FR-019 | "Una información vinculada no hace que la entidad coincida con su texto" |
| FR-020 | "La campaña cuenta también su información" |
| Journey | `@ui` "Apuntar el rumor del puerto, vincularlo a Puerto Gris y encontrarlo desde la vista" |
| NFR-001-NFR-003, NFR-005 | Architecture tests, unit tests, migration test, OpenAPI drift check |
| NFR-004 | Automated performance test (search and view) |
| NFR-006 | `@ui` scenarios driven by keyboard where they apply + review checklist |
| NFR-008, NFR-009 | Licence check, plan and task reports, CI run of the branch |

## 7. Domain terms

- **Vínculo de información** / `LinkKind.ABOUT`: the link the game master makes by hand from an information item
  to an entity it concerns ("trata de Puerto Gris"). It is a reference, like a mention: it implies no relation
  between the entities of one item and transmits no knowledge. Added to the glossary; `modules.md` §Vínculos
  says that a reference is created with `@` or by hand from an information item.
- Already in the glossary: Información (`InfoItem`), Condición canónica (`CanonStatus`), Borrador
  (`CanonStatus.DRAFT`), Creencia o rumor (`InfoItem.rumor`), Canon.

## 8. Agent-introduced assumptions

> The owner accepted the assumptions of doc 28 on 2026-12-05, assumption 1 changed; they are repeated here. Items
> marked **New** were introduced while writing this spec; the owner confirmed them on 2026-12-05.

From doc 28 (accepted):

- An item without a title is shown by the first ~60 characters of its text, without formatting, in the list,
  the sheets and search. It cannot be mentioned with `@` (owner's change; this applies in spec 007).
- The marks are two switches on the item's sheet, shown as badges in the view, on the linked sheets and in search
  results.
- Search indexes the title in the name group and the text as text, adds "Información" to the type filter, and
  does not exclude drafts.
- The view row shows the name, the marks and the linked entities. Its filters are canon, rumour, linked and
  entity; they are not remembered, and the view has no paging in M1a.
- Supported Markdown: headings 2 and 3, bold, italic, lists and external links (opened in a new tab). No images,
  tables or HTML. Existing texts are not migrated; one that starts with `#` or uses `*` will show formatted.
- The `ABOUT` link (Q04-A): if an item is both linked and mentioned, the sheet shows it once, as linked (spec 007).
- Routes follow `/api/campaigns/{campaignId}/<resource>/{id}` (doc 28 assumption 9; deletion routes in spec 007).

**New** (while writing this spec):

- Limits: title 1-120 characters; information text 1-20,000 characters, twice a description, because an item may
  hold long lore.
- The name without a title (FR-002) is cut at a word boundary and followed by "…".
- Two items may have the same title, with no disambiguator: a title is not an entity name.
- Emptying an item's text keeps the last saved text and shows "El texto es obligatorio" (FR-003).
- Creating from a sheet keeps the game master on the sheet; creating from the section opens the item (FR-004).
- "Vincular a…" is one selector over the four entity types and does not offer creating an entity.
- The "Información" block goes before the secret part. On the PC sheet it is a tab with its count, after
  "Organizaciones".
- The view and the sheet blocks are ordered by the last change, newest first. A change is a change of title,
  text, a mark or a link.
- The "Rumor" filter has three values (Todas, Solo rumores, Sin rumores).
- The section "Información" goes after "Organizaciones" in the side bar, and its empty state offers "Nueva
  información".
- Editor shortcuts: `## ` and `### ` for headings, `- ` and `1. ` for lists, `**…**` and `*…*` for emphasis.
  Single line breaks are kept, so that existing texts look as before.
- The campaign counts and the delete dialog include information items (FR-020).
- The search performance test grows with 500 items, and the view gets its own 300 ms target (NFR-004). Both
  run in the per-push CI, as spec 005 NFR-004 does; the plan states their margin.
- NFR-007: a test of what showing a text never does (HTML, `javascript:` links).

## 9. Open questions

- [x] **Deleting an information item in this spec?** Answer (owner, 2026-12-05): (a), FR-021. Q01-B puts all deletion (US-021) in spec 007, so in this spec
  an item can be created but not deleted. Options:
  - ★ (a) Add a simple deletion of an item here: a confirmation that names how many entities it is linked to,
    and deletes its `ABOUT` links and its search document. Nothing can mention an item yet, so it needs no
    rewriting. Spec 007 adds the impact of mentions.
  - (b) Keep it in 007. Until then, a mistaken item can only be emptied of links and edited.

## 10. Changelog

- 2026-12-05 — created (draft) from the owner's answers to doc 28 (Q01-Q08 and its assumptions)
- 2026-12-05 — approved by the owner: §9 answered (a), FR-021 deletes an information item; the **New**
  assumptions of §8 confirmed
- 2026-12-05 — owner's manual test (doc 29): everything works, no changes; the doubtful points of the build (the "Título"
  field and toolbar button, bundle size, wording) are kept
- 2026-12-05 — merged into `main` (PR #13); status `implemented`
