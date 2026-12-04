---
id: "004"
slug: campaigns-npcs-locations
status: implemented      # draft | approved | in-progress | implemented | superseded
stories: [US-001, US-005, US-008, US-009, US-019]
adrs: [ADR-0002, ADR-0007, ADR-0009, ADR-0010]
branch: spec/004-campaigns-npcs-locations
owner_session: m1a
approved_by: owner (2026-12-04) # human approval is required before status: approved
---

# Spec 004 — Campaigns, NPCs and locations (first vertical slice of M1a)

## 1. Problem

The app has a walking skeleton and no product feature. The game master cannot yet keep campaigns
apart (US-001), record NPCs with only a name (US-005), place locations inside each other (US-008),
say which locations an NPC frequents (US-009) or find any of it by typing (US-019). This slice is the
smallest one that exercises every cross-cutting decision of ADR-0009 and ADR-0010 (entity graph,
links store, `EntityDescriber`, `TransactionRunner`, one SQLite database per campaign, FTS5 search),
so that architectural problems show up here and not in later specs (roadmap §3, doc 16 D01).

Decisions taken by the owner for this spec: doc 21 (S05-A: F6) and doc 22 (Q01-Q10).

## 2. Scope

- **Campaigns** (US-001): create, list by last use, open, rename and delete with confirmation by
  typing the name. Campaign names are unique (doc 22 Q04-C). One SQLite database per campaign plus
  `index.db` (ADR-0010). A campaign whose database is newer than the app is refused (F6, doc 21 S05-A),
  and the migration path is tested.
- **NPCs** (US-005): create with only a name; short description, motivations and roles (free tags
  with suggestions); duplicate-name warning and mandatory disambiguator.
- **Locations** (US-008): "inside" hierarchy owned by `locations`; tree view; path; move with the
  "Inside" field and by drag and drop in the tree (doc 22 Q06-B); no cycles; short description and
  type tags. Same duplicate-name rule as NPCs.
- **Frequents** (US-009): `FREQUENTS` links in `features/links`; creating an NPC from a location links
  it in the same transaction; NPCs of contained locations on request.
- **Search** (US-019, partial, doc 22 Q01-A): criteria 1 (case), 4 (name before text), 5 (accents) and
  7 (keyboard shortcut), plus the "match in the text" indication, over NPCs and locations; and
  **approximate (fuzzy) search** for misspelled words (owner request of 2026-12-04, US-019-9).
- **Architecture:** `core/campaign`, `core/entity-graph` (only `NPC`, `LOCATION`, `FREQUENTS` and
  `Visibility`, doc 22 Q09-A), `features/{npcs,locations,links,search}`, their persistence in
  `adapters/persistence-sqlite`, REST routes in `adapters/rest`, wiring in `apps/api`.
- **Web:** first real screens: campaign list (home) and the campaign shell of doc 22 Q07-A.
- **Docs:** roadmap §3 sentence on how search is split (Q01-A) and the AI menu note (Q07);
  `modules.md` F01 (unique campaign name); stories set to `in-spec`; US-001 criterion 7 and US-008
  scope (drag and drop); glossary term `LocationPath`.

### API shape

Paths follow ADR-0009 §7. Payload details are fixed in the plan and the generated OpenAPI.

| Method and path (under `/api`) | Purpose | FR |
|--------------------------------|---------|----|
| `GET /campaigns` · `POST /campaigns` | List · create | FR-001-FR-004 |
| `GET /campaigns/{campaignId}` · `PATCH` · `DELETE ?confirmName=` | Read (with content counts) · rename / describe · delete | FR-007, FR-008 |
| `POST /campaigns/{campaignId}/open` | Open (records last use, applies migrations, F6) | FR-005, FR-006 |
| `GET` · `POST /campaigns/{campaignId}/npcs` · `GET` · `PATCH …/npcs/{npcId}` | NPCs | FR-010-FR-014 |
| `GET /campaigns/{campaignId}/npc-roles?prefix=` | Role suggestions | FR-012 |
| `GET` (tree) · `POST /campaigns/{campaignId}/locations` · `GET` · `PATCH …/locations/{locationId}` | Locations | FR-015-FR-020 |
| `GET /campaigns/{campaignId}/location-types?prefix=` | Type suggestions | FR-018 |
| `PUT` · `DELETE …/npcs/{npcId}/frequented-locations/{locationId}` | Add / remove a frequents link | FR-021 |
| `POST …/locations/{locationId}/npcs` · `GET …/locations/{locationId}/npcs?includeContained=` | Create an NPC from a location · NPCs of a location | FR-022, FR-023 |
| `GET /campaigns/{campaignId}/search?q=` | Direct search | FR-024, FR-025, FR-029, FR-030, FR-031 |

