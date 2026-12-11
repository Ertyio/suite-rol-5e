---
id: "005"
slug: world-entities
status: implemented      # draft | approved | in-progress | implemented | superseded
stories: [US-004, US-006, US-007, US-010, US-011, US-019]
adrs: [ADR-0002, ADR-0007, ADR-0009, ADR-0010, ADR-0015]
branch: spec/005-world-entities
owner_session: m1a
approved_by: owner (2026-12-05) # human approval is required before status: approved
---

# Spec 005 — World entities: player characters, organizations, NPC dimensions and secret parts

## 1. Problem

After spec 004 the world holds only NPCs and locations. The game master cannot yet:

- record the player characters, active or not (US-004);
- say how an NPC stands towards the group and whether it is alive (US-006), or how it feels about each
  PC (US-007);
- record the organizations that cross the location hierarchy (US-010);
- keep a secret part apart from the description (US-011).

Search still lacks the type filter, matches in secret parts and its performance target (US-019-3, -6, -8).
This slice also withdraws `Visibility`, as ADR-0015 decided.

Decisions taken by the owner for this spec: doc 24, Q01-Q11 (2026-12-04 and 2026-12-05).

## 2. Scope

- **Player characters** (US-004):
  - a "PJs" section with the active PCs first and the inactive ones in a folded group;
  - a sheet with name, player, short description and free-text bonds;
  - an "Activo" checkbox that moves a PC between the groups without deleting anything;
  - the PC's relations in **tabs by type** ("PNJs" with the NPC attitudes towards it, read-only;
    "Organizaciones"), one collapsible per relation, so the sheet does not overflow (owner's decision,
    2026-12-05);
  - a default tab **"Destacadas"** with the relations the game master freely marks as highlighted, to see
    them at a glance during the session.

  The section and the sheet leave an empty slot for the portrait (doc 24 Q03).
- **NPC dimensions** (US-006): party stance and narrative status on the NPC sheet, badges in the NPC
  list and two combinable filters (Q06-A).
- **Attitudes** (US-007): an `ATTITUDE_TOWARDS` link (NPC → PC) with a value and a note, edited in the
  NPC sheet with a row per PC and shown read-only in the PC sheet (Q05-A).
- **Organizations** (US-010): an "Organizaciones" section; a sheet with name, short description and type
  tags (Q07-A).
  - Members (NPCs and PCs) are `MEMBER_OF` links; the locations where it operates are `OPERATES_IN`
    links. Both are edited from either side (Q08).
  - A location lists the organizations operating in it and, on request, those of its contained
    locations (Q08-B).
- **Secret part** (US-011) in NPCs, locations and organizations: last block of the sheet, folded every
  time, with no indicator of who knows it (Q10-A). PCs have no secret part (Q11-A).
- **Search** (US-019, partial, Q02-A):
  - PCs and organizations are searchable;
  - a filter by type (criterion 3);
  - matches in secret parts, shown with their fragment (criterion 6, Q10-A);
  - NPCs and PCs found by their organizations (Q09-A);
  - the 300 ms target with 2,000 entities (criterion 8).
- **No visibility** (ADR-0015): `Visibility` leaves `core/entity-graph` and `Link`; a new migration drops
  the two visibility columns of `link`.
- **Architecture:**
  - `core/entity-graph` gains `PC`, `ORGANIZATION` and the three link kinds; this spec may change it;
  - new modules `features/player-characters` and `features/organizations`, each with its `EntityDescriber`
    registered in `apps/api`;
  - their persistence in `adapters/persistence-sqlite` (migration 3), REST routes in `adapters/rest`.
- **Web:** side bar sections "PJs", "PNJs", "Ubicaciones", "Organizaciones", in that order; sheets, lists
  and creation dialogs work as in spec 004 FR-027.
- **Docs:** stories US-004, US-006, US-007, US-010 and US-011 go to `in-spec` (US-019 already is).

### Principles check (introduction.md, Niveles de valor)

| Question | Answer |
|----------|--------|
| Does it force classifying anything during the session? | no — every new field is optional |
| Does it pass knowledge on through group membership or a relation? | no — memberships and attitudes are links; no link is knowledge (ADR-0015), and a PC sheet never shows the secret parts of its organizations |
| Does it rewrite anything already communicated to a character? | no — nothing is communicated in this spec |
| Does it need AI to be useful? | no |
| Does it expose the game master's current sheets to a player? | no — only the game master uses the app in M1 |
| Does it make anyone write the same thing twice? | no — a membership or an attitude is stored once and shown on both sheets |

