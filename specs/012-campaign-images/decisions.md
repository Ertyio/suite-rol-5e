# Spec 012 — Owner's decisions and DM walkthrough

> Companion of `spec.md`, for the owner's review, the orchestrator's traceability (plan §8), the reviewer and the
> test-writer of the walkthrough's `@ui` scenarios. Implementers do not need it: the FRs and the `.feature` files
> carry everything they build. English, with the owner's answers and the UI texts quoted in Spanish (ADR-0007).

## Owner's decisions → requirements

All answers of doc 43 were given on 2026-12-08 with AskUserQuestion; the quoted text is the option the owner picked.

| Source and answer (quoted) | FR(s) |
|----------------------------|-------|
| US-016 (owner, 2026-12-02): "subir un retrato a un PNJ o PJ y reutilizar las imágenes ya subidas en la campaña"; criteria 1-6; "Formatos PNG, JPEG y WebP"; "El límite de tamaño por imagen se fija en la spec" | FR-001-FR-015 |
| Doc 43, I01: "10 MB (Recommended)" | FR-002 |
| Doc 43, I02: "Ficha+listados+grupos (Recommended)" — "Grande en la ficha, miniatura en los listados de PNJs y PJs y pequeño en las filas de grupos de fichas que muestran PNJs o PJs […] Sin retrato, el hueco vacío de hoy, también en PNJs" | FR-005, FR-010 |
| Doc 43, I03: "Desde la ficha (Recommended)" — "Pulsar el hueco del retrato abre un diálogo: 'Subir imagen' (botón y arrastrar/soltar) y la cuadrícula de imágenes de la campaña para elegir. Con retrato puesto: 'Cambiar' y 'Quitar retrato'" | FR-006, FR-008, FR-009 |
| Doc 43, I04: "Sección 'Imágenes' (Recommended)" — "cuadrícula de miniaturas, cada una con 'Usada por' (enlaces) o 'Sin usar'; se suben imágenes sueltas y se borran ahí" | FR-011, FR-013 |
| Doc 43, I05: "Sí, sin búsqueda global (Recommended)" — "el nombre del fichero sin extensión ('elira-retrato'); se cambia en la galería y sirve para filtrar la cuadrícula. No entra en la búsqueda global" | FR-004, FR-006, FR-011, FR-012 |
| Doc 43, I06: "No, es un recurso (Recommended)" — "Solo se usa como retrato (y como mapa en M1c). Ni menciones, ni relaciones, ni búsqueda" | FR-016 |
| Doc 43, I07: "Se puede, confirmando (Recommended)" — "Un diálogo lista quién la usa; al confirmar, esas entidades se quedan sin retrato" | FR-013 |
| Doc 43, I08 + I09: "Reusar + ver en grande (Recommended)" — "un fichero idéntico no se duplica, se usa la imagen que ya estaba ('Esta imagen ya estaba en la campaña')"; "pulsar el retrato lo abre en grande sobre la página […] con 'Cambiar' que lleva al diálogo; Esc cierra" | FR-003, FR-007 |

No two answers clash. I03 puts "Cambiar" in the dialog and I09 puts it in the enlarged view; both hold: the enlarged
view's "Cambiar" opens the dialog, and in the dialog changing is picking another image (FR-008).

## DM walkthrough

1. **"Elira recibe su retrato"** (US-016-1). The game master opens Elira's sheet. At the top, next to her name, is
   the empty portrait slot. They click it: the dialog "Retrato de Elira" shows "Subir imagen" with "o arrastra un
   fichero aquí", and below it "Imágenes de la campaña", empty for now. They press "Subir imagen" and pick
   `elira.webp`. The dialog closes and Elira's sheet shows her portrait. In "PNJs", Elira's row has a small portrait;
   the other NPCs, the empty slot. On Puerto Gris's sheet, "PNJs que la frecuentan" shows Elira with her small
   portrait. Back on her sheet, they click the portrait: it opens large over the page, with "Cambiar"; Esc closes it.
2. **"Varo comparte el retrato de Elira y luego lo pierde"** (US-016-2, -3, -4). On Varo's sheet they click the empty
   slot. "Imágenes de la campaña" shows "elira"; they write "eli" in "Filtrar por nombre" and click it. Varo's sheet
   shows the same portrait. In "Imágenes" (campaign navigation), the thumbnail "elira" says "Usada por: Elira, Varo";
   they click "Varo" and reach his sheet. They click his portrait, then "Cambiar"; the dialog now shows the current
   portrait and "Quitar retrato". They press it: Varo shows the empty slot; Elira keeps hers, and the gallery says
   "Usada por: Elira".
3. **"El mismo fichero dos veces, y un PDF"** (US-016-6, I08). On Kael's (PC) sheet they click the empty slot and
   upload `elira.webp` again. The dialog says "Esta imagen ya estaba en la campaña", and Kael gets that portrait. The
   gallery still has one "elira", "Usada por: Elira, Kael". In "Imágenes" they press "Subir imagen" and pick
   `mapa.pdf`: the app says "Formato no admitido: usa PNG, JPEG o WebP" and nothing is added.
4. **"Limpio la galería"** (US-016-5, I07). In "Imágenes", "boceto-taberna" says "Sin usar". They open its menu,
   press "Eliminar" and confirm: it disappears. Then "Eliminar" on "elira": the dialog says "Es el retrato de: Elira,
   Kael. Se quedarán sin retrato." They confirm: the image disappears, and Elira's and Kael's sheets show the empty
   slot.
