# Spec 011 — Owner's decisions and DM walkthrough

> Companion of `spec.md`, for the owner's review, the orchestrator's traceability (plan §8), the reviewer and the
> test-writer of the walkthrough's `@ui` scenarios. Implementers do not need it: the FRs and the `.feature` files
> carry everything they build. English, with the owner's answers and the UI texts quoted in Spanish (ADR-0007).

## Owner's decisions → requirements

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
| Manual test, doc 42 block 5 (owner, 2026-12-08): the checkbox "no aparece" in "PJs que la conocen" although it applies to both groups; answer to the follow-up question: "Above both groups" | FR-010 |
| US-020 "Alcance" (owner, 2026-12-07): "las secciones actuales de cada ficha son sus grupos […] la reorganización visual es de la revisión de M1a" | FR-001 |

No two answers clash. Doc 41 N03-A also says "Sí se recortan los grupos de 'Destacadas'", but "Destacadas" is one
list without groups; see spec §8.

## DM walkthrough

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
