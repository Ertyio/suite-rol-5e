# Spec 013 — Owner's decisions and DM walkthrough

> Companion of `spec.md`, for the owner's review, the orchestrator's traceability (plan §8), the reviewer and the
> test-writer of the walkthrough's `@ui` scenarios. Implementers do not need it: the FRs and the `.feature` files
> carry everything they build. English, with the owner's answers and the UI texts quoted in Spanish (ADR-0007).

## Owner's decisions → requirements

Doc 45 was answered on 2026-12-08 with AskUserQuestion (the quoted text is the option the owner picked); doc 46 in
chat, the same day; G01-G03 (gaps found while writing the plan) with AskUserQuestion, the same day; G04 (gap found
when merging T04) with AskUserQuestion on 2026-12-09.

| Source and answer (quoted) | FR(s) |
|----------------------------|-------|
| US-022 (owner, 2026-12-02): "exportar toda la campaña a ficheros Markdown con sus imágenes"; criteria 1-6; "El formato exacto (estructura de carpetas, cabecera YAML) se fija en la spec y será estable: es un contrato con el usuario" | FR-001-FR-012 |
| US-023 (owner, 2026-12-02): "importar un fichero exportado por la app y recuperar la campaña tal como estaba"; criteria 1-5 | FR-013-FR-022 |
| Doc 45, P01: "Ficha + lista (Recommended)" — "Exportar: botón en la pantalla de la campaña, descarga 'La Costa Rota.zip'. Importar: 'Importar campaña' junto a 'Nueva campaña'; al terminar abre la importada" | FR-001, FR-013 |
| Doc 45, P02: "Carpetas + índice (Recommended)" — "pnjs/, pjs/, ubicaciones/, organizaciones/, informacion/, imagenes/ y un Campaña.md con nombre, clases de personaje e índice enlazado de todo para navegar sin la app" | FR-002, FR-003 |
| Doc 45, P03: "Nombre legible (Recommended)" — "'Elira.md'; con distintivo si se repite ('Elira (la herrera).md'); información sin título → primeras palabras. Al importar manda el id de la cabecera (o la ruta si no hay id)" | FR-004, FR-018 |
| Doc 45, P04: "Español (Recommended)" — "nombre, distintivo, roles, dentro_de, retrato…: el formato es un contrato con el DM, que lo lee y lo edita" | FR-005 |
| Doc 45, P05: "Cabecera del origen (Recommended)" — "Cada vínculo/relación una vez, en la cabecera de la entidad de origen […]. Cada fichero termina con una sección 'Vínculos' de solo lectura con enlaces en los dos sentidos; al importar se ignora" | FR-007, FR-019 |
| Doc 45, P06: "En las fichas (Recommended)" — "El bloque en el fichero de su organización o ubicación ('Conocimiento común'); cada PJ con una sección 'Lo que sabe' con sus copias (bloque, texto, fecha). 'Desactualizado' se recalcula al importar" | FR-010, FR-020 |
| Doc 45, P07: "Todo el contenido (Recommended)" — "Lo que está en el .zip es la campaña: cambios de texto y cabecera se aplican; fichero nuevo sin id → entidad nueva; fichero borrado → no existe; referencia a algo ausente → aviso" | FR-018, FR-019 |
| Doc 45, P09/P10: "Todo o nada, 1 GB (Recommended)" — "Con cualquier error no se crea nada y se listan todos (fichero, línea, qué falla); los avisos no bloquean. Zip de hasta 1 GB, con indicador 'Importando…'" | FR-013, FR-017, FR-021 |
| Doc 46, Q1: "Sí. El prompt opcional no es necesario incluirlo." (contract for an external AI: documented, versioned format with a schema, optional id, references by path, "Comprobar sin importar"; P08 decided by it) | FR-012, FR-016, FR-018 |
| Doc 46, Q2 and follow-up: "La exportación parcial pasa a ser un hito concreto"; "Tanto la importación parcial como los grupos son deseables, pero creo que son funcionalidad Should, así que lo posponemos decidir hasta el M3" | §3 Out of scope; FR-003 (`alcance`), FR-019 |
| Doc 46, Q3 and follow-up: "varias pestañas o ventanas del navegador"; "agrúpalo con la revisión del final de M1a" | §3 Out of scope |
| Doc 46 follow-up: "En cuanto a conservar los IDs, estoy de acuerdo." | FR-014, FR-022 |
| G01 (plan, 2026-12-08, AskUserQuestion): "Carpeta clases/ (Recommended)" — "One file per class (clases/Herrero.md) like the other entities, with '## Conocimiento común'. Mentions and PC copies link to it. Campaña.md keeps the classes in its index instead of its header." | FR-002, FR-003, FR-005, FR-007, FR-010 |
| G02 (plan, 2026-12-08): "Se conserva (Recommended)" — "Written in the PC's file with the source's name at copy time and its id, without a path; imported as it is, without a warning, so the round trip (FR-022) holds." | FR-010 |
| G04 (build, 2026-12-09, AskUserQuestion): "id también en vínculos fijos" — "Todas las listas de vínculos (`conoce`, `miembro_de`, `actitudes`…) pasan a ser objetos con `id`. Conserva todos los ids, pero el fichero queda más cargado para quien lo edita a mano." | FR-007, FR-014 |
| G03 (plan, 2026-12-08): "Aviso, se une (Recommended)" — "Warning 'imagenes/b.png es igual que imagenes/a.png; se importa una vez'. The image is imported once and portraits pointing to either use it." | FR-019 |
| F1-F4 (manual test, Playwright MCP agent pass, 2026-12-09, AskUserQuestion): F1/F2 "Fix both now (Recommended)" — "F1: «Elira → hermana de» as the app shows it; F2: «Varo (el viejo)». Spec + .feature first (it's format text), then code." F3 "Fix now (Recommended)" — "Spanish message only (keeping file and line), with a test first." F4 "Fix now (Recommended)" — "An «Avisos» heading above the warnings and different names for the two lists." | FR-003, FR-007 (F1, F2), FR-017 (F3), FR-016 (F4) |
| F5/F6 (same pass): "Note for M1a (Recommended)" — "Both to owner-notes.md; F6 is app-wide and belongs to the M1a review." | none (end-of-M1a review) |