### API shape

Paths follow ADR-0009 §7. Payload details are fixed in the plan and the generated OpenAPI.

| Method and path (under `/api/campaigns/{campaignId}`) | Purpose | FR |
|-------------------------------------------------------|---------|----|
| `GET` · `POST /player-characters` · `GET` · `PATCH …/player-characters/{pcId}` | PCs (with `active`) | FR-001-FR-005 |
| `PUT` · `DELETE …/player-characters/{pcId}/highlights/{linkId}` | Highlight a relation of a PC (the PC's attitudes and organizations say which are highlighted) | FR-025 |
| `GET` · `POST /organizations` · `GET` · `PATCH …/organizations/{organizationId}` | Organizations | FR-012, FR-013 |
| `GET /organization-types?prefix=` | Type tag suggestions | FR-012 |
| `PATCH …/npcs/{npcId}` · `GET /npcs?partyStance=&narrativeStatus=` | Stance, status and secret part · filtered list | FR-007-FR-009, FR-017 |
| `PATCH …/locations/{locationId}` | Secret part | FR-017 |
| `PUT` · `DELETE …/npcs/{npcId}/attitudes/{pcId}` · `GET …/npcs/{npcId}/attitudes` · `GET …/player-characters/{pcId}/attitudes` | Attitudes | FR-010, FR-011, FR-004 |
| `PUT` · `DELETE …/organizations/{organizationId}/members/{memberId}` · `GET …/organizations/{organizationId}/members` · `GET …/npcs/{npcId}/organizations` · `GET …/player-characters/{pcId}/organizations` | Memberships | FR-014 |
| `PUT` · `DELETE …/organizations/{organizationId}/locations/{locationId}` · `GET …/organizations/{organizationId}/locations` · `GET …/locations/{locationId}/organizations?includeContained=` | Where it operates | FR-015 |
| `GET /search?q=&type=` | Direct search with a type filter | FR-019-FR-023 |
| `GET /campaigns/{campaignId}` (outside the campaign prefix) | Content counts also of PCs and organizations | FR-026 |

## 3. Out of scope

- Deleting PCs or organizations: US-021, spec 4.
- Portraits (US-004-4 shows only an empty slot): US-016, spec 6. `@` mentions in the secret part
  (US-011-4): spec 4. Texts stay plain text with line breaks.
- Common knowledge: blocks of organizations and locations, the offer to assign a block when a PC joins
  an organization, and the PC's "Conocimiento común" tab (US-027, spec 3). Nothing here prepares them.
- The "Solo el DM" / "Conocido por …" indicator of a secret part: revelations, US-030 (M1b).
- A secret part in PCs (doc 24 Q11-A).
- Ranks within an organization; relations between organizations or between NPCs (free relations, US-018).
- History of stance, status and attitude changes (F26, M1b); custom stance or status values.
- The contextual navigation panel (US-020, spec 5); information items (spec 4).
- Creating a new entity from a selector; remembering list or search filters.
- Participants of a session and any grouping of PCs (M1b).
- Tabs and highlighted relations on the sheets of NPCs, locations or organizations; reordering the
  highlighted relations by hand; highlights tied to one session (session preparation, F17, M1b).

## 4. Functional requirements

**Rules carried over from spec 004.** These apply to PCs and organizations exactly as to NPCs and
locations:

- the "same name" comparison;
- the length limits: name 1-120 characters, disambiguator 1-60, tag 1-40, description ≤ 10,000;
- validation answering `400` (spec 004 FR-002);
- the duplicate-name rule and its disambiguator (FR-013, FR-014);
- campaign isolation (FR-009);
- automatic saving of sheets and explicit creation dialogs (FR-027).

New limits: player ≤ 120 characters; PC bonds and every secret part ≤ 10,000; attitude note ≤ 500.

### Player characters (US-004)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-001 | When the game master creates a PC with only a name, the system shall save it as active; player, short description and bonds shall be optional and editable later. | US-004-1, -2 |
| FR-002 | The "PJs" section shall list the active PCs first (name, disambiguator, player and an empty portrait slot), ordered alphabetically ignoring case and accents, and below them a folded group "Inactivos" with the inactive PCs in the same order. | US-004-4 (Q04) |
| FR-003 | When the game master unchecks "Activo" on a PC's sheet, the PC shall move to the "Inactivos" group and keep its sheet, its attitudes and its memberships; checking it again shall move it back to the active PCs. | US-004-5, -6; US-007-5 |
| FR-004 | A PC's sheet shall show, read-only, the attitudes of NPCs towards it (NPC with a link to its sheet, value and note), ordered by NPC name, and the organizations it belongs to, laid out as FR-024 says. | US-004-3, US-007-2, US-010-5 |
| FR-005 | Wherever PCs are offered for choice (attitude rows, "Añadir miembro") or listed outside the "PJs" section (members of an organization, search results), active PCs shall come first and inactive PCs shall be marked "Inactivo". | Q04 |
| FR-024 | A PC's sheet shall keep its header always visible: name, disambiguator, "Activo" and the portrait slot. Below it, the sheet shall have the tabs "Destacadas", "Ficha" (player, short description, bonds), "PNJs" (attitudes, FR-004) and "Organizaciones" (memberships, with "Añadir organización", FR-014), each relation tab showing its count. In "PNJs" and "Organizaciones" each relation is a collapsible, folded by default. Its header shows the NPC and the attitude value, or the organization and its type tags; its body shows the note, or the organization's short description, and a link to the sheet. The body never shows a secret part. | US-004-3, US-010-5 (owner, 2026-12-05) |
| FR-025 | When the game master marks a relation of a PC as highlighted (a star in its collapsible header, in any tab), the system shall store the highlight for that PC. The "Destacadas" tab shall show the highlighted relations of every type, unfolded, and unmarking one shall remove it. A PC's sheet shall open on "Destacadas", except right after creating the PC, when it opens on "Ficha". With no highlighted relation, "Destacadas" shall explain how to highlight one. When a relation disappears (attitude set back to "Sin indicar", membership removed), its highlight shall disappear with it. | US-004-7, -8 (owner, 2026-12-05) |

### NPC dimensions (US-006)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-006 | A new NPC shall have no party stance and no narrative status. | US-006-1 |
| FR-007 | When the game master sets an NPC's party stance (Desconocido, Aliado, Acompañante, Ex-acompañante, Enemigo) or narrative status (Vivo, Herido, Desaparecido, Muerto), or sets either back to "Sin indicar", the system shall save it and the NPC's sheet shall show it. | US-006-2, -3, -5 |
| FR-008 | Each row of the NPC list shall show a short badge for the party stance and one for the narrative status when they are set, and nothing for an unset value. | US-006-2, -3 (Q06-A) |
| FR-009 | Above the NPC list, the web shall offer two combinable filters, party stance and narrative status, each with "Todos", "Sin indicar" and every value; the list shall show only the NPCs that match both. The filters are not remembered when the section is left. | US-006-4 (Q06-A) |

### Attitudes (US-007)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-010 | When the game master sets an NPC's attitude towards a PC (Confía, Neutral, Desconfía, Hostil) with an optional note, the system shall store one `ATTITUDE_TOWARDS` link (NPC → PC) with the value and the note in `features/links`. Setting it again shall replace the value and the note, so there is at most one attitude per NPC and PC. Setting it back to "Sin indicar" shall delete the link and its note. A note without a value shall not be saved. | US-007-1, -3, -4 |
| FR-011 | An NPC's sheet shall have a block "Actitud hacia los PJs" with one row per PC: a value selector ("Sin indicar" and the four values) and a note. Rows of active PCs come first; rows of inactive PCs follow, marked "Inactivo" and also editable. A PC without an attitude shows "Sin indicar" and appears as nothing on its own sheet. When the row has a note, choosing "Sin indicar" shall first ask for confirmation ("se borrarán la actitud y su nota"); cancelling keeps the value and the note. Without a note it asks nothing. | US-007-1, -3, -5 (Q05-A); confirmation: owner, 2026-12-05 |

### Organizations (US-010)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-012 | When the game master creates an organization with only a name, the system shall save it; short description and type tags shall be optional and editable later. Type tags shall follow the rules and suggestions of NPC roles (spec 004 FR-011, FR-012). The "Organizaciones" section shall list the organizations alphabetically ignoring case and accents. | US-010-1, -7 (Q07-A) |
| FR-013 | An organization's sheet shall show its members (NPCs, then PCs with the active ones first, each group by name) and the locations where it operates (with their path). | US-010-2, -3, -5 |
| FR-014 | When the game master adds an NPC or a PC as a member, from the organization's sheet ("Añadir miembro") or from the NPC's or PC's sheet ("Añadir organización"), the system shall store one `MEMBER_OF` link (member → organization). Adding it again shall not duplicate it, and removing it from either side shall delete it. Both sheets shall show the change. | US-010-2, -4, -5, -6 |
| FR-015 | When the game master adds a location where an organization operates, from the organization's sheet ("Añadir ubicación") or from the location's sheet ("Añadir organización"), the system shall store one `OPERATES_IN` link (organization → location), with the same rules as FR-014. A location's sheet shall list the organizations operating directly in it. On request ("Incluir las ubicaciones contenidas") it shall also list those operating in every location below it, each with the path of its location relative to the open one, once per location. | US-010-3 (Q08-B) |
| FR-016 | The "Añadir …" controls of FR-014 and FR-015 shall be the searchable selector of spec 004 ("Añadir ubicación"): it omits the entities already linked, and choosing one saves it at once. Each linked entity shall link to its sheet and have a "×" button that removes the link. | Q08 |
| FR-027 | Every "Añadir …" selector of FR-014, FR-015 and spec 004 FR-022 (frequented locations) shall also offer, for the typed text, "Crear <tipo> «texto»": "Crear PNJ" and "Crear PJ" in "Añadir miembro", "Crear organización" in "Añadir organización", "Crear ubicación" in "Añadir ubicación". Choosing it opens that type's creation dialog with the name filled in, with the duplicate-name flow of spec 004 FR-013 and FR-014; saving creates the entity and links it at once, and the game master stays on the current sheet. | Owner's manual test, 2026-12-05 |

### Secret part (US-011)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-017 | NPCs, locations and organizations shall have an optional secret part, stored apart from the description and saved like the other texts of the sheet. | US-011-1 |
| FR-018 | A sheet shall show the secret part as its last block, titled "Parte secreta", with its own background and border and a lock icon. The block shall be folded every time the sheet is opened and unfold only with an explicit action. It shall not say who knows it. | US-011-2, -3 (Q10-A) |

### Search (US-019, partial)

| ID | Requirement (EARS) | Story |
|----|--------------------|-------|
| FR-019 | When the game master searches, the system shall also return PCs (matching name, disambiguator, player, description and bonds) and organizations (matching name, disambiguator, description and type tags), with the rules of spec 004 FR-024, FR-029 and FR-030. Each result shall show the type badge "PNJ", "PJ", "Ubicación" or "Organización". | US-019-1 |
| FR-020 | The system shall index the secret part of NPCs, locations and organizations. A match there shall never count as a name match; the result shall name the field "Parte secreta" and show its fragment in the secret style of FR-018. | US-019-6 (Q10-A) |
| FR-021 | When the game master filters the search by one or more types (`type`: `NPC`, `PC`, `LOCATION`, `ORGANIZATION`), the system shall return only results of those types, applying the 50-result limit after the filter. The search overlay shall offer the buttons "Todos / PNJ / PJ / Ubicación / Organización", and the chosen filter shall stay while the overlay is open. | US-019-3 |
| FR-022 | When the game master searches for an NPC or a PC, the system shall also match the searched words against the names and disambiguators of the organizations it belongs to ("elira gremio" finds the Elira who is a member of the Gremio de la Marea). Such matches are not name matches: the result goes after the name matches and names the field "Organizaciones". | Q09-A |
| FR-023 | Every create or update of a PC, an organization, or a secret part, and every write that changes what FR-022 indexes (adding or removing a membership, renaming an organization or changing its disambiguator), shall update the affected search documents in the same transaction as the write. | ADR-0010 |

### Campaign deletion (US-001, spec 004 FR-008)

| ID | Requirement | Source |
|----|-------------|--------|
| FR-026 | A campaign's content counts (spec 004 FR-007, FR-008) shall also include its PCs, active and inactive, and its organizations: the API returns them with the NPC and location counts, and the delete dialog shows the four counts in the order PCs, NPCs, locations, organizations. | US-001-5 (owner, 2026-12-05) |

## 5. Non-functional requirements

| ID | Requirement (measurable) |
|----|--------------------------|
| NFR-001 | Module layout of ADR-0002/0009/0010 and `modules.md` §5: no feature imports another; cross-feature needs go through ports declared by the consumer and wired in `apps/api`; only `adapters/persistence-sqlite` knows SQL; architecture tests cover the new modules. |
| NFR-002 | `core/entity-graph` contains only types and ports: `EntityType` {`NPC`, `LOCATION`, `PC`, `ORGANIZATION`}, `LinkKind` {`FREQUENTS` (NPC → location), `MEMBER_OF` (NPC or PC → organization), `OPERATES_IN` (organization → location), `ATTITUDE_TOWARDS` (NPC → PC)} with their admitted source and target types, `EntityRef`, `EntityDescriber`, `TransactionRunner`. It no longer contains `Visibility`, and `Link` has no visibility (ADR-0015). `player-characters` and `organizations` implement `EntityDescriber`, registered in `apps/api`. |
| NFR-003 | Schema changes are a new migration `3.sqm`; `1.sqm` and `2.sqm` are unchanged. It drops the `visibility` and `visibility_characters` columns of `link`. A test opens a version-2 database holding NPCs, locations and `FREQUENTS` links, and checks that after migrating they are all still there. |
| NFR-004 | With a campaign of 2,000 entities (500 of each type, with links), every query of a fixed set (exact, prefix, several words, approximate, filtered by type, matching a secret part) answers in under 300 ms. Time is measured on the server, from request to response, as the median of 10 runs after a warm-up, in an automated test. **Amended (owner, 2026-12-11, process audit P9): every 300 ms limit of this row is 500 ms; the other limits and the 3× rule on CI do not change.** |
| NFR-005 | Ids are UUIDv7 generated in the domain. Errors are Problem Details (RFC 9457) with the problem types of spec 004. OpenAPI is regenerated from code, the web client is generated from it, and the drift checks pass. |
| NFR-006 | Everything is usable with the keyboard only: the selectors, the NPC list filters, the search type filter, and folding the secret part and the "Inactivos" group. |
| NFR-007 | Works offline (ADR-0004). Every new dependency and its licence is named in the task reports and passes the licence check (ADR-0008). |
| NFR-008 | `scripts/test.sh all` and `scripts/test.sh e2e` pass locally and in CI. |

## 6. Acceptance

Executable scenarios (source of truth for "done"), Spanish Gherkin, tag `@spec-005`. `@api` scenarios run
in Cucumber-JVM and `@ui` scenarios in Playwright, with the rule of spec 004: every criterion as `@api`;
`@ui` only for what exists only in the interface, plus one short journey.

- `tests/acceptance/features/player-characters/player-characters.feature`
- `tests/acceptance/features/npcs/npc-dimensions.feature`
- `tests/acceptance/features/links/attitudes.feature`
- `tests/acceptance/features/organizations/organizations.feature`
- `tests/acceptance/features/links/memberships.feature` (members and "opera en")
- `tests/acceptance/features/secrets/secret-part.feature`
- `tests/acceptance/features/search/search.feature` (new scenarios)
- `tests/acceptance/features/journeys/connected-world.feature` (`@ui`, the M1a "sin mapas" journey grows)
- `tests/acceptance/features/campaigns/campaigns.feature` (new FR-026 scenarios)

| Requirement | Scenario(s) (titles may be refined when the `.feature` files are written) |
|-------------|------------------------------------------------------------------------------|
| FR-001 | "Crear un PJ solo con su nombre"; "Completar la ficha de un PJ"; "Un PJ con el mismo nombre que otro pide distintivo" |
| FR-002, FR-003 | "Los PJs activos van primero y los inactivos aparte"; "Marcar un PJ como inactivo conserva su ficha"; "Reactivar un PJ"; `@ui` "El grupo de inactivos aparece plegado" |
| FR-004, FR-011 | "Ver en el PJ la actitud de un PNJ" |
| FR-024 | `@ui` "Las relaciones del PJ se agrupan en pestañas plegables" |
| FR-025 | "Destacar una relación del PJ"; "Quitar el destacado"; "Al quitar la actitud desaparece su destacado"; `@ui` "La ficha del PJ se abre en Destacadas" |
| FR-005 | "Los PJs inactivos se marcan al elegir miembros" |
| FR-006, FR-007 | "Un PNJ nuevo no tiene relación ni estado"; "Indicar que un PNJ es aliado"; "Indicar que un PNJ ha muerto"; "Volver a dejar sin indicar" |
| FR-008, FR-009 | "Filtrar PNJs por relación con la party"; "Filtrar por relación y estado a la vez"; "Filtrar los PNJs sin estado"; `@ui` "Los distintivos de relación y estado se ven en el listado" |
| FR-011 | `@ui` "Sin indicar pide confirmación antes de borrar la nota"; `@ui` "Sin indicar no pide confirmación si no hay nota" |
| FR-010 | "Indicar que un PNJ desconfía de un PJ con una nota"; "Cambiar una actitud"; "Sin indicar borra la actitud y su nota"; "Una nota sin actitud no se guarda"; "La actitud hacia un PJ inactivo se conserva" |
| FR-012, FR-013 | "Crear una organización solo con su nombre"; "Sugerencias de tipos de organización"; "Organización con el mismo nombre" |
| FR-014 | "Añadir un PNJ como miembro"; "Añadir un PJ como miembro"; "Hacerse miembro desde la ficha del PNJ"; "Quitar un miembro" |
| FR-015 | "Indicar dónde opera una organización"; "Ver las organizaciones de las ubicaciones contenidas" |
| FR-016 | `@ui` "Añadir un miembro con el selector buscable" |
| FR-027 | `@ui` "Crear un miembro nuevo desde el selector"; "Crear una organización nueva desde la ficha de un PNJ"; "Crear una ubicación nueva donde opera la organización"; "Un nombre repetido al crear desde el selector pide distintivo" |
| FR-017, FR-018 | "Guardar la parte secreta aparte de la descripción"; `@ui` "La parte secreta se abre plegada cada vez" |
| FR-019 | "Encontrar un PJ por su jugador"; "Encontrar una organización por su tipo" |
| FR-020 | "Encontrar un texto que solo está en la parte secreta" |
| FR-021 | "Filtrar la búsqueda por ubicaciones"; "Filtrar por varios tipos"; `@ui` "El filtro de tipo se mantiene mientras la búsqueda está abierta" |
| FR-022, FR-023 | "Encontrar un PNJ por su organización"; "Tras quitar al miembro, ya no se encuentra por ella"; "Tras renombrar la organización, se encuentra por el nombre nuevo" |
| FR-026 | "La campaña cuenta también sus PJs y organizaciones"; `@ui` "El diálogo de eliminar muestra los PJs y las organizaciones" |
| Journey | `@ui` "Registrar a Kael, ver la desconfianza de Elira y encontrar al Gremio de la Marea" |
| NFR-001-NFR-003, NFR-005 | Architecture tests, unit tests, migration test, OpenAPI drift check |
| NFR-004 | Automated performance test of the search |
| NFR-006 | `@ui` scenarios driven by keyboard where they apply + review checklist; the owner's manual keyboard check moves to M5 (owner, 2026-12-05) |
| NFR-007, NFR-008 | Licence check, task reports, CI run of the branch |

## 7. Domain terms

- **Relación destacada** / `HighlightedRelation`: a relation of a PC that the game master marks to see it
  at a glance on the PC's sheet during the session. Added to the glossary.
- No other new terms: PJ activo / inactivo, relación con la party, estado narrativo, actitud hacia un PJ,
  organización and parte secreta are already in the glossary.

## 8. Agent-introduced assumptions

> The owner accepted the assumptions of doc 24 on 2026-12-05; they are repeated here. Items marked
> **New** were introduced while writing this spec; the owner confirmed them on 2026-12-05, and the
> "PC sheet" group, written after that review, with the approval of the spec on the same day.

- The duplicate-name rule and the disambiguator (spec 004 FR-013, FR-014) apply to PCs and organizations.
- Length limits are those of spec 004; the PC's bonds and every secret part take the description limit; an
  attitude note at most 500 characters.
- PCs (within the active and inactive groups) and organizations are ordered alphabetically ignoring case and
  accents.
- Search fields: a PC by name, disambiguator, player, description and bonds; an organization by name,
  disambiguator, description and type tags; the secret part of NPCs, locations and organizations. Type
  badges "PJ" and "Organización"; type filter as buttons "Todos / PNJ / PJ / Ubicación / Organización",
  kept while the overlay is open.
- An inactive PC appears in search and in the member and attitude lists, marked "Inactivo".
- The 300 ms target is measured on the server, from request to response, with 2,000 generated entities in
  an automated test, not in the browser.
- The PC sheet lists the NPC attitudes towards it and its organizations; the NPC sheet its organizations;
  the location sheet the organizations operating in it.
- ~~The PC sheet is a single page, like the NPC sheet.~~ Replaced by the owner's decision of 2026-12-05:
  tabs by relation type and a "Destacadas" tab (FR-024, FR-025). The knowledge tabs come with spec 3 and
  M1b; the organization and location sheets keep no slot for common knowledge.
- The migration that drops the visibility columns is new and loses nothing (they only held the default);
  the API never exposed them, so the OpenAPI contract does not change because of it.
- Principles check: "no" to the six questions (§2).
- "Organizaciones" goes after "Ubicaciones" in the side bar; "PJs" before "PNJs".
- Deleting PCs and organizations stays out (US-021, spec 4).
- The M1a "sin mapas" journey grows with a PC, an attitude and an organization.
- **New:** player and PC names take the spec 004 name limit, 120 characters. Doc 24 said 100 by
  mistake; the owner accepted "the same limits as spec 004".
- **New:** API values `UNKNOWN`, `ALLY`, `COMPANION`, `FORMER_COMPANION`, `ENEMY` (party stance);
  `ALIVE`, `WOUNDED`, `MISSING`, `DEAD` (narrative status); `TRUSTS`, `NEUTRAL`, `DISTRUSTS`, `HOSTILE`
  (attitude). Filters use `NONE` for "Sin indicar". The Spanish labels are those of FR-007 and FR-010.
- **New:** the attitude block has a row for every PC (actives first, then inactives marked "Inactivo"),
  so an attitude towards an inactive PC can also be set (doc 24 Q04 and Q05).
- **New:** an organization's members are ordered NPCs first and then PCs (active ones first, FR-005), each
  group by name; on a PC's sheet
  the NPC attitudes are ordered by NPC name.
- **New:** "organizations of contained locations" follows spec 004 FR-023: every level below, with the
  relative path; an organization operating in several of them appears once per location.
- **New:** a match in a secret part is never a name match, even if the secret part contains the name.
- **New:** the performance campaign has 500 entities of each type, with frequents, membership, "opera
  en" and attitude links; each query of the fixed set must meet the target (median of 10 runs after a
  warm-up).
