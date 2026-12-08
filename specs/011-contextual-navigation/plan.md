---
spec: "011"
status: approved         # draft | approved | superseded
---

# Plan — Spec 011 Contextual navigation

> The HOW. The spec is the WHAT. If writing this plan reveals a gap in the spec,
> fix the spec first.

## 1. Approach

Almost all of spec 011 is web work. The backend gains one read, the PCs who know a location (FR-010). Every other
read and write already exists (spec §2, API shape). There is no migration and no change of the link model (NFR-002).

**Key ideas:**

- **One group component for every sheet.** A new `SheetGroup` in `web/src/components/` draws the title with the
  kind icon (FR-002), cuts at 5 with "Ver todos (n)" / "Ver menos" (FR-003) and applies the empty rule (FR-004). Every
  existing section of the groups table (spec §4) is moved onto it without changing its place, its actions or its
  order. Roles, "Dentro de" and the common knowledge block stay as they are (FR-001, N05-A).
- **One read-only "Relaciones" group.** `FreeRelationsGroup` reads `GET /relations?entityId=&kind=FREE` (spec 010)
  and renders each row read from the sheet's entity (FR-005). It is placed on the five sheets that are not a PC, and
  it is the content of the PC's tab "Relaciones (n)" (FR-007). The highlighted free relations of the same read are
  added to the PC's "Destacadas" (FR-008). Nothing in the group writes. "Gestionar en Relaciones" and "Añadir en
  Relaciones" link to the "Relaciones" section, where all writes happen.
- **"Añadir en Relaciones" opens the dialog through the URL (FR-006).** The "Relaciones" section gains the search
  parameter `new=true`. With it, the section opens "Nueva relación", and "Desde" is the filtered entity (spec 010
  already does this with the entity filter). Closing the dialog removes `new` with a `replace` navigation, so going
  back does not open it again (dialogs are not restored, spec §3).
- **The location's gaps (FR-010, FR-011).** "PJs que la conocen" reads the new route with the same checkbox as the
  NPCs. "Añadir…" uses `EntitySelect` with NPCs and PCs, minus those already linked to the location itself. It calls
  the existing `PUT …/npcs/{id}/frequented-locations/{locationId}` or
  `PUT …/player-characters/{id}/frequented-locations/{locationId}`; "×" calls the matching `DELETE`. Each write
  invalidates the same queries as on the NPC's and the PC's sheets, so the common knowledge effects of spec 008 are
  those of the existing routes.
- **History is the browser's (FR-013 to FR-015).**
  - TanStack Router (1.170) already gives every sheet, list and the section its URL. The PC's tab becomes the search
    parameter `tab` of the PC route; the "Ficha" default is kept when it is absent.
  - Scroll: the router's `scrollRestoration: true` restores the position on back and forward and starts a new entry
    at the top. A page whose data is not cached yet restores once its data is drawn (§5).
  - Unfolded state: a small hook, `useEntryState(id, initial)`, stores per history entry (the entry key
    `__TSR_key` of `@tanstack/history`) which groups show all, which rows are unfolded and similar UI state. It keeps
    them in `sessionStorage`. A new entry has a new key, so a page opened from a link starts cut and folded. Back and
    forward find the entry's state again. `SheetGroup`, `RelationItem` (attitudes and the PC's relation rows) and the
    NPC's attitude rows use it.
  - The filters of the "Relaciones" section are already in its URL (spec 010).
  - Header buttons: "Atrás" and "Adelante" call `router.history.back()` / `forward()`. "Atrás" is disabled when the
    entry's `__TSR_index` is 0. "Adelante" is disabled when the index is the highest reached since the last push; that
    highest index is kept in `sessionStorage`. The browser's buttons, the mouse's side buttons and Alt+← / Alt+→ are
    the browser's own and need no code.

**Tasks:**

1. **T01 Backend:** the use case and route of the PCs of a location, the performance test (NFR-003), the regenerated
   contract and web client.
2. **T02 Scenarios** (test-writer), in parallel with T01: the `.feature` files of spec §6 and the steps of the `@api`
   scenarios, all `@pending`.
3. **T03 Web — groups and gaps:** `SheetGroup` on every sheet, `FreeRelationsGroup`, the PC's tab and "Destacadas",
   `new=true` in the section, the location's gaps, "Mencionada en" on the information item; the Playwright specs of
   its `@ui` scenarios and of walkthrough cases 2, 3 and 4.
