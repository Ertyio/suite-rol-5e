---
id: "011"
slug: contextual-navigation
status: draft            # draft | approved | in-progress | implemented | superseded
stories: [US-020]
adrs: [ADR-0002, ADR-0007, ADR-0009, ADR-0010, ADR-0015]
branch: spec/011-contextual-navigation
owner_session: m1a-011
approved_by: null        # human approval is required before status: approved
---

# Spec 011 — Contextual navigation: every sheet's related items, grouped, and back without losing the place

## 1. Problem

The game master knows where to start: from Puerto Gris they want to reach Elira, the Gremio and what is known about
the port, and come back without losing their place (US-020). Today each sheet already lists its typed links in
sections, but the free relations of spec 009 are seen only in the "Relaciones" section, a location does not show the
PCs who know it, an information item does not show where it is mentioned, long groups are never cut, nothing says
which kind of link a group holds, and going back loses the PC's tab, the scroll and what was unfolded.

### Owner's decisions → requirements

| Source and answer (quoted) | FR(s) |
|----------------------------|-------|
| Doc 34, Q01: "Me inclino por la A más la opción B" — A: "Las secciones que ya existen **son** los grupos del panel […] No se mueve nada de sitio"; B (graphs) is M1d (doc 37 §5) | FR-001 |
| Doc 34, Q05: "La opción C" (the location gains "PJs que la conocen" and adding existing NPCs and PCs; the information item gains "Mencionada en") | FR-010, FR-011, FR-012 |
| Doc 34, M05: "Seguir recomendación" — "un solo selector 'Añadir…' con PNJs y PJs (y 'Crear PNJ aquí', que se mantiene) […] cada fila con '×'. Las filas de PJs **no** llevan el botón de conocimiento común" | FR-011 |
| Doc 34, Q06: "Seguir recomendación" — "los **5 primeros** y debajo 'Ver todos (23)' […] 'Ver menos'" | FR-003 |
| Doc 34, M06: "Confirmo todas" — "La sección global no se recorta"; "en el grupo compacto de la ficha, solo 'Pasada' o 'Futura'"; "Q09 […] incluye los filtros de la sección global" | FR-003, FR-005, FR-015 |
| Doc 34, Q07: "Seguir recomendación. Apuntarlo para revisar durante la revisión de M1a" — read-only empty groups hidden; editable empty groups "en una línea compacta: título y 'Añadir …'" | FR-004 |
| Doc 34, Q08: "Seguir recomendación" — "el título de cada grupo lleva un icono pequeño con su tipo (tooltip […] 'Relación del mundo', 'Relación libre', 'Referencia')" | FR-002 |
| Doc 34, Q09: "Seguir recomendación" — browser back/forward, Alt+←/→, mouse buttons and "dos botones ← → en la cabecera de la campaña"; restore "la posición de desplazamiento, la pestaña del PJ (pasa a la URL), los grupos desplegados con 'Ver todos' y las filas desplegadas" | FR-013, FR-014, FR-015 |
| Doc 34, M01: "Seguir recomendación" — "**solo lectura y compactas** […] 'Gestionar en Relaciones' abre la sección global **filtrada por esta entidad**" | FR-005 |
| Doc 34, M03: "Seguir recomendación" — "La pestaña 'Destacadas' del PJ las incluye si el PJ es uno de los extremos, en solo lectura" | FR-008 |
| Doc 34, M07: "Seguir recomendación" — the PC has the compact group "como pestaña 'Relaciones' con su contador" | FR-007 |
| Doc 39, R09: "Seguir recomendación" — "Solo libres […] 'Gestionar en Relaciones' lleva a la sección filtrada" | FR-005 |
| Doc 41, N01: "A compacta" — "leída desde la ficha […] Detrás, solo las marcas 'Pasada', 'Futura' y 'Borrador' […] Sin categorías ni descripción" | FR-005 |
| Doc 41, N02: "A línea + diálogo" — empty "Relaciones" stays in one line; "Añadir en Relaciones" opens the section filtered with "Nueva relación" open and "Desde" set | FR-004, FR-006 |
| Doc 41, N03: "A no en pestañas" — "Las pestañas no se recortan: la pestaña es el 'Ver todos'" | FR-003, FR-007 |
| Doc 41, N04: "A sí, en los dos grupos" — "Incluir contenidas" also lists the PCs who know contained locations | FR-010 |
| Doc 41, N05: "A siguen como campos" — Roles and "Dentro de": no icon, no cut | FR-001 |
| US-020 "Alcance" (owner, 2026-12-07): "las secciones actuales de cada ficha son sus grupos […] la reorganización visual es de la revisión de M1a" | FR-001 |