## 3. Out of scope

- Deleting NPCs or locations: US-021, spec 4 (doc 22 Q02-A).
- Secret part of NPCs and locations (US-011) and search matches in secret parts (US-019-6): spec 2.
- Search filter by type (US-019-3) and the 300 ms / 2,000 items target (US-019-8): specs 2-3.
  Notes as search results (US-019-2): spec 4.
- Rebuilding the search index from all describers (ADR-0010 §4): spec 6 (`portability`), where import
  needs it. Here the index is only kept in sync on every write.
- Markdown rendering and `@` mentions in texts: spec 4 (doc 22 Q05-A). Texts are plain text with line breaks.
- Visibility UI (US-012) and the contextual navigation panel with back/forward history (US-020):
  spec 3. Visibility is stored on links only (FR-021).
- Portraits (US-016), PCs, organizations, notes, NPC narrative dimensions (US-004, US-006, US-007,
  US-010): later specs.
- The AI menu itself: only its space is reserved (FR-027); AI arrives in M3.
- Archiving or duplicating campaigns; more than one open campaign at a time; drag and drop anywhere
  other than the location tree.
- Sample campaign and getting started (F13): spec 7.

## 4. Functional requirements

**Same name.** Two names are *the same* when they are equal after trimming leading and trailing
spaces, collapsing inner runs of spaces, ignoring case and removing diacritics (doc 22 Q03-A).
**Length limits** (doc 22 Q10-A): name 1-120 characters; disambiguator 1-60; tag (role, location
type) 1-40; campaign description ≤ 500; NPC and location description and motivations ≤ 10,000. Text
values are trimmed; a name made only of spaces is empty.

### Campaigns (US-001)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-001 | When the game master creates a campaign with a valid name and an optional description, the system shall create its folder `campaigns/<campaignId>/` with `campaign.db` at the current schema version and its row in `index.db`, and the campaign shall appear in the campaign list. | US-001-1 |
| FR-002 | If a name (of a campaign, NPC or location), a disambiguator, a tag or a description is empty when required or exceeds its limit, the system shall not save anything and shall answer `400` with a validation problem naming each invalid field; the web shall show the message next to the field. | US-001-6, US-005-5 |
| FR-003 | If a campaign is created or renamed with the same name as another campaign, the system shall refuse it with `409` (problem `campaign-name-taken`) and the web shall say that a campaign with that name already exists. | US-001-7 (Q04-C) |
| FR-004 | When the game master lists campaigns, the system shall return them ordered by last use, most recent first; a campaign never opened counts as used at its creation. | US-001-2 |
| FR-005 | When the game master opens a campaign, the system shall record the current time as its last use, close the previously open campaign database, open its database and apply pending migrations in order. | US-001-1 |
| FR-006 | If the campaign database has a schema version higher than the app's, the system shall not open it, shall not modify the file, and shall answer `409` (problem `campaign-newer-version`); the web shall show "Esta campaña se creó con una versión más nueva de la aplicación; actualízala para abrirla". | F6 (doc 21 S05-A) |
| FR-007 | When the game master renames a campaign or changes its description, the new values shall be shown in the campaign list and inside the campaign. | US-001-4 |
| FR-008 | When the game master asks to delete a campaign, the web shall show how many NPCs and locations it contains and enable deletion only when the typed text equals the campaign name exactly; the API shall delete the folder and the `index.db` row only if `confirmName` equals the name exactly, otherwise answer `400` (problem `deletion-not-confirmed`) and change nothing. | US-001-5 |
| FR-009 | Every NPC, location and link shall belong to exactly one campaign: a request under `/api/campaigns/{campaignId}/…` shall only see that campaign's data, and an unknown `campaignId` (or entity id in that campaign) shall answer `404` as a problem. | US-001-3 |