4. **T04 Web — history and state:** the PC tab in the URL, scroll restoration, `useEntryState` in `SheetGroup` and
   the foldable rows, the header buttons; the Playwright specs of its `@ui` scenarios and walkthrough case 1.

Then the owner's manual test of every FR (NFR-008), then the review.

**New dependencies:** none. A task that thinks it needs one stops and reports it (NFR-006).

## 2. Components and contracts

### 2.1 `features/links` (T01)

| Part | Contents |
|------|----------|
| `PcsAtLocation(locationId, includeContained)` | Same rules as `NpcsOfLocation` (`LinkUseCases.kt`), for `FREQUENTS` links whose source is a PC: one entry per known location, ordered by PC name and then by relative path. Returns `List<PcAtLocation(pc: EntitySummary, location: EntitySummary, relativePath: List<EntitySummary>)>`. An unknown location throws `EntityNotFound`. The existing `PcsOfLocation` (search reindexing) is not changed. |

No other change in the features. `features/locations` is not touched: `LocationTree.relativePaths` already exists.

### 2.2 Composition root and REST (T01)

- `apps/api` wires `PcsAtLocation` into the links use cases of a campaign, beside `npcsOfLocation`.
- `GET /api/campaigns/{campaignId}/locations/{locationId}/player-characters?includeContained=true|false` →
  `[PcAtLocationDto {pc: PlayerCharacterRefDto, location: LocationRefDto, relativePath: [LocationRefDto]}]`. Each
  part has the shape of the matching part of `NpcAtLocationDto`, with the PC's `active` flag in `pc`.
  `includeContained` that is not a boolean gives 400; an unknown campaign or location gives 404.
- The route lives in `CharacterRoutes.kt`, beside the PC's known locations.
- Regenerate `openapi/openapi.json` and `web/src/api/schema.d.ts`.

### 2.3 Web components (T03)

| Component | Contract |
|-----------|----------|
| `web/src/components/SheetGroup.tsx` | Props: `id` (stable per sheet, for `useEntryState` in T04), `title`, `kind: "world" \| "free" \| "reference"`, `items: ReactNode[]`, `actions?: ReactNode`, `editable: boolean`, `extra?: ReactNode` (e.g. the "Incluir las ubicaciones contenidas" checkbox), `footer?: ReactNode` (e.g. "Gestionar en Relaciones"), `uncut?: boolean` (PC tabs). It renders a `section` labelled by its title. The title carries `KindIcon` (FR-002). Over 5 items it shows the first 5 and "Ver todos (n)" / "Ver menos" (FR-003). With no items, a read-only group renders nothing, and an editable group renders its title and actions on one line, with no empty text (FR-004). The open/closed state is a `useState` in T03; T04 moves it to `useEntryState`. |
| `web/src/components/KindIcon.tsx` | A small icon per kind with a tooltip and an accessible name: "Relación del mundo", "Relación libre", "Referencia" (FR-002). It is also used in the PC's tab labels. Icons come from the icon set the web already uses (no new dependency). |
| `web/src/components/FreeRelationsGroup.tsx` | Props: `campaignId`, `entityId`, `uncut?`. It reads `GET /relations?entityId=&kind=FREE` and draws one row per row, read from `entityId` (FR-005): source "hermana de → **Varo**"; target with an inverse label "hermano de → **Elira**"; target without one "**Elira** → hermana de". Then the marks "Pasada", "Futura", "Borrador", and a filled star before a highlighted row. Order as returned (spec 010 already orders by spec 009 FR-010). The footer "Gestionar en Relaciones" links to `/relations?entity=<id>`. With no rows: one line with "Añadir en Relaciones" → `/relations?entity=<id>&new=true` (FR-006). Reuse the readings of `web/src/features/relations/relationText.ts` where they fit; do not change the section's own rows. |
| Sheets | NPC, PC, location, organization, information item and class sheets use `SheetGroup` for every group of the spec §4 table, in today's order. "Relaciones" goes after the other related groups and before "Información" (where there is one). "Mencionada en" goes on the information item after "Sobre". On the location, "PJs que la conocen" goes after "PNJs que la frecuentan". |
| PC sheet | Tab "Relaciones (n)" after "PNJs" with `FreeRelationsGroup uncut`; n counts its rows. Each tab holding a group shows `KindIcon` in its label. "Destacadas" lists the highlighted rows of the same read after attitudes and organizations, read-only, in the form of FR-005 (FR-008). |
| Location | `LocationNpcs` and a new `LocationPcs` share the "Incluir las ubicaciones contenidas" state (one checkbox, now on the sheet above both groups or in the first group; it applies to both). "Añadir…" beside "Crear PNJ aquí" opens one `EntitySelect` (`kind="member"`, NPCs and PCs) without the ids linked to this location itself. Picking calls the PUT of the picked type. Each own row has "×", with a confirmation that names the link ("¿Quitar a Varo de Puerto Gris?"-style text, plan §9); rows of contained locations have none. PC rows have no common knowledge button. |
| `RelationsPage` | Search parameter `new` (`true` only), validated in `parseRelationsSearch`. With it, the page opens "Nueva relación"; closing it navigates with `replace` without `new`. |
| i18n | New keys in `es.json` for the kind names, "Ver todos ({{count}})", "Ver menos", "Gestionar en Relaciones", "Añadir en Relaciones", "Relaciones ({{count}})", "PJs que la conocen", "Añadir…", the "×" confirmation, "Mencionada en" where missing. |

