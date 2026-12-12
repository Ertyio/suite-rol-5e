# Spec 017 — Owner's decisions and DM walkthrough

> Companion of `spec.md`, for the owner's review, the orchestrator's traceability (plan §8), the reviewer and the
> test-writer of the walkthrough's `@ui` scenarios. Implementers do not need it: the FRs and the `.feature` files
> carry everything they build. English, with the owner's answers and the UI texts quoted in Spanish (ADR-0007).

## Owner's decisions → requirements

Doc 49 (the owner's M1a closure document, 2026-12-10) is the reference on its topics; doc 51 was answered on
2026-12-10; ADR-0018 records doc 51 Q1. Stories US-038, US-039 and US-040 carry them.

| Source and answer (quoted) | FR(s) |
|----------------------------|-------|
| Doc 49 §5.3: "los alias se **marcan desde la descripción mediante una acción contextual del editor**, conservando una presentación discreta y coherente con la negrita. **El marcado de alias debe ser semánticamente distinguible de una negrita ordinaria**" | FR-001, FR-002, FR-007 |
| Doc 49 §5.3: "Permitir múltiples alias en la descripción de una entidad, sin añadir un formulario ni campo obligatorio de alias" | FR-001, §3 |
| Doc 49 §5.3: "La búsqueda debe tratar el alias como coincidencia fuerte con la **entidad propietaria del alias**, y el selector `@` debe permitir hallarla por ese alias"; "mostrar la identidad canónica y los distintivos necesarios para desambiguar. Una coincidencia de alias no genera una segunda entidad" | FR-004, FR-006 |
| Doc 49 §5.3: "Si varias entidades comparten alias, no fusionarlas automáticamente. Una referencia creada debe guardar la identidad estable de la elegida" | FR-008, FR-010 |
| Doc 49 §5.3: "Conservar el marcado y su interpretación al exportar/importar el Markdown oficial; **no** exigir que el importador tipado de campañas interprete documentos externos de terceros ni que deduzca alias mediante IA" | FR-016, FR-017, §3 |
| Doc 49 §9.5, escenario 4: "Y no se considera alias la negrita ordinaria" (doc 51 H16 precise: still found as text) | FR-007; walkthrough 1 |
| Doc 51 Q1 (ADR-0018): "Seguir recomendación." — the mention keeps and shows the text the game master wrote; written with the name, it follows the name | FR-009-FR-015, FR-017 |
| Doc 51 Q2: "Seguir recomendación." — aliases in the secret part; the search result is marked as secret | FR-001, FR-005; walkthrough 2 |
| Doc 49 §5.4: "Aplicar filtros por **Tipo** a Ubicaciones, Organizaciones, Conceptos y Objetos; por **Rol** a PNJs y PJs, aprovechando las etiquetas libres y sus sugerencias" | FR-019, FR-020 |
| Doc 49 §5.4: "Incorporar esos criterios a la búsqueda directa, sin eliminar los filtros actuales ni modificar el significado de las etiquetas. Las etiquetas libres son **clasificación y navegación**, no disparadores de lógica" | FR-020, FR-024, FR-026 |
| Doc 49 §5.4: "**No crear vistas fijadas personalizadas** en M1a (se dejan para M3)"; doc 47 Q2 A | §3 |
| Doc 51 H13, H14 (agent proposals carried in US-039 as assumptions, open for review): strict filter; search box and count per value | FR-019, FR-021 |
| Doc 49 §4.4: "añadir un **botón discreto «Añadir relación»** que abra el diálogo de relaciones libres existente, con la entidad actual preseleccionada. No duplicar formularios ni trasladar la gestión completa de relaciones a las fichas" | FR-027-FR-029 |
| Doc 51 Q5: "Seguir recomendación." — the dialog opens over the sheet, and the sheet stays open after saving | FR-028 |
| Planning question (2026-12-12), how "Texto de la mención" opens when a click opens the sheet: "Botón en la barra (Recommended)" | FR-011; walkthrough 1 |
| Spec review (2026-12-12): "Seguir recomendación en todas, apruebo la spec." (every assumption of spec §8 and the walkthrough) | FR-001-FR-029; §8 |

No two answers clash. Doc 49 §5.3 speaks of aliases in "la descripción"; doc 51 Q2, the later answer, adds the
secret part.

## DM walkthrough

The campaign is "La Costa Rota" (Puerto Gris, Elira the smith, the "Gremio de Mercaderes"), as in the walkthroughs
of specs 014 and 016.

1. **"La Hermandad de la Sal" (FR-001, FR-002, FR-006, FR-007, FR-010-FR-012).** The game master opens the sheet of
   the organization "Gremio de Mercaderes". In its "Descripción" they write "En los muelles los llaman la Hermandad
   de la Sal. Controlan la **Lonja**." They select "la Hermandad de la Sal" and press "Alias" in the toolbar: the
   words get a dotted underline, and "Lonja" stays plain bold. They open Elira's sheet and write in her description
   "Le debe dinero a @Herm": the suggestions show "Gremio de Mercaderes · alias: la Hermandad de la Sal". They pick
   it, and the mention reads "la Hermandad de la Sal". `@Lonja` suggests nothing. They write "Compra a @Gremio",
   pick the organization by its name, select the mention with the arrow keys, press "Texto de la mención" in the
   toolbar, and in the dialog write "los Mercaderes" and
   press "Guardar". They rename the organization "Gremio de la Sal": the first two mentions still say "la Hermandad
   de la Sal" and "los Mercaderes". They put the cursor next to "los Mercaderes", press "Texto de la mención" and then "Mostrar el nombre": it now reads "Gremio
   de la Sal".
2. **"El Encapuchado" (FR-001, FR-004, FR-005).** The NPC "Duque Aldren" has in its "Parte secreta" "En secreto es
   el Encapuchado". The game master marks "el Encapuchado" as an alias. In the search they type "encapuchado": the
   first result is "Duque Aldren" with "alias: el Encapuchado" and the secret mark.
3. **Religions and smiths (FR-019, FR-021, FR-023, FR-024).** In "Organizaciones", the game master opens "Tipo",
   types "rel" and sees "religión (2)". They pick it: the list shows only the two religions. They leave the section
   and come back: the filter is empty. In "PNJs", "Rol" shows "Herrero (1)": picking it shows Elira, not the NPC whose
   class "Forjador de ecos" specializes "Herrero". In the search they choose "PNJ", then "Rol: Herrero", and type
   "e": only Elira.
4. **A rival from the sheet (FR-027, FR-028).** On Elira's sheet, the group "Relaciones" shows "Añadir relación"
   although she has no free relation yet. The game master presses it: the dialog "Nueva relación" opens over the
   sheet with "Desde" set to Elira. They choose "Duque Aldren", write "rival de" and save. The dialog closes, Elira's
   sheet is still open, and its group "Relaciones" shows "rival de Duque Aldren" with "Gestionar en Relaciones".

## Agent-introduced assumptions

- The names and texts of the walkthrough ("la Hermandad de la Sal", "Lonja", "Duque Aldren", "Forjador de ecos")
  are examples written by the agent; the UI texts come from spec §4 and §8.