- **New:** the attitude's value and note live in `link` (new attribute columns of migration 3), as
  ADR-0009 §2 foresees ("atributos según el tipo").
- **New (PC sheet, owner's decision of 2026-12-05):**
  - the header stays visible and the PC's own fields go to a "Ficha" tab;
  - after creating a PC the sheet opens on "Ficha", to fill it in;
  - relation tabs show their count ("PNJs (3)");
  - highlighted relations are unfolded in "Destacadas" and ordered by type, then by name;
  - a highlight belongs to the PC's sheet: an inactive PC keeps its highlights, and the NPC or the
    organization at the other end is not marked;
  - the tabs of spec 005 are "Destacadas", "Ficha", "PNJs" and "Organizaciones". Later specs add theirs
    (free relations, spec 5; common knowledge, spec 3; diary, M1b), and their relations can also be
    highlighted when the owner decides so.
- **New (FR-026, confirmed by the owner on 2026-12-05):** inactive PCs are counted with the active ones, in a
  single "PJs" count; the API adds the fields `contents.pcs` and `contents.organizations`; the dialog
  shows a zero count the same way spec 004 shows it for NPCs and locations.
- **Build assumptions of T01-T04 (from the task reports; confirmed by the owner on 2026-12-05):**
  - API:
    - in a `PATCH`, JSON `null` clears the secret part, the party stance and the narrative status;
    - creating an NPC or a location does not take the new fields; they are set later with `PATCH` (FR-006);
    - an invalid enum value (body or filter) or a non-boolean `active` answers `400 validation-failed` with no
      field errors;
    - an attitude with a note but no value answers `400`; a 501-character note answers `too-long` on `note`;
    - highlighting another PC's link, or naming an unknown PC, organization or member, answers `404 not-found`;
    - re-adding a removed membership or attitude does not bring its highlight back;
    - the API lists PCs alphabetically, active and inactive mixed; the web groups them;
    - search `matchedField` values: `player`, `bonds`, `description`, `tags`, `secret`, `organizations`.
  - Internal:
    - one partial unique index per link kind, plus an index on `source_id`;
    - the duplicate-name rule is copied in each feature, not shared;
    - the "version 2 database" of NFR-003 is the schema after `1.sqm` and `2.sqm`.
  - Scenarios:
    - T02 added scenarios beyond the §6 table (limits, `404`s, ownership of highlights, the PC sheet opening on
      "Ficha" after creation);
    - "Marcar un PJ como inactivo conserva su ficha" is implemented by T05, as it needs attitudes and memberships.
- **Build assumptions of T05 (confirmed by the owner on 2026-12-05):**
  - removing a highlight answers `404` only when the link exists and the PC is not one of its ends; a link that
    no longer exists answers `204`;
  - an attitude `PUT` without `value` answers `400` on field `value`; an unknown value answers `400` without fields;
  - changing an attitude keeps its link, so its highlight stays;
  - an NPC's attitudes list active PCs first, then inactive ones.
- **Build assumptions of T06, seen by the game master (confirmed by the owner on 2026-12-05):**
  - NPC list filters "Relación con la party" and "Estado"; with no match, "Ningún PNJ coincide con los filtros.";
  - NPC sheet selectors "Relación con la party" and "Estado narrativo" (native selects);
  - each attitude row shows the PC name, the "Inactivo" mark when it applies, a value select and a "Nota" field
    (500 characters);
  - the note is saved on leaving the field or on Enter; a note typed without a value stays on screen and is sent
    when a value is chosen; "Sin indicar" clears it;
  - the secret part is a grape-coloured block with a lock icon (inline SVG) and a "Parte secreta" header that
    folds and unfolds it; its text area is shown only when unfolded;
  - search type buttons "Todos / PNJ / PJ / Ubicación / Organización", one at a time; secret fragments show the
    lock and the block colours;
  - until T07, PC and organization results are listed but do not open.
- **Build assumptions of T07, seen by the game master (confirmed by the owner on 2026-12-05):**
  - a campaign still opens on "PNJs";
  - the "Inactivos (n)" group unfolds by itself when the open PC is inactive;
  - the wording of the empty "Destacadas" tab is the agent's; highlights are ordered attitudes, then organizations;
  - relation items show the star; the "×" appears only on organizations (attitudes are changed on the NPC sheet);
  - the organization sheet order is name, disambiguator, description, "Tipos", "Miembros", "Opera en", secret part;
  - the delete dialog always shows the four counts.
- **Owner's manual test of 2026-12-05** (`docs/initial-drafts/27-spec-005-manual-tests.md`, gitignored):
  - FR-027 (create from the selectors) and the confirmation of FR-011 are added to this spec (task T08);
  - several notes per attitude go to a new story, US-033 (milestone to be decided), out of this spec;
  - the manual check of keyboard-only use moves to M5; NFR-006 and its automated keyboard scenarios stay.
- **New (FR-027 and FR-011 confirmation, confirmed by the owner on 2026-12-05):**
  - a location created from a selector is created at the root of the location tree;
  - the create entries appear only when there is typed text, after the matching entities;
  - "Añadir miembro" offers both "Crear PNJ" and "Crear PJ";
  - the confirmation is a small dialog with "Cancelar" and "Borrar"; cancelling restores the previous value.
- **Build assumptions of T08, seen by the game master (confirmed by the owner on 2026-12-05):**
  - the confirmation is titled "¿Borrar la actitud hacia {nombre}?", says "Al dejarla «Sin indicar» se borrarán la
    actitud y su nota." and starts with the focus on "Cancelar";
  - it also appears for a note typed but not saved yet;
  - in the duplicate-name dialog opened from a selector, "Abrir" links the existing entity instead of opening it.

## 9. Open questions

- None.

## 10. Changelog

- 2026-12-05 — created (draft) from the owner's answers to doc 24 (Q01-Q11 and its assumptions)
- 2026-12-05 — owner's review: the rest of the spec and its assumptions (also those marked **New**) are
  right; the PC sheet groups its relations in tabs with collapsibles and a default "Destacadas" tab
  (FR-024, FR-025, US-004 criteria 7 and 8)
- 2026-12-05 — approved by the owner, including the "PC sheet" assumptions of §8
- 2026-12-05 — amended with the owner's approval (open question of the handoff, answer A): the campaign
  content counts and the delete dialog include PCs and organizations (FR-026, §6, §8); work in T03 (API) and
  T07 (dialog)
- 2026-12-05 — owner confirmed the FR-026 assumptions and the build assumptions of T01-T04 (§8)
- 2026-12-05 — owner confirmed the build assumptions of T05 (§8)
- 2026-12-05 — owner confirmed the build assumptions of T06 (§8)
- 2026-12-05 — owner's manual test: FR-027 added and FR-011 amended (confirmation before "Sin indicar" deletes a
  note), task T08; several notes per attitude to US-033; manual keyboard check to M5; T07 assumptions confirmed (§8)
- 2026-12-05 — owner confirmed the FR-027 assumptions and the build assumptions of T08 (§8)
- 2026-12-05 — merged into `main` (PR #11); status `implemented`