### 2.4 Web history and state (T04)

| Component | Contract |
|-----------|----------|
| `web/src/app/router.tsx` | `createRouter({ routeTree, history, scrollRestoration: true })`. The PC route validates a search parameter `tab` (`highlights`, `sheet`, `npcs`, `relations`, `organizations`, `locations`, `information`, `mentioned`); an unknown value is ignored. |
| `web/src/app/useEntryState.ts` | `useEntryState<T>(id, initial): [T, (next: T) => void]`, keyed by the current entry's `__TSR_key` and `id`, stored in `sessionStorage` (one JSON object per entry). Used by `SheetGroup` ("Ver todos"), `RelationItem` (unfolded rows of attitudes and the PC's tabs) and any other unfolded row FR-015 names. |
| `web/src/app/HistoryButtons.tsx` | "Atrás" (←) and "Adelante" (→) in the campaign header, with accessible names "Atrás" / "Adelante"; disabled rules of §1. |
| PC sheet | The tab is read from and written to `tab` (a tab change is a `replace` navigation, so it is not a history step of its own). `openOnSheet` (spec 008) keeps choosing "Ficha" when `tab` is absent. |

## 3. Data model

No change. `1.sqm`-`8.sqm` are unchanged and no migration is added (NFR-002).

## 4. Test strategy

As in plan 010 §4, with tag `@spec-011`:

- T02 writes every scenario of spec §6 with tags `@spec-011 @FR-nnn @Tnn @pending` plus `@api` or `@ui`;
- an implementation task removes `@pending` only from its own scenarios, once they pass. T01's scenarios are
  enabled by the orchestrator after T01 and T02 are both merged (T01 runs in parallel with T02);
- at `build-done` no `@pending` remains.

| Level | Additions in this spec |
|-------|------------------------|
| Unit | `PcsAtLocation` (own and contained locations, relative path, order, PCs only, inactive PCs listed, 404) |
| REST / `apps/api` | The route with `testApplication` (200, 400 for a bad `includeContained`, 404) |
| Performance (NFR-003) | A new `SheetReadsPerformanceTest` in `apps/api`: an NPC and a location with 200 links in all (frequents, members, attitudes, free relations, mentions, information); it times every read the NPC's and the location's sheets make, `GET /relations?entityId=&kind=FREE` included, and the PCs of a location with `includeContained=true` over 100 contained locations; it prints the medians; limit 300 ms, 3× on CI |
| Web unit (Vitest) | `SheetGroup` (cut at 5 and 6 items, "Ver todos (n)", "Ver menos", empty read-only hidden, empty editable one line, icon names); `KindIcon` (three names); `FreeRelationsGroup` (the three readings, marks, star, order kept, the two links); the PC tab and its counter; "Destacadas" with highlighted free relations; `parseRelationsSearch` with `new`; the location's "Añadir…" exclusions and PUT per type; "×" only on own rows; `useEntryState` (new entry starts at the initial value, same entry restores); `HistoryButtons` disabled rules; one test per fixed text of §8 |
| Acceptance `@api`, E2E `@ui` | The scenarios of spec §6; every e2e test creates its own campaign |
| Architecture | NFR-001 keeps passing |

## 5. Risks and mitigations