### NPCs (US-005) and the duplicate-name rule

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-010 | When the game master creates an NPC with only a name, the system shall save it; description, motivations and roles shall be optional and editable later, and an NPC with empty optional fields shall show no "incomplete" warning. | US-005-1, -2, -4 |
| FR-011 | Roles shall be free tags: on save, the system shall trim them and drop repeated tags of the same NPC (same-name rule). | US-005-2 |
| FR-012 | While the game master types a role, the web shall suggest the roles already used in the campaign that start with the typed text (same-name rule), and shall accept any new value. | US-005-3 |
| FR-013 | If an NPC or a location is created or renamed with the same name as one or more entities of the same type and no disambiguator, the system shall not save it and shall answer `409` (problem `duplicate-name`) listing those entities (id, name, disambiguator); the web shall warn, offer to open each of them and, if the game master continues, require a disambiguator. With a disambiguator not already used by an entity of the same type and name, the entity shall be saved. | US-005-6, -7 |
| FR-014 | Wherever an NPC or a location is shown by name in lists, search results, suggestions and paths, its disambiguator (if any) shall be shown next to the name. | US-005-8 |

### Locations (US-008)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-015 | When the game master creates a location with only a name, the system shall save it without a parent; when it is created inside another location, it shall be a child of that location. | US-008-1, -2 |
| FR-016 | A location's sheet shall show its path from the root ("Puerto Gris › La Sirena Varada") and its directly contained locations. | US-008-2 |
| FR-017 | When the game master changes a location's parent (with the "Inside" field, which searches locations and offers "none", or by dragging it onto another tree node or onto the root area), the location shall move with all its contained locations. | US-008-3 (Q06-B) |
| FR-018 | Locations shall have an optional short description and type tags with the same rules and suggestions as NPC roles (FR-011, FR-012). | US-008-6 |
| FR-019 | If the new parent is the location itself or one of its contained locations, the system shall answer `409` (problem `location-cycle`) and change nothing; the web shall explain that a location cannot be inside itself or inside one of its contained locations, also when the attempt is a drop in the tree. | US-008-4 |
| FR-020 | The location list shall be a tree whose nodes can be expanded and collapsed; each level is ordered alphabetically ignoring case and accents. | US-008-5 |

### Frequents (US-009)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-021 | When the game master adds a location to the locations an NPC frequents, the system shall store one `FREQUENTS` link (NPC → location) in `features/links` with visibility `GameMasterOnly`; adding it again shall not duplicate it; removing it shall delete it. An NPC may frequent several locations. | US-009-1, -4, -5 |
| FR-022 | When the game master creates an NPC from a location's sheet, the system shall create the NPC and its `FREQUENTS` link to that location in one transaction (`TransactionRunner`); if either write fails, neither shall persist. | US-009-2 |
| FR-023 | A location's sheet shall list the NPCs that frequent it, and an NPC's sheet the locations it frequents (with their path); on request ("include contained locations") the location shall also list the NPCs of every location below it, each with the path of its location relative to the open one, once per location it frequents. | US-009-1, -3 |

### Search (US-019, partial)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-024 | When the game master searches a text, the system shall return up to 50 NPCs and locations in which every searched word matches the beginning of a word of their name, disambiguator, description, motivations or tags, ignoring case and accents; the words may match in different fields of the same entity. Results whose searched words all match in the name or disambiguator come before the rest. | US-019-1, -4, -5, -10 |
| FR-030 | When the searched text contains a common word of the stop-word list (§8) and at least one word that is not in it, the system shall ignore the common words; when every searched word is in the list, the system shall search them as usual. | US-019-11 |
| FR-025 | Each result shall show its type, name and disambiguator; when the match is not in the name, it shall name the field and show a fragment with the match highlighted. Choosing a result opens its sheet. | US-019 (text match) |
| FR-029 | When a searched word of 4 or more characters is misspelled, the system shall also return the entities that have an indexed word within the allowed edit distance of it, comparing the searched word with the beginnings of each indexed word whose length differs from the searched word's by at most the allowed edits (1 edit for words of 4-7 characters, 2 for 8 or more; an insertion, deletion, substitution or swap of two adjacent letters is one edit; case and accents ignored). Exact and prefix matches always come before approximate-only matches, and an approximate result is marked as such (when the match is not in the name, its fragment highlights the approximated word). With several searched words, each word must match, exactly or approximately. | US-019-9 |
| FR-026 | Every create or update of an NPC or a location, and every write that changes what FR-031 indexes for an NPC (adding or removing a frequents link, renaming or moving a location the NPC frequents or one containing it), shall update the affected search documents in the same transaction as the write, so a search right after the write finds the new values and no longer finds the old ones. | ADR-0010 |
| FR-031 | When the game master searches for an NPC, the system shall also match the searched words against the names and disambiguators of the locations the NPC frequents and of every location containing them (so "elira puerto" finds the Elira who frequents La Sirena Varada inside Puerto Gris); such matches are not name matches: the result goes after name matches and names the field `locations`. | US-019-12 |