G01 replaces the part of P02 that put the classes in `Campaña.md`: the owner chose it knowing that (the option said so). No other answers clash. P05 (links once, in the source's header) and P03 ("al importar manda el id") fit Q1's references
by path: export writes paths, which are readable and resolve to the target file's id (FR-007, FR-018). P07's "referencia
a algo ausente → aviso" also covers doc 46's partial packages.

## DM walkthrough

1. **"Copia de seguridad de La Costa Rota"** (US-022-1 … -6). The game master opens "La Costa Rota" and presses
   "Exportar campaña" in its header. The browser downloads `La Costa Rota.zip`. They unzip it and open `Campaña.md` in
   their Markdown editor: the campaign's description, then "PJs", "PNJs", "Ubicaciones"… with a link to every file.
   They follow "Elira": `pnjs/Elira.md` shows her portrait, a header with `id`, `tipo: pnj`, `nombre: Elira`,
   `frecuenta` with an entry `id` (the link's) and `destino: ubicaciones/Puerto Gris.md` (G04), then "## Descripción", where "vive en [Puerto Gris](../ubicaciones/Puerto
   Gris.md)" is a link they click to open Puerto Gris's file, then "## Secreto (solo DM)", and at the end "## Vínculos
   (generado: se ignora al importar)". In `pjs/Kael.md`, "## Lo que sabe" has a subsection "Gremio de Mercaderes" with
   the text Kael knows.
2. **"La restauro en otro ordenador"** (US-023-1, -2, -3). On the campaign list, where "La Costa Rota" already
   exists, the game master presses "Importar campaña", picks `La Costa Rota.zip` and presses "Importar". The dialog
   shows "Importando…", closes, and "La Costa Rota (importada)" opens. Elira's sheet has her portrait, the mention of
   Puerto Gris and her relation with Varo; Kael's sheet shows the Gremio's knowledge, not out of date. The original
   "La Costa Rota" is unchanged in the list.
3. **"La edito a mano y me equivoco"** (US-023-4, -5; doc 46). In the unzipped folder the game master rewrites Elira's
   "## Descripción", changes `estado_narrativo: vivo` to `perdida`, and adds `pnjs/Varo el Joven.md` with no `id`,
   only `tipo: pnj`, `nombre: Varo el Joven` and `miembro_de: [organizaciones/Gremio.md]` (the real file is `Gremio de
   Mercaderes.md`). They zip the folder, press "Importar campaña", pick it and press "Comprobar": the dialog lists
   "pnjs/Elira.md, línea 6: «estado_narrativo» no admite «perdida». Valores: vivo, herido, desaparecido, muerto".
   They change it to `desaparecido` and press "Comprobar" again: now it says "El fichero se puede importar" with one
   warning: "pnjs/Varo el Joven.md, línea 4: no existe «organizaciones/Gremio.md»; no se crea el vínculo". They press "Importar": the new campaign opens with the
   dialog "Campaña importada con avisos" showing that warning; "Entendido" closes it. Elira's sheet shows the new
   description and "Desaparecido"; Varo el Joven exists, with no organization.