| Risk | Mitigation |
|------|------------|
| Scroll restoration runs before the sheet's data is drawn, so the page stays at the top | Sheets read cached queries on back and forward; T04's e2e "Atrás conserva Ver todos y la posición" checks it with a long page. If it still fails, T04 restores once the sheet's main query has data, and reports it |
| Moving 15 sections onto `SheetGroup` changes their order, actions or test ids | T03 keeps each section's `aria-label`, test ids and actions; existing Vitest and Playwright tests must pass unchanged (a changed test needs its reason in the report) |
| The type icons and "Ver todos" change texts that earlier e2e tests read (e.g. "Ver todos" inside a list) | Earlier e2e tests that break because of a new required behaviour are adapted and listed in the report, never weakened |
| Mantine's highlight reset makes keyboard picks flaky in e2e (fixed in 7525023 for `relations.spec.ts`) | Keyboard picks in new Playwright specs use the same wait (run pending zero-delay timers before ArrowDown; check Enter closed the list) |
| "Adelante" enabled when the browser has no forward entry (e.g. after a reload) | The highest index is reset on every push; after a reload the button may stay enabled and do nothing. Accepted (spec §3: history is not kept after closing) and stated in §9 |
| A sheet makes many reads with 200 links | NFR-003 test over every read of the NPC's and the location's sheets |

## 6. Out of scope (technical)

- No change of the "Relaciones" section's rows, filters or dialog, beyond the `new` parameter.
- No change of `PcsOfLocation`, of the typed-link routes or of search.
- No CI, `scripts/`, hooks or convention plugin changes.
- No full keyboard shortcut for back and forward beyond the browser's own.

## 7. Task breakdown guidance

- **Order:** T01 and T02 in parallel; T03 after T01 and T02 (the web client of the new route; the scenarios); T04
  after T03 (it changes `SheetGroup` and the foldable rows that T03 places).
- **Shared files:**
  - the contract files only in T01;
  - `tests/acceptance/src/test/kotlin/` in T02; T01 may only fix its own route's steps after the merge (orchestrator);
  - `web/src/` and `web/e2e/` in T03, then T04;
  - the `.feature` files are written by T02 and later only lose `@pending` or get step fixes.
- **Briefs:** from `docs/templates/agent-brief.md`. The test-writer's brief links `decisions.md` (it writes the
  walkthrough's `@ui` scenarios); the implementers' briefs do not.
- **The orchestrator does itself:** contract regeneration and merge conflicts; enabling T01's scenarios after T01 and
  T02; leftover `@pending`; status updates and fixes up to ~50 lines (regression test first); US-020 to `done` at the
  end.
- **After each merge:** always `scripts/test.sh`; after T01, `scripts/test.sh acceptance` and `scripts/test.sh e2e`;
  after T03 and T04, `scripts/test.sh web` and `scripts/test.sh e2e`; `acceptance` and `e2e` again before
  `build-done`.
- **Before the review:** the owner's manual test of every FR (NFR-008), from a script of steps per FR written by the
  orchestrator after T04; its result is recorded in the spec.
- **Checkpoints:** `plan-approved` before T01; `build-done` after T04, the manual test and the `@pending` check;
  `review-passed`; `merged`.
- **Size:** 4 tasks, spec of size M.

## 8. Traceability (second reading, before launching any task)

> Filled by the orchestrator against the code and the spec §6 titles; checked again after T02 (its final titles
> replace these). Every sentence of every FR that states a behaviour gets a row.

Feature files: **CN** = `tests/acceptance/features/navigation/contextual-navigation.feature`; **LOC** =
`tests/acceptance/features/locations/locations.feature`; **JN** =
`tests/acceptance/features/journeys/contextual-navigation.feature`.