### Web shell (doc 22 Q07-A)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-027 | The home page shall be the campaign list. Inside a campaign, the web shall show a top bar (campaign name, search box, and an empty area on the right reserved for the future AI menu), a side bar with the sections "PNJs" and "Ubicaciones", and in each section the list with the selected sheet next to it, edited in place: each change of a sheet is saved without a save button, when the field loses focus (tags and selectors as soon as they change). Creating a campaign, an NPC or a location, and editing a campaign from the home page, use a dialog with an explicit button. All visible texts come from the Spanish i18n catalog. | Q07-A, US-001 |
| FR-028 | When the game master presses `Ctrl+K` (`⌘K` on macOS) on any campaign screen, the web shall open the search in an overlay; closing it shall leave the screen as it was. | US-019-7 |

## 5. Non-functional requirements

| ID | Requirement (measurable) |
|----|--------------------------|
| NFR-001 | Module layout of ADR-0002/0009/0010 and `modules.md` §5: no feature imports another; cross-feature needs go through ports declared by the consumer and wired in `apps/api`; only `adapters/persistence-sqlite` knows SQL; architecture tests pass and cover the new modules. |
| NFR-002 | `core/entity-graph` contains only types and ports: `EntityRef`, `EntityType` {`NPC`, `LOCATION`}, `LinkKind` {`FREQUENTS`}, `Visibility`, `EntityDescriber`, `TransactionRunner`. `npcs` and `locations` implement `EntityDescriber`, registered in `apps/api`. |
| NFR-003 | Ids are UUIDv7 generated in the domain; clients never send ids on create. |
| NFR-004 | Schema changes are new numbered migrations (`2.sqm` …); `1.sqm` is unchanged. A test opens a database created at version 1 of a two-version fake schema and checks it is migrated to version 2 (doc 19 R01, doc 21 S05). |
| NFR-005 | Errors are Problem Details (RFC 9457) with `type` `urn:suite-rol-5e:problem:<slug>`; OpenAPI is regenerated from code and the web client is generated from it (drift checks pass). |
| NFR-006 | The location tree, the "Inside" selector and the search overlay are usable with the keyboard only; drag and drop has the "Inside" field as its keyboard alternative. |
| NFR-007 | Works offline (ADR-0004). Every new dependency and its licence is named in the task reports and passes the licence check (ADR-0008). |
| NFR-008 | `scripts/test.sh all` and `scripts/test.sh e2e` pass locally and in CI. |

## 6. Acceptance

Executable scenarios (source of truth for "done"), Spanish Gherkin, tag `@spec-004`; `@api` run in
Cucumber-JVM, `@ui` in Playwright (doc 22 Q08-A: every criterion as `@api`; `@ui` only for what exists
only in the interface, plus one short journey):

- `tests/acceptance/features/campaigns/campaigns.feature`
- `tests/acceptance/features/npcs/npcs.feature`
- `tests/acceptance/features/locations/locations.feature`
- `tests/acceptance/features/links/frequents.feature`
- `tests/acceptance/features/search/search.feature`
- `tests/acceptance/features/journeys/connected-world.feature` (`@ui`, start of the M1a "sin mapas" journey)

