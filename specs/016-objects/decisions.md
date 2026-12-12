# Spec 016 — Owner's decisions and DM walkthrough

> Companion of `spec.md`, for the owner's review, the orchestrator's traceability (plan §8), the reviewer and the
> test-writer of the walkthrough's `@ui` scenarios. Implementers do not need it: the FRs and the `.feature` files
> carry everything they build. English, with the owner's answers and the UI texts quoted in Spanish (ADR-0007).

## Owner's decisions → requirements

Doc 49 (the owner's M1a closure document, 2026-12-10) is the reference on its topics; doc 51 was answered on
2026-12-10. Story US-036 (merged in PR #22) carries both; `modules.md` F29 records them.

| Source and answer (quoted) | FR(s) |
|----------------------------|-------|
| Doc 49 §2: "crear **dos secciones independientes** en la barra lateral, «Conceptos del mundo» y «Objetos», siguiendo el patrón de las secciones existentes" | FR-002 |
| Doc 49 §3.2: "registrar y recuperar objetos con relevancia narrativa y sus conexiones, no administrar inventarios ni simular movimientos" | FR-011, FR-017, §3 |
| Doc 49 §3.2: "Nombre obligatorio y distintivo bajo las reglas comunes" | FR-001 |
| Doc 49 §3.2: "Tipos libres múltiples (p. ej., mundano, reliquia, mágico, material físico), **sin comportamiento automático ligado a una etiqueta**" | FR-003 |
| Doc 49 §3.2: "Descripción Markdown y parte secreta opcionales" | FR-004 |
| Doc 49 §3.2: "Relaciones básicas y libres, menciones, referencias, búsqueda, listados y navegación equivalentes al resto de fichas" | FR-005-FR-008, FR-020 |
| Doc 49 §3.2: "**Sin campos obligatorios de custodio, paradero, propiedad, estado, rareza, peso, valor, sintonización o estadísticas.** Los dos primeros se expresan mediante relaciones" | FR-004, FR-012, FR-013 |
| Doc 49 §3.2: "**Sin bloque de conocimiento común propio** como parte del alcance de M1a" | FR-004, §3 |
| Doc 49 §3.2: "No crear una taxonomía técnica «único/apilable» ni dividir automáticamente objetos" | FR-003, FR-009 |
| Doc 49 §4.1: "**Son datos de la relación, no del Objeto.**"; "Cantidad **opcional y decimal**, conservada sin pérdida ni redondeo injustificado en edición y exportación/importación. Unidad **opcional**, como texto"; "No sumar cantidades entre relaciones" | FR-009-FR-011, FR-023 |
| Doc 49 §4.2: "`Tiene` no genera automáticamente `Está en`"; "No deducir ubicación desde `Frecuenta` ni `Conoce`, ni sincronizar la ubicación del Objeto al desplazar un PJ/PNJ" | FR-017 |
| Doc 49 §4 (table): "Desde Objeto: quiénes lo tienen"; "Desde Ubicación: objetos presentes" | FR-012, FR-013 |
| Doc 49 §9.5, escenario 2 (cantidades por relación, exportar e importar) | FR-009, FR-021-FR-023; walkthrough 1 |
| Doc 51, "Tiene" de organización: "Esta relación es innecesaria como relación básica. […] Para el caso en el que sí se vea conveniente especificarlo, lo dejaría como relación libre para evitar tener que estar modificando dos relaciones cada vez que el objeto cambie de manos o de ubicación." | FR-012 (PC or NPC only), §3 |
| Doc 51, supuesto sobre la organización: "Tu suposición es acertada." (no derived objects on the organization's sheet) | §3 |
| Doc 51 Q4: "quiero que pospongamos su inclusión a después de M1a para trabajar la idea de esta relación junto a las herramientas narrativas orientadas a la sesión" | §3 ("Tiene pistas sobre") |
| Doc 51, Inventario: "Cuando un PJ o PNJ tenga objetos se mostrarán en un campo Inventario, con opciones de 'añadir al inventario' que sea un buscador que si el objeto no existe permita crearlo y que abra directamente el dialogo de la relación; además la opción de quitar con una 'x'" | FR-014, FR-015 |
| Spec review (2026-12-12): "Lo que he leido de decisions.md y de los supuestos de la spec son correctos. […] aclaro que el bloque de inventario es igual en el PJ y en el PNJ." | FR-014; §8 |
| Doc 51 H09, H10, H17 (agent proposals carried in US-036 as assumptions, open for review): one link per pair; comma in the interface, point in the package; sub-locations with the path | FR-009, FR-012, FR-013, FR-021 |

No two answers clash. Doc 49 §4 admitted "Tiene" from an organization; doc 51 removed it, and doc 51 is the later
answer on that point. Doc 49 §9.5 escenario 1 includes "Tiene pistas sobre", which doc 51 Q4 postponed: walkthrough 2
keeps the rest of that scenario (navigating to the holder, no location required).

## DM walkthrough

The campaign is "La Costa Rota" (Puerto Gris with its sub-location "Almacén del puerto", Elira the smith, the NPC
"Tobías el mercader", the PCs Kael and Mira).

1. **"Los lingotes de vidriacanto"** (US-036-1, -2, -3, -5, -6, -7; doc 49 escenario 2). On Tobías's sheet, under
   "Inventario" ("Sin objetos en el inventario."), the game master presses "Añadir al inventario" and types
   "lingotes de vidriacanto": no object matches, and the list offers "Crear objeto «lingotes de vidriacanto»". They
   pick it: the dialog "Tiene «lingotes de vidriacanto»" opens; they write "2,5" in "Cantidad" and "kg" in "Unidad"
   and press "Guardar". The inventory reads "lingotes de vidriacanto · 2,5 kg". They open "Almacén del puerto": under
   "Objetos" ("No hay objetos en esta ubicación.") they press "Añadir…", pick "lingotes de vidriacanto", write "120"
   and "kg" and press "Guardar". On Puerto Gris's sheet, "Objetos" is empty until they turn on "Incluir las
   ubicaciones contenidas": then it reads "lingotes de vidriacanto · 120 kg — en Almacén del puerto". The object's
   sheet shows "Lo tienen: Tobías el mercader · 2,5 kg" and "Está en: Almacén del puerto · 120 kg", and no total
   anywhere. They export the campaign and import it as a new one: the two quantities read "2,5 kg" and "120 kg".
2. **"La Aguja del Alba cambia de manos"** (US-036-1, -4, -8, -9; doc 49 escenario 1 without the clues). In "Objetos"
   the game master presses "Nuevo objeto", writes "Aguja del Alba" and presses "Crear": the sheet opens. In "Tipos"
   they pick "reliquia" from the suggestions; in "Descripción" they write "Forjada por @" and pick "Elira". Under
   "Lo tienen" they press "Añadir…", pick "Elira" and press "Guardar" in the dialog with both fields empty: the row
   reads "Elira · PNJ". Elira's sheet lists "Aguja del Alba" under "Inventario"; her "Ubicaciones que frecuenta" is
   unchanged, and the object's "Está en" stays empty. Later Kael takes it: on Kael's tab "Inventario" they press
   "Añadir al inventario", pick "Aguja del Alba" and press "Guardar". On Elira's sheet they press "×" next to "Aguja
   del Alba", read "¿Quitar «Aguja del Alba» del inventario de Elira?" and confirm. The object's sheet now lists only
   "Kael · PJ" under "Lo tienen", and "Mencionada en" on Elira's sheet still lists "Aguja del Alba · descripción".
3. **"El almacén del puerto"** (US-036 scope, -5; "Relaciones" section). In "Relaciones" the game master filters by
   "Almacén del puerto": the row "Almacén del puerto — alberga → lingotes de vidriacanto" shows the typed chip
   "alberga · 120 kg". They press "Nueva relación", pick "Desde" "Aguja del Alba" and "Hacia" "Almacén del puerto";
   among the categories, "está en" is offered first as a basic category. They mark it: "Cantidad" and "Unidad"
   appear; they leave both empty and press "Guardar" without a label. The object's sheet lists "Está en: Almacén del
   puerto". In the search overlay they type "en manos de" and find the relation rows of the objects someone holds.