| FR (sentence) | Scenario(s) | Task (`@Tnn`) | Scenario's file in that task's Allowed files | Fixed UI texts / §8 assumptions for the brief |
|---------------|-------------|---------------|----------------------------------------------|-----------------------------------------------|
| FR-001 every list of related items is a group with its kind; fields and common knowledge are not | `@ui` "Cada grupo indica su tipo de vínculo"; `@ui` "Roles y Dentro de no llevan icono" | T03 | CN | groups table of spec §4 |
| FR-001 groups keep their place; new ones where FR-005/010/012 say | `@ui` "Cada grupo indica su tipo de vínculo" (order of titles on the location and the NPC); walkthrough 1 | T03, T04 | CN, JN | spec §8 places |
| FR-002 icon on each group title and PC tab label, with tooltip and accessible name | `@ui` "Cada grupo indica su tipo de vínculo" | T03 | CN | "Relación del mundo", "Relación libre", "Referencia"; PC: icon in the tab label (spec §8) |
| FR-003 over 5 items: first 5 in its order and "Ver todos (n)"; pressing shows all and "Ver menos" | `@ui` "Un grupo largo muestra los cinco primeros" | T03 | CN | "Ver todos (7)", "Ver menos" |
| FR-003 PC tabs are not cut | `@ui` "Las pestañas del PJ no se recortan" | T03 | CN | "Destacadas" and "Ficha" not cut (spec §8) |
| FR-004 read-only group without items not shown | `@ui` "Un grupo de solo lectura vacío no se muestra"; walkthrough 4 | T03 | CN, JN | "Mencionada en", "PJs y PNJs que la tienen" (class, read-only) |
| FR-004 editable empty group: one line, title and add actions, no empty text; "Relaciones" counts as editable | `@ui` "Un grupo editable vacío queda en una línea"; walkthrough 4 | T03 | CN, JN | PC tabs keep showing with counter 0 (spec §8) |
| FR-005 read-only "Relaciones" with free relations only, after related groups, before "Información" | "Las relaciones libres de una entidad, leídas desde ella" (`@api`, order and free only); `@ui` "La fila se lee desde la ficha" | T01, T03 | CN | — |
| FR-005 row read from the sheet's entity: source / target with inverse / target without | `@ui` "La fila se lee desde la ficha"; walkthrough 2 | T03 | CN, JN | "hermana de → Varo", "hermano de → Elira", "Elira → hermana de" (the "→" form, spec §8) |
| FR-005 marks "Pasada", "Futura", "Borrador"; no categories, description, star button or chips; filled star when highlighted | `@ui` "La fila se lee desde la ficha"; walkthrough 2 | T03 | CN, JN | "rival de → Kael · Pasada" |
| FR-005 order of the section | "Las relaciones libres de una entidad, leídas desde ella"; `@ui` "Las destacadas van primero en la ficha" | T01, T03 | CN | — |
| FR-005 "Gestionar en Relaciones" opens the section filtered by the entity | `@ui` "Gestionar en Relaciones filtra la sección"; walkthrough 2 | T03 | CN, JN | "Gestionar en Relaciones" |
| FR-006 empty: one line with "Añadir en Relaciones", which opens the section filtered, "Nueva relación" open, "Desde" set; closing leaves it filtered | `@ui` "Añadir en Relaciones abre el diálogo con Desde puesto"; walkthrough 4 | T03 | CN, JN | "Añadir en Relaciones" |
| FR-007 PC tab "Relaciones (n)" after "PNJs", uncut, with "Gestionar en Relaciones"; with none, only "Añadir en Relaciones" | `@ui` "La pestaña Relaciones del PJ"; walkthrough 2 (Kael) | T03 | CN, JN | "Relaciones (1)" |
| FR-008 "Destacadas" lists highlighted free relations after attitudes and organizations, read-only | `@ui` "Una relación libre destacada sale en Destacadas del PJ"; walkthrough 2 (Kael: none) | T03 | CN, JN | — |
| FR-009 every item is a link to its sheet, which shows its own groups | `@ui` "Pulsar un relacionado abre su ficha"; walkthroughs 1, 2 | T03, T04 | CN, JN | — |
| FR-010 "PJs que la conocen" after "PNJs que la frecuentan" | "Los PJs que conocen una ubicación" (`@api`); `@ui` "Cada grupo indica su tipo de vínculo" (order of the location's titles); walkthrough 1 | T01, T03, T04 | LOC, CN, JN | "PJs que la conocen" |
| FR-010 "Incluir las ubicaciones contenidas" applies to both; contained shown "en Faro" | "Incluir contenidas también lista los PJs" (`@api`); the web part by a Vitest test of T03 (§9) | T01, T03 | LOC | "en Faro" |
| FR-011 "Añadir…" with NPCs and PCs, without those already linked | `@ui` "El selector no ofrece los ya vinculados"; walkthrough 3 | T03 | LOC, JN | "Añadir…", "Varo (PNJ)", "Kael (PJ)" |
| FR-011 picking an NPC makes it frequent; picking a PC makes it know, with spec 008 effects | "Añadir un PNJ existente a una ubicación"; "Añadir un PJ existente a una ubicación" (`@api`); walkthrough 3 | T01, T03 | LOC, JN | — |
| FR-011 "×" on own rows with a confirmation naming the link; none on contained rows; PC rows without common knowledge button | "Quitar un PJ desde la ubicación" (`@api`); walkthrough 3 | T01, T03 | LOC, JN | confirmation text (plan §9) |
| FR-012 "Mencionada en" on the information item after "Sobre" | `@ui` "La información muestra dónde se menciona" | T03 | CN | "Mencionada en" |
| FR-013 own URL for sheets, lists and section; PC tab in the URL | `@ui` "Atrás conserva la pestaña del PJ" | T04 | CN | `tab` parameter |
| FR-014 "Atrás"/"Adelante" in the header, browser behaviour, disabled at the ends | `@ui` "Los botones de la cabecera"; walkthrough 1 | T04 | CN, JN | "Atrás" (←), "Adelante" (→) (spec §8) |
| FR-014 browser buttons, mouse buttons, Alt+←/→ do the same | `@ui` "Los botones de la cabecera" (Alt+← and `page.goBack()`; mouse buttons are the browser's) | T04 | CN | — |
| FR-015 back/forward restores scroll, PC tab, "Ver todos", unfolded rows, section filters | `@ui` "Atrás conserva la pestaña del PJ"; `@ui` "Atrás conserva Ver todos y la posición"; walkthrough 1 | T04 | CN, JN | — |
| FR-015 a page opened from a link starts at the top, cut and folded | `@ui` "Una ficha abierta desde un enlace empieza arriba" | T04 | CN | spec §8 |
| NFR-003 performance | `SheetReadsPerformanceTest` | T01 | — | 200 links; 100 contained locations; 300 ms |
| NFR-005 keyboard only | `@ui` keyboard scenarios: one for the groups, "Añadir…", "×", the tab and the links (T03); one for ← → (T04) | T03, T04 | CN | — |
| Walkthrough 1 | `@ui` "Desde Puerto Gris llego a Elira y vuelvo" | T04 | JN | — |
| Walkthroughs 2, 3, 4 | `@ui` "Las relaciones de Elira"; "Varo y Kael pasan a frecuentar Puerto Gris"; "Faro no tiene relaciones todavía" | T03 | JN | — |

## 9. Agent-introduced assumptions

- `GET /locations/{id}/player-characters` returns one entry per known location, as the NPC route does, with the PC's
  `active` flag; its route lives beside the PC's known locations.
- The parameter that opens "Nueva relación" is `new=true`; closing the dialog removes it with a `replace`
  navigation.
- The PC's tab parameter is `tab`, with the values of §2.4; a tab change replaces the entry instead of adding one.
- UI state per history entry lives in `sessionStorage`, keyed by the router's entry key; the scroll position uses the
  router's own scroll restoration.
- "Adelante" is disabled using the highest entry index reached since the last push; after a reload it may stay
  enabled without effect.
- One "Incluir las ubicaciones contenidas" checkbox governs both location groups (FR-010 "applies to both groups").
- `SheetGroup`, `KindIcon` and `FreeRelationsGroup` live in `web/src/components/`, as other blocks used by several
  sheets do (`InformationBlock`, `MentionedInBlock`).
- **New:** the "×" confirmation on the location reads "¿Quitar a {name} de {location}?" with the buttons "Quitar" and
  "Cancelar".
- **New:** NFR-005 is checked by two keyboard `@ui` scenarios not titled in spec §6: one in T03 (groups, "Ver todos",
  "Añadir…", "×", the tab, the links) and one in T04 (← →).
- **New:** the "Incluir contenidas" part of FR-010 in the web is covered by Vitest, not by an extra `@ui` scenario.
- The owner approved the plan and tasks, with the **New** items above, on 2026-12-08.
- After the owner's manual test (2026-12-08): the checkbox "Incluir las ubicaciones contenidas" moves out of the
  title line of "PNJs que la frecuentan" to its own line above both groups (spec FR-010); a Vitest test of
  `LocationPeople` checks it. Done by the orchestrator.
- After the review (2026-12-08, `docs/reports/011-contextual-navigation/2026-12-08-all-review.md`): F1-F5 and F7-F10
  go to task T05. F6 (the order of "Relaciones" on the information item and the class) is noted for the end-of-M1a
  review (owner). F11 and F12 are acknowledged in the pull request.