| Requirement | Scenario(s) (titles may be refined when the `.feature` files are written) |
|-------------|------------------------------------------------------------------------------|
| FR-001 | "Crear una campaña y verla en la lista" |
| FR-002 | "No se crea una campaña sin nombre"; "No se crea un PNJ sin nombre"; "Un nombre demasiado largo se rechaza" |
| FR-003 | "No se crean dos campañas con el mismo nombre"; "No se renombra una campaña con el nombre de otra" |
| FR-004 | "Las campañas se listan por último uso" |
| FR-005, NFR-004 | "Abrir una campaña registra su último uso"; adapter test of the migration path |
| FR-006 | "Una campaña de una versión más nueva no se abre" |
| FR-007 | "Renombrar una campaña" |
| FR-008 | "Eliminar una campaña confirmando su nombre"; "Sin confirmar el nombre no se elimina"; `@ui` "El botón de eliminar se activa al escribir el nombre" |
| FR-009 | "Lo creado en una campaña no aparece en otra"; "Una campaña desconocida responde con un problema" |
| FR-010, FR-011 | "Crear un PNJ solo con su nombre"; "Completar la ficha de un PNJ" |
| FR-012, FR-018 | "Sugerencias de roles ya usados"; "Sugerencias de tipos de ubicación"; `@ui` "Se sugieren roles al escribir" |
| FR-013, FR-014 | "Aviso de PNJ con el mismo nombre"; "Crear un segundo PNJ con distintivo"; "El mismo nombre sin tildes ni mayúsculas cuenta como repetido"; "Ubicación con el mismo nombre" |
| FR-015, FR-016 | "Crear una ubicación sin ubicación superior"; "Crear una ubicación dentro de otra y ver su ruta" |
| FR-017 | "Mover una ubicación con sus contenidas"; `@ui` "Mover una ubicación arrastrándola en el árbol" |
| FR-019 | "Una ubicación no puede quedar dentro de sí misma"; "Ni dentro de una de sus contenidas" |
| FR-020 | `@ui` "Desplegar y plegar el árbol de ubicaciones" |
| FR-021 | "Indicar que un PNJ frecuenta una ubicación"; "Quitar una ubicación a un PNJ"; "Un PNJ en dos ubicaciones" |
| FR-022 | "Crear un PNJ desde una ubicación lo vincula" (+ integration test: a failure in the link write rolls back the NPC) |
| FR-023 | "Ver los PNJs de las ubicaciones contenidas" |
| FR-024, FR-025 | "Buscar sin distinguir mayúsculas"; "Buscar sin distinguir tildes"; "El nombre va antes que el texto"; "Se indica la coincidencia en el texto" |
| FR-026 | "Tras renombrar, la búsqueda encuentra el nombre nuevo y no el antiguo" |
| FR-029 | "Encontrar un nombre mal escrito"; "Encontrar un nombre a medio escribir con una errata"; "Lo exacto va antes que lo aproximado"; "Las palabras cortas no se buscan de forma aproximada"; "Dos erratas en una palabra corta no encuentran nada" |
| FR-024, FR-030 (amendment) | "Las palabras pueden coincidir en campos distintos"; "Las palabras comunes se ignoran"; "Buscar solo palabras comunes las busca igualmente" |
| FR-031, FR-026 (amendment) | "Encontrar un PNJ por su nombre y una ubicación que frecuenta"; "Encontrar un PNJ por una ubicación que contiene la que frecuenta"; "Tras quitar la ubicación, ya no se encuentra por ella"; "Tras renombrar la ubicación, se encuentra por el nombre nuevo" |
| FR-027, FR-028 | `@ui` "Abrir la búsqueda con el atajo de teclado sin perder la pantalla" |
| Journey | `@ui` "Crear Puerto Gris, crear Elira desde allí y encontrarla buscando" |
| NFR-001-NFR-003, NFR-005 | Architecture tests, unit tests, OpenAPI drift check |
| NFR-006 | `@ui` scenarios driven by keyboard where they apply + review checklist |
| NFR-007, NFR-008 | Licence check, task reports, CI run of the branch |

## 7. Domain terms

- **Ruta de ubicación** / `LocationPath`: the chain of locations from the root to a location, shown as
  "Puerto Gris › La Sirena Varada". Added to the glossary.
- No other new terms: campaign, NPC, location, disambiguator, role, link, world relation and
  visibility are already in the glossary.

## 8. Agent-introduced assumptions

> The owner confirmed the assumptions of doc 22 on 2026-12-04 ("los supuestos son correctos"); they are
> repeated here. Items marked **New** were introduced while writing this spec; the owner confirmed them
> on 2026-12-04 with the approval.

- Last use of a campaign = the last time it was **opened**, not every edit.
- Deleting a campaign: the summary counts NPCs and locations; the typed confirmation is compared
  exactly (case-sensitive); deletion removes its folder and its `index.db` row.
- NPC lists and each level of the location tree are sorted alphabetically ignoring case and accents.
- Location type tags use the same suggestions mechanism as NPC roles.
- The duplicate-name warning lists every entity of the same type with that name, each with "Abrir";
  the disambiguator is asked of the new entity, not the existing one.
- "NPCs of contained locations" covers every level below, with the relative path; an NPC frequenting
  several of them appears once per location.