No two answers clash. Doc 41 N03-A also says "Sí se recortan los grupos de 'Destacadas'", but "Destacadas" is one
list without groups; see §8.

### DM walkthrough

1. **"Desde Puerto Gris llego a Elira y vuelvo"** (US-020-1, -2, -3, -4). The game master opens the sheet of Puerto
   Gris. They see "Contiene" with Faro, "PNJs que la frecuentan" with the first 5 of 7 NPCs and "Ver todos (7)",
   "PJs que la conocen" with Kael, "Organizaciones que operan" with Gremio, "Relaciones" with "rival de → Faro",
   "Información" with "Rumores del puerto" and, next to each group title, a small icon (hovering it says "Relación
   del mundo", "Relación libre" or "Referencia"). They press "Ver todos (7)", scroll down and click Elira, who is
   the sixth. Elira's sheet opens with its own groups. They press "←" in the campaign header: Puerto Gris is back
   with all 7 NPCs shown ("Ver menos") and the page at the same height. "→" opens Elira again.
2. **"Las relaciones de Elira"** (US-020-6, -7). On Elira's sheet, the "Relaciones" group shows, starred first,
   "★ hermana de → Varo", then "maestra de → Gremio" and "rival de → Kael · Pasada", and below "Gestionar en
   Relaciones". Clicking "Varo" opens Varo's sheet, where the same relation reads "hermano de → Elira". Back on
   Elira, "Gestionar en Relaciones" opens the "Relaciones" section filtered by Elira. On Kael's sheet, the tab
   "Relaciones (1)" shows "Elira → rival de · Pasada" (that relation has no inverse label), and "Destacadas" shows
   no free relation, because none of Kael's is starred.
3. **"Varo y Kael pasan a frecuentar Puerto Gris"** (US-020-8). On Puerto Gris, the game master presses "Añadir…"
   under "PNJs que la frecuentan", types "Va", picks "Varo (PNJ)": Varo appears in "PNJs que la frecuentan". They
   press "Añadir…" again and pick "Kael (PJ)": Kael appears in "PJs que la conocen", without a common knowledge
   button. On Varo's sheet, "Ubicaciones que frecuenta" now lists Puerto Gris; on Kael's, "Ubicaciones conocidas"
   too. "×" on Varo's row in Puerto Gris removes him, after a confirmation.
4. **"Faro no tiene relaciones todavía"** (US-020-5). The game master opens Faro, which has no NPC, no information
   and no mention. "PNJs que la frecuentan" is one line with "Añadir…" and "Crear PNJ aquí"; "Mencionada en" is not
   shown; "Relaciones" is one line with "Añadir en Relaciones". Pressing it opens the "Relaciones" section filtered
   by Faro, with "Nueva relación" open and "Desde" set to Faro.

## 2. Scope

- **Groups on every sheet of M1a** (NPC, PC, location, organization, information item, class or trade): the existing
  sections are the groups; each gets the type icon, the cut to 5 and the empty-group rule.
- **The read-only "Relaciones" group** on every sheet (a tab in the PC), with free relations only, and highlighted
  free relations in the PC's "Destacadas".
- **Gaps of "seen from both sides":** "PJs que la conocen" on the location, adding existing NPCs and PCs from the
  location, "Mencionada en" on the information item.
- **History:** back and forward buttons in the campaign header, and the same state when going back or forward.
- **Architecture:** read endpoints for what a sheet does not read yet (the PCs who know a location); writes use the
  existing endpoints; no change of the link model and no migration.
- **Docs:** US-020 goes to `done` when implemented; the glossary entry "Navegación contextual" is refined (§7).

### Principles check (introduction.md, Niveles de valor)

| Question | Answer |
|----------|--------|
| Does it force classifying anything during the session? | no — it only shows and links what is already recorded |
| Does it pass knowledge on through group membership or a relation? | no — showing a link gives no PC any knowledge; adding a PC to a location from its sheet has the effects it has from the PC's sheet (spec 008), no others |
| Does it rewrite anything already communicated to a character? | no |
| Does it need AI to be useful? | no |
| Does it expose the game master's current sheets to a player? | no — only the game master uses the app in M1 |
| Does it make anyone write the same thing twice? | no — each link is stored once and read from both sheets |

### API shape

Paths follow ADR-0009 §7. Payload details are fixed in the plan and the generated OpenAPI.

| Method and path (under `/api/campaigns/{campaignId}`) | Purpose | FR |
|-------------------------------------------------------|---------|----|
| `GET /locations/{locationId}/player-characters?includeContained=` (new) | PCs who know a location (or its contained locations) | FR-010 |
| `PUT`/`DELETE …/npcs/{npcId}/frequented-locations/{locationId}` · `PUT`/`DELETE …/player-characters/{pcId}/frequented-locations/{locationId}` (existing) | Add or remove NPCs and PCs from the location | FR-011 |
| `GET /relations?entityId=&kind=…` (spec 010, existing) | Free relations of one entity, for the group and "Destacadas" | FR-005, FR-007, FR-008 |
| `GET /entities/{entityId}/mentioned-in` (existing) | "Mencionada en" of an information item | FR-012 |

## 3. Out of scope

- Moving, merging or reorganising sheets and sections; a single "Añadir vínculo…" menu (revisión de M1a, owner note
  of doc 34 Q07).
- Graphs and perspectives (F22, M1d), and "Ver en el grafo" in the PC's tab.
- Participations in events and scenes (M1b); relations more than one hop away.
- Creating, editing, highlighting or deleting free relations on the sheets (US-018: the "Relaciones" section).
- Typed links in the sheets' "Relaciones" group, and categories or descriptions there (R09-A, N01-A).
- Any change of search (spec 010 already finds relations by the other end's name).
- Restoring open dialogs, the search overlay or unsaved text when going back; keeping the history after closing the
  app.
- The common knowledge button on the location's PC rows (M05-A); it stays on the PC and on the location's block.
- Cutting or icons in the "Relaciones" section, in the lists of each type (NPCs, locations…) and in fields (Roles,
  "Dentro de", N05-A).
- Export and import (`portability`).

## 4. Functional requirements

**Rules carried over from specs 004-010:** validation answers `400`, an unknown id `404`; campaign isolation; the
entity selector with type badges (spec 007); the existing sections, their actions and their order; the effects of
adding or removing a typed link (common knowledge of spec 008); the "Relaciones" section, its filters in the URL and
its dialog (specs 009 and 010).

### Groups (US-020-1, -4, -5, -6)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-001 | Every list of related items on a sheet shall be a **group**, with its kind of link (table below). Fields that hold a link (Roles, "Dentro de") and the common knowledge block are not groups. Groups keep their place on the sheet; the new ones go where FR-005, FR-010 and FR-012 say. | US-020-1 (Q01-A, N05-A) |
| FR-002 | The title of each group, and the label of each PC tab that holds one, shall carry a small icon of its kind, with a tooltip and an accessible name: "Relación del mundo", "Relación libre" or "Referencia". | US-020-6 (Q08-A) |
| FR-003 | A group with more than 5 items shall show its first 5, in the order it already has, and "Ver todos (n)" below them, where n is the total; pressing it shows all and the button becomes "Ver menos". The PC's tabs are not cut: each tab shows its whole group. | US-020-4 (Q06-A, N03-A) |
| FR-004 | A read-only group without items shall not be shown. An editable group without items shall be one line: its title and its add actions, without an empty-state text. "Relaciones" counts as editable (FR-006). | US-020-5 (Q07-A, N02-A) |

**Groups and their kinds:**

| Sheet | Group | Kind | Editable |
|-------|-------|------|----------|
| NPC | Ubicaciones que frecuenta · Organizaciones · Actitud hacia los PJs | Relación del mundo | yes |
| PC (tabs) | PNJs · Organizaciones · Ubicaciones conocidas | Relación del mundo | as today |
| Location | Contiene | Relación del mundo | as today |
| Location | PNJs que la frecuentan · PJs que la conocen · Organizaciones que operan | Relación del mundo | yes |
| Organization | Miembros · Ubicaciones | Relación del mundo | yes |
| Class or trade | PJs y PNJs que la tienen | Relación del mundo | as today |
| Every sheet (PC: tab) | Relaciones | Relación libre | yes (FR-006) |
| NPC, PC, location, organization | Información | Referencia | as today |
| Information item | Sobre | Referencia | yes |
| Every sheet (PC: tab) | Mencionada en | Referencia | no |

### The "Relaciones" group (US-020-1, -2, -7)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-005 | Every sheet shall have a read-only group "Relaciones" with the free relations of which the entity is an end, after its other groups of related items and before "Información" (where there is one). Each row reads from the sheet's entity, with the other end as a link to its sheet: from the source, "hermana de → **Varo**"; from the target, with an inverse label, "hermano de → **Elira**"; from the target without one, "**Elira** → hermana de". After the text, the marks "Pasada", "Futura" and "Borrador" when they apply; no categories, description, star button or typed chips. A highlighted relation shows a filled star before its text. Order: that of the section (spec 009 FR-010: highlighted first, then "Vigente" and "Sin indicar", "Futura", "Pasada"; the most recent change first within each). Below the group, "Gestionar en Relaciones" opens the "Relaciones" section filtered by the entity. | US-020-1, -6, -7 (M01-A, R09-A, N01-A) |
| FR-006 | When the entity has no free relation, "Relaciones" shall be one line with "Añadir en Relaciones", which opens the "Relaciones" section filtered by the entity, with "Nueva relación" open and "Desde" set to it. Closing the dialog leaves the section filtered. | US-020-5 (N02-A) |
| FR-007 | The PC's sheet shall have a tab "Relaciones (n)", after "PNJs", with the group of FR-005 uncut and "Gestionar en Relaciones"; n counts its free relations. With none, the tab shows only "Añadir en Relaciones" (FR-006). | US-020-7 (M07-A) |
| FR-008 | The PC's "Destacadas" shall also list, read-only and after attitudes and organizations, the highlighted free relations of which the PC is an end, in the form of FR-005. They are highlighted and unhighlighted only in the section. | US-020-7 (M03-A) |

### Gaps seen from both sides (US-020-1, -2, -8)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-009 | Every item of every group shall be a link that opens its sheet, which shows its own groups. | US-020-2 |
| FR-010 | The location's sheet shall have a group "PJs que la conocen", after "PNJs que la frecuentan", with the PCs who know it. The checkbox "Incluir las ubicaciones contenidas" applies to both groups: with it, PCs who know a contained location are listed too, with that location shown as for NPCs ("en Faro"). | US-020-1 (Q05-C, N04-A) |
| FR-011 | Under "PNJs que la frecuentan", next to "Crear PNJ aquí", "Añadir…" shall open one entity selector with NPCs and PCs, without those already linked to this location. Picking an NPC makes it frequent the location; picking a PC makes the PC know it, with the effects it has from the PC's sheet (spec 008). Each row of the location itself, in both groups, has "×", which removes that link after a confirmation that names it; rows of contained locations have none. PC rows have no common knowledge button. | US-020-8 (Q05-C, M05-A) |
| FR-012 | The information item's sheet shall have the group "Mencionada en", after "Sobre", as on the other sheets. | US-020-1 (Q05-C) |

### History and state (US-020-3)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-013 | Every sheet, every type's list and the "Relaciones" section shall have their own URL; the PC's open tab goes in the URL. | US-020-3 (Q09-A) |
| FR-014 | The campaign header shall have the buttons "Atrás" (←) and "Adelante" (→), which do what the browser's back and forward do, and are disabled when there is no page of the app to go to. The browser's buttons, the mouse's side buttons and Alt+← / Alt+→ do the same. | US-020-3 (Q09-A) |
| FR-015 | When the game master goes back or forward to a page, it shall show the state they left: the scroll position, the PC's tab, the groups opened with "Ver todos", the unfolded rows (attitudes, relations of the PC's tabs) and the filters of the "Relaciones" section. A page opened from a link (not by back or forward) starts at the top, with its groups cut and its rows folded. | US-020-3 (Q09-A, M06) |

## 5. Non-functional requirements

| ID | Requirement (measurable) |
|----|--------------------------|
| NFR-001 | Module layout of ADR-0002/0009/0010/0015 and `modules.md` §5: no feature imports another; new reads go through the ports of the feature that owns the link, wired in `apps/api`; only `adapters/persistence-sqlite` knows SQL. Architecture tests keep passing. `core/**` is not changed. |
| NFR-002 | No change of the link model and no new migration; `1.sqm`-`8.sqm` are unchanged. |
| NFR-003 | Performance (limits apply locally; on CI the test allows 3×): with 200 links on one sheet, every read that the sheet makes answers in under 300 ms; the PCs of a location with "Incluir las ubicaciones contenidas" over 100 contained locations, in under 300 ms. |
| NFR-004 | Errors are Problem Details (RFC 9457) with the problem types of spec 004. OpenAPI is regenerated from code, the web client is generated from it, and the drift checks pass. |
| NFR-005 | Everything is usable with the keyboard only: "Ver todos" / "Ver menos", the type icons' accessible names, "Añadir…" and "×" on the location, the "Relaciones" tab, "Gestionar en Relaciones", "Añadir en Relaciones" and the header's ← →. |
| NFR-006 | Works offline (ADR-0004). Every new dependency, its licence and whether it ships with the app are named in the plan and the task reports, and pass the licence check (ADR-0008). |
| NFR-007 | `scripts/test.sh all` and `scripts/test.sh e2e` pass locally and in CI. |
| NFR-008 | Before the review, the owner runs a manual test that covers every FR of this spec in the web app, from a script of steps per FR written by the orchestrator; its result is recorded in this spec. |

## 6. Acceptance

Executable scenarios (source of truth for "done"), Spanish Gherkin, tag `@spec-011`. `@api` scenarios run in
Cucumber-JVM and `@ui` scenarios in Playwright, with the rule of spec 004: every criterion as `@api`; `@ui` only for
what exists only in the interface, plus the walkthrough's cases.

- `tests/acceptance/features/navigation/contextual-navigation.feature` (new)
- `tests/acceptance/features/locations/locations.feature` (new scenarios)
- `tests/acceptance/features/journeys/` (`@ui`, the four cases of the DM walkthrough)

| Requirement | Scenario(s) (titles may be refined when the `.feature` files are written) |
|-------------|------------------------------------------------------------------------------|
| Walkthrough 1-4 | `@ui` "Desde Puerto Gris llego a Elira y vuelvo"; `@ui` "Las relaciones de Elira"; `@ui` "Varo y Kael pasan a frecuentar Puerto Gris"; `@ui` "Faro no tiene relaciones todavía" |
| FR-001, FR-002 | `@ui` "Cada grupo indica su tipo de vínculo"; `@ui` "Roles y Dentro de no llevan icono" |
| FR-003 | `@ui` "Un grupo largo muestra los cinco primeros"; `@ui` "Las pestañas del PJ no se recortan" |
| FR-004 | `@ui` "Un grupo de solo lectura vacío no se muestra"; `@ui` "Un grupo editable vacío queda en una línea" |
| FR-005 | "Las relaciones libres de una entidad, leídas desde ella"; `@ui` "La fila se lee desde la ficha"; `@ui` "Las destacadas van primero en la ficha"; `@ui` "Gestionar en Relaciones filtra la sección" |
| FR-006 | `@ui` "Añadir en Relaciones abre el diálogo con Desde puesto" |
| FR-007, FR-008 | `@ui` "La pestaña Relaciones del PJ"; `@ui` "Una relación libre destacada sale en Destacadas del PJ" |
| FR-009 | `@ui` "Pulsar un relacionado abre su ficha" |
| FR-010 | "Los PJs que conocen una ubicación"; "Incluir contenidas también lista los PJs" |
| FR-011 | "Añadir un PNJ existente a una ubicación"; "Añadir un PJ existente a una ubicación"; "Quitar un PJ desde la ubicación"; `@ui` "El selector no ofrece los ya vinculados" |
| FR-012 | `@ui` "La información muestra dónde se menciona" |
| FR-013, FR-014, FR-015 | `@ui` "Atrás conserva la pestaña del PJ"; `@ui` "Atrás conserva Ver todos y la posición"; `@ui` "Los botones de la cabecera"; `@ui` "Una ficha abierta desde un enlace empieza arriba" |
| NFR-001, NFR-002, NFR-004 | Architecture tests, unit tests, OpenAPI drift check |
| NFR-003 | Automated performance test |
| NFR-005 | `@ui` scenarios driven by keyboard where they apply + review checklist |
| NFR-006, NFR-007 | Licence check, plan and task reports, CI run of the branch |
| NFR-008 | The owner's manual test, recorded before `review-passed` |

## 7. Domain terms

- "Navegación contextual" (glossary) is refined on approval: the related items of a sheet, grouped by kind of link;
  the groups are the sheet's sections, plus the read-only "Relaciones" group of free relations.
- No new term.

## 8. Agent-introduced assumptions

> Items marked **New** were introduced while writing this spec and need the owner's confirmation.

- From doc 34 (accepted there): the texts "Ver todos (n)", "Ver menos", "Gestionar en Relaciones"; the cut at 5; the
  section's order reused in the group.
- From doc 41 (accepted there): the mark "Borrador" in the compact row and the text "Añadir en Relaciones".
- **New:** the compact row uses "→" between the label and the other end ("hermana de → Varo"), as in the previews of
  doc 41 N01, instead of the colon of spec 009 ("hermana de: Varo").
- **New:** "Destacadas" of the PC is one list without groups, so it is not cut (N03-A mentioned "los grupos de
  Destacadas", which do not exist); the "Ficha" tab has no group either. So nothing is cut on the PC's sheet.
- **New:** the place of the new groups: "Relaciones" after the other related groups and before "Información";
  "PJs que la conocen" after "PNJs que la frecuentan"; "Mencionada en" after "Sobre"; the tab "Relaciones" after
  "PNJs" (doc 34 Q10-A). Highlighted free relations go after attitudes and organizations in "Destacadas".
- **New:** which groups are editable (table of §4): the PC's tabs, "Contiene", "Información" and the class's holders
  keep their current behaviour ("as today"); FR-004 applies to each according to whether it has an add action today.
- **New:** in the PC, the type icon goes in the tab's label (FR-002); a tab whose group is empty still shows, with
  its counter at 0, since tabs are navigation, not groups.
- **New:** "×" on the location's rows asks for confirmation (FR-011); rows from contained locations have no "×", as
  the link belongs to the contained location.
- **New:** the history buttons are "Atrás" and "Adelante" with ← and →, and are disabled at the ends of the app's
  history (FR-014); the history is that of the browser tab, not kept after closing the app.
- **New:** a page opened from a link starts at the top with groups cut and rows folded; only back and forward
  restore state (FR-015).
- **New:** performance: 200 links on a sheet (doc 34 assumption 9) and 100 contained locations, under 300 ms
  (NFR-003).

## 9. Open questions

- [x] The owner reviewed the DM walkthrough (§1) and confirmed the **New** assumptions of §8 as written (2026-12-08).
  Asked about a pair with a typed "miembro de" and a free relation: kept as written (the sheet's "Relaciones" group
  shows the free part only, without typed chips; R09-A, N01-A).

## 10. Changelog

- 2026-12-08 — created (draft) from docs 34, 39 and the owner's answers to doc 41 (N01-A … N05-A)
- 2026-12-08 — the owner reviewed the DM walkthrough and confirmed the **New** assumptions of §8; no change