- Search covers name, disambiguator, description, motivations and tags; prefix match ("eli" finds
  "Elira"); at most 50 results; non-name matches show the field and a highlighted fragment.
- One campaign database open at a time on the server; opening another closes the previous one.
- F6 message: the text of doc 21 S05-A; HTTP `409` with Problem Details.
- No special empty states beyond a text and the create button.
- Ids (UUIDv7) are generated by the domain on the server; the client never sends them on create.
- **New:** campaign names use the same "same name" comparison as entities (case, accents, spaces), and
  uniqueness also applies on rename.
- **New:** a disambiguator must itself be unique among entities of the same type and the same name
  (a second "Elira (del puerto)" is refused with the same `duplicate-name` problem).
- **New:** a campaign never opened sorts by its creation time (FR-004).
- **New:** a request to a campaign that is not the open one opens its database implicitly (without
  updating last use); only `POST …/open` records last use.
- **New:** problem `type` values are URNs `urn:suite-rol-5e:problem:<slug>` with the slugs
  `validation-failed`, `campaign-name-taken`, `campaign-newer-version`, `deletion-not-confirmed`,
  `duplicate-name`, `location-cycle`, `not-found`.
- **New:** the reserved AI area of the top bar is empty in M1 (no visible control); roadmap §4 (M3)
  records it as the place of the future AI menu.
- **New:** story US-001 gains criterion 7 (unique campaign name) and US-008's scope mentions drag and
  drop, so the stories match the owner's answers Q04-C and Q06-B.

- T03 contract details, confirmed by the owner on 2026-12-04: the relative path of an NPC of a contained
  location runs from just below the open location down to the NPC's location; a multi-word search needs
  every word; a repeated role or type tag keeps its first spelling.
- **Fuzzy search (amendment, confirmed by the owner on 2026-12-04):** the thresholds of FR-029 (no fuzzy below
  4 characters, 1 edit up to 7, 2 from 8), comparing with the beginning of indexed words (so a half-typed
  word with a typo still matches), adjacent swaps counting as one edit, and approximate results always after
  exact and prefix ones. Implemented with the FTS5 vocabulary table (`fts5vocab`) and an edit distance
  computed in `features/search`; no new dependency.
- T05 contract details, confirmed by the owner on 2026-12-04: an invalid UUID in `{campaignId}` answers `404`
  `not-found`; a body that is not a JSON object (or has a non-string `name`/`description`) answers `400`
  `validation-failed` with `errors: []`, and a missing `name` on create counts as `""`; the OpenAPI request body
  of `PATCH` is a generic object (absent field = unchanged, documented in the route KDoc); campaign content
  counts stay `0` until the NPC and location repositories exist (T07, T08); the problem mapping lives in one
  shared StatusPages block in `adapters/rest`.
- T06 search details, confirmed by the owner on 2026-12-04: name and disambiguator come from the search index
  rows (search needs no describer); secret and blank fields are not indexed; a fuzzy candidate is an indexed
  word, not already prefix-matched, one of whose beginnings (length of the searched word ± the allowed edits)
  is within the allowed distance ("Brato" finds "Bartolomeo"); fragments are at most 120 characters around the
  first match, ellipses included.
- T07 location details, confirmed by the owner on 2026-12-04: an unknown `parentId` (create or move) answers
  `404` `not-found` and a malformed one `400` `validation-failed` without field errors; the duplicate-name rule
  runs on update only when the name or disambiguator changes; location search fields are `name`,
  `disambiguator`, `description` and `tags` (types joined by ", "); suggestions are distinct, sorted
  alphabetically and at most 20; a malformed id in any path (`{campaignId}`, `{locationId}`…) answers `404`
  `not-found`.
- T08 NPC details, confirmed by the owner on 2026-12-04: ordering, suggestions and the duplicate-name check on
  update as for locations; NPC search fields are `name`, `disambiguator`, `description`, `motivations` and
  `tags` (roles joined by ", "); `GET …/npcs` returns `[{id, name, disambiguator?}]` without pagination and
  `GET …/npcs/{npcId}` the full sheet; in `PATCH` an absent field is kept and `null` clears it (`name: null` is a
  required-field error, `roles: null` leaves no roles).
- Search ranking details of the amendment, confirmed by the owner on 2026-12-04: relevance is the sum, over the
  searched words, of each word's best match in the entity (repeating a word does not win; ties keep their
  order); a non-name result shows the field and fragment of the row that best matches any searched word; a
  name-group result shows no field or fragment.
- **Words across fields and stop words (amendment at the owner's request, 2026-12-04):** the owner decided that
  the searched words may match in different fields of the same entity (FR-024) and that too-common words are
  ignored (FR-030, owner's examples "del", "la", "el", "en"). **Confirmed by the owner on 2026-12-04:** the
  stop-word list (Spanish only): articles `el la los las lo un una unos unas`; prepositions and contractions `a al de
  del en con por para sin sobre entre hacia desde hasta`; conjunctions `y e o u ni que`; compared after
  folding case and accents; only the query is filtered (the index keeps every word, so no re-index); a
  query made only of stop words is searched as usual (so typing "el" still finds "El Lago Negro"); the list
  is a constant of `features/search`, not configurable in this spec (configuring it, or turning the
  feature off, is recorded as a future improvement in roadmap §5).
- **NPCs found by their locations (amendment at the owner's request, 2026-12-04):** the owner decided that a
  game master may search an NPC by its name plus a location (FR-031), that locations containing the frequented
  one count, and that these matches stay out of the name group. Agent-introduced details, confirmed by the owner
  on 2026-12-04: the NPC's search
  document gains a field `locations` holding the names and disambiguators of every frequented location and of
  all their containing locations, each once; it is never secret; it is rebuilt inside the transaction of the
  write that changes it (FR-026), through ports wired in the composition root; the web names the field
  "Ubicaciones" (T13). The owner accepted that this narrows the out-of-scope "indirect results" of US-019 only
  for this case.
- T09 link details, confirmed by the owner on 2026-12-04: removing a frequents link always answers `204`, even
  for unknown ids; adding one, or reading links of an unknown NPC or location, answers `404`; `includeContained`
  accepts only `true`/`false` (else `400`); the relative path of the asked-for location itself is empty; creating
  an NPC from a location validates the NPC first; "NPCs of a location" sorts by name, disambiguator and path,
  "locations an NPC frequents" by name; only the `GameMasterOnly` and `Party` visibilities are stored for now.
- T11 web details, confirmed by the owner on 2026-12-04: list column on the left with "Nuevo PNJ" and the sheet
  on its right (empty text "Elige un PNJ de la lista…"); creating asks only the name in a dialog and then opens
  the new sheet; a custom roles input that keeps suggesting roles the NPC already has (`Enter` adds, `Backspace`
  on empty removes the last one, no repeats); Spanish texts in the `npcs` group of the catalog.
- **Saving sheets (owner's decision, 2026-12-04):** inside a campaign the sheets save automatically, because
  during play the game master needs lightness and few extra steps; creating, and editing a campaign from the
  home page, keep an explicit button (FR-027). Agent-introduced details, **confirmed by the owner on
  2026-12-04**: a text field
  saves when it loses focus or on `Enter` in a one-line field, only if its value changed; `Escape` restores the
  last saved value; roles, type tags and the "Inside" selector save as soon as they change; a short, unobtrusive
  "Guardado" mark shows on success; on failure the value typed stays in the field with the message next to it;
  renaming into a duplicate name opens the duplicate-name dialog, and cancelling it restores the saved name.
  Rework details of T11, **confirmed by the owner on 2026-12-04**: the "Guardado" mark shows for 2.5 s; a
  successful save clears every field error of the sheet; a failed roles save keeps the roles shown.
- T14 details, confirmed by the owner on 2026-12-04: renaming or moving a location reindexes the NPCs that
  frequent it (or a location inside it) even when only the case changes; an NPC that frequents no location has
  no `locations` field in its search document; the `locations` text joins the entries ("Name Disambiguator") with
  ", " (internal search text, not an input; a comma inside a name only shows in the result fragment).
- **Adding frequented locations (owner's decision, 2026-12-04):** on the NPC sheet the game master adds
  locations one at a time: an "Añadir ubicación" button shows a single field to choose one location; there is
  no list of locations separated by commas, because location names may contain commas. Agent-introduced detail,
  **confirmed by the owner on 2026-12-04**: the field is a searchable selector of existing locations, like "Inside", and choosing
  one saves it at once (FR-027); creating a new location from that field is not part of this spec.
- T12 web details, **confirmed by the owner on 2026-12-04** after trying the app: location tree column on the
  left ("Nueva ubicación", a root drop area) with the sheet on its right; every node starts folded and opening a
  location unfolds its ancestors; keyboard Up/Down/Home/End move, Right unfolds or goes to the first child, Left
  folds or goes to the parent, Enter/Space open the sheet; clicking a row opens the sheet, the chevron only toggles;
  dropping opens the moved location's sheet, dropping where it is sends nothing, and a cycle shows the server's
  message in a closable alert above the tree; the sheet shows "Ruta: A › B", "Dentro de" can be cleared (moves to
  the root), a "Contiene" list with "Nueva ubicación dentro"; NPCs of a location with "Incluir las ubicaciones
  contenidas" ("en <relative path>"); "Crear PNJ aquí" asks the name and, on a repeated name, a "Distintivo" in
  the same dialog; on the NPC sheet the "Añadir ubicación" button turns into the selector plus "Cancelar", the
  selector omits frequented locations, each frequented location links to it with its path and has a "×" remove
  button; the duplicate-name dialog and types input of `locations` copy the NPC ones (features never import
  each other).
- T13 search details, **confirmed by the owner on 2026-12-04** after trying the app: overlay "Buscar" with
  "Sin resultados." / "No se pudo buscar."; type badges "PNJ" / "Ubicación"; names as "Name (disambiguator)";
  fuzzy results marked "(aproximado)"; field labels "Nombre", "Distintivo", "Descripción", "Motivaciones",
  "Etiquetas" (roles and types), "Ubicaciones"; fragment line "<field>: <fragment>" with highlights, none for the
  name group; 150 ms debounce, blank text sends nothing; first result active, Up/Down wrap, Enter or click opens
  the sheet and closes, Escape closes; Ctrl/Cmd+K works while typing in a field; the top bar box opens it on
  click, Enter or Space; each opening starts empty and closing returns the focus.
- Review fix, wording **confirmed by the owner on 2026-12-04**: the `location-cycle` message (FR-019) reads
  "Una ubicación no puede estar dentro de sí misma ni de una de las ubicaciones que contiene."

## 9. Open questions

- None.

## 10. Changelog

- 2026-12-04 — created (draft) from the owner's answers to doc 22 (and doc 21 S05)
- 2026-12-04 — approved by the owner, including the §8 assumptions marked **New**
- 2026-12-04 — amended at the owner's request: approximate (fuzzy) search, FR-029 and US-019 criterion 9;
  T03 contract details confirmed (§8). Also at the owner's request, outside this spec's scope, a fix of the
  `build-logic` TestKit tests (catalog copied into the sample projects; commit `ea5abdf`)
- 2026-12-04 — fuzzy search thresholds of §8 confirmed by the owner
- 2026-12-04 — T05 contract details of §8 confirmed by the owner
- 2026-12-04 — T06 search details of §8 confirmed by the owner; amended at the owner's request: searched words
  may match in different fields (FR-024) and common words are ignored (FR-030, US-019 criteria 10 and 11)
- 2026-12-04 — stop-word list and rules of §8 confirmed by the owner; configuring them recorded in roadmap §5
- 2026-12-04 — T07 location details of §8 confirmed by the owner
- 2026-12-04 — T08 NPC details and the search ranking details of §8 confirmed by the owner
- 2026-12-04 — amended at the owner's request: NPCs found by the locations they frequent (FR-031, FR-026,
  US-019 criterion 12); new task T14
- 2026-12-04 — details of the FR-031 amendment (§8) confirmed by the owner
- 2026-12-04 — owner's decision: sheets save automatically, creation keeps an explicit button (FR-027)
- 2026-12-04 — T09 link details and T11 web details of §8 confirmed by the owner
- 2026-12-04 — automatic saving details of §8 confirmed by the owner
- 2026-12-04 — T11 rework and T14 details of §8 confirmed; owner's decision: frequented locations are added one
  at a time from an "Añadir ubicación" button
- 2026-12-04 — T14 search text separator and the "Añadir ubicación" selector detail of §8 confirmed by the owner
- 2026-12-04 — T12 and T13 web details of §8 confirmed by the owner after trying the app
- 2026-12-04 — wording of the location-cycle message (review fix) confirmed by the owner
- 2026-12-04 — implemented: PR #8 merged into `main` as `9bf7ea3` (tag `cp/004-campaigns-npcs-locations/merged`);
  CI run 47390513352 on `main` passed. Stories US-001, US-005, US-008 and US-009 are done; US-019 stays
  `in-spec` (partial here, §3)
